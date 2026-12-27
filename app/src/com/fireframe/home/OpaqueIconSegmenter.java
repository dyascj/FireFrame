package com.fireframe.home;

import java.util.ArrayList;
import java.util.List;

final class OpaqueIconSegmenter {
    static final class Result {
        final int[] alpha;
        final float confidence;
        final boolean removedOuterMatte;
        final float foregroundRatio;
        final float borderError;

        Result(int[] alpha, float confidence, boolean removedOuterMatte,
               float foregroundRatio, float borderError) {
            this.alpha = alpha;
            this.confidence = confidence;
            this.removedOuterMatte = removedOuterMatte;
            this.foregroundRatio = foregroundRatio;
            this.borderError = borderError;
        }
    }

    private static final float[] RING_FRACTIONS = {0.018f, 0.030f, 0.045f, 0.060f, 0.078f, 0.095f};
    private static final int KMEANS_CLUSTERS = 14;

    private OpaqueIconSegmenter() {}

    // Measure the solid part against its own bounds. A soft shadow can make a round badge
    // look sparse enough to skip segmentation, which loses the mark inside the disc.
    static Result whiteMask(int width, int height, int[] pixels, int[] alpha) {
        int left = width, top = height, right = -1, bottom = -1, solid = 0, visible = 0;
        for (int y = 0; y < height; y++) for (int x = 0; x < width; x++) {
            int a = alpha[y * width + x];
            if (a > 10) visible++;
            if (a <= 245) continue;
            solid++;
            left = Math.min(left, x);
            right = Math.max(right, x);
            top = Math.min(top, y);
            bottom = Math.max(bottom, y);
        }
        if (visible < alpha.length * 0.005f) return null;
        int area = solid == 0 ? 0 : (right - left + 1) * (bottom - top + 1);
        float fill = solid / (float) Math.max(1, area);
        boolean margin = area < alpha.length * 0.96f;
        if (!margin || fill >= 0.70f) {
            Result mask = segment(width, height, pixels, alpha);
            if (mask != null || !margin || fill >= 0.84f) return mask;
        }
        return new Result(alpha, 0.98f, false, visible / (float) alpha.length, 0f);
    }

    static Result segment(int width, int height, int[] pixels, int[] sourceAlpha) {
        if (width < 16 || height < 16 || pixels == null || pixels.length != width * height) return null;
        final int count = width * height;
        int[] alpha = sourceAlpha;
        if (alpha == null) {
            alpha = new int[count];
            for (int i = 0; i < count; i++) alpha[i] = 255;
        }

        int minX = width, minY = height, maxX = -1, maxY = -1;
        int visible = 0;
        for (int y = 0; y < height; y++) {
            int row = y * width;
            for (int x = 0; x < width; x++) {
                int a = alpha[row + x];
                if (a > 10) {
                    visible++;
                    if (x < minX) minX = x;
                    if (x > maxX) maxX = x;
                    if (y < minY) minY = y;
                    if (y > maxY) maxY = y;
                }
            }
        }
        if (visible < count * 0.005f || maxX < minX || maxY < minY) return null;

        final int boxWidth = maxX - minX + 1;
        final int boxHeight = maxY - minY + 1;
        final float boxArea = boxWidth * boxHeight;
        final boolean transparentOuterMargin = boxArea < count * 0.96f;

        boolean[] valid = new boolean[count];
        boolean removedOuterMatte = false;
        if (transparentOuterMargin) {
            for (int i = 0; i < count; i++) valid[i] = alpha[i] > 10;
        } else {
            boolean[] matteShape = detectOuterMatte(width, height, pixels);
            if (matteShape != null) {
                removedOuterMatte = true;
                for (int i = 0; i < count; i++) valid[i] = matteShape[i] && alpha[i] > 10;
            } else {
                for (int i = 0; i < count; i++) valid[i] = alpha[i] > 10;
            }
        }

        int validCount = 0;
        for (boolean v : valid) if (v) validCount++;
        if (validCount < count * 0.10f) return null;

        List<float[]> samples = new ArrayList<>();
        final float[] along = new float[22];
        for (int i = 0; i < along.length; i++) along[i] = 0.13f + 0.74f * i / (along.length - 1f);
        for (float f : RING_FRACTIONS) {
            for (float t : along) {
                addSample(samples, width, height, pixels, valid, minX + Math.round(f * boxWidth), minY + Math.round(t * boxHeight));
                addSample(samples, width, height, pixels, valid, maxX - Math.round(f * boxWidth), minY + Math.round(t * boxHeight));
                addSample(samples, width, height, pixels, valid, minX + Math.round(t * boxWidth), minY + Math.round(f * boxHeight));
                addSample(samples, width, height, pixels, valid, minX + Math.round(t * boxWidth), maxY - Math.round(f * boxHeight));
            }
        }
        if (samples.size() < 60) return null;

        float[][] palette = kmeans(samples, KMEANS_CLUSTERS);
        if (palette.length < 1) return null;

        float[] residuals = new float[samples.size()];
        for (int i = 0; i < samples.size(); i++) residuals[i] = nearestDistance(samples.get(i), palette);
        sort(residuals);
        float borderError = percentileSorted(residuals, 0.90f);
        if (borderError > 42f) return null;
        float tolerance = clamp(borderError * 2.3f + 10f, 16f, 48f);

        int[] rawAlpha = new int[count];
        boolean[] candidate = new boolean[count];
        int candidateCount = 0;
        for (int i = 0; i < count; i++) {
            if (!valid[i]) continue;
            float distance = nearestDistance(pixels[i], palette);
            int a = Math.round(clamp((distance - tolerance * 0.70f) / (tolerance * 0.85f) * 255f, 0f, 255f));
            a = Math.round(a * (alpha[i] / 255f));
            rawAlpha[i] = a;
            if (a > 68) {
                candidate[i] = true;
                candidateCount++;
            }
        }
        if (candidateCount == 0) return null;

        boolean invertedPolarity = false;
        if (transparentOuterMargin && candidateCount < validCount * 0.30f) {
            int[] markBounds = componentBounds(candidate, width, height);
            boolean[] complement = new boolean[count];
            for (int i = 0; i < count; i++) complement[i] = valid[i] && !candidate[i];
            int[] silhouetteBounds = componentBounds(complement, width, height);
            if (markBounds != null && silhouetteBounds != null) {
                int markW = markBounds[2] - markBounds[0] + 1;
                int markH = markBounds[3] - markBounds[1] + 1;
                int silhouetteW = silhouetteBounds[2] - silhouetteBounds[0] + 1;
                int silhouetteH = silhouetteBounds[3] - silhouetteBounds[1] + 1;
                boolean compactInnerMark = markW < boxWidth * 0.70f && markH < boxHeight * 0.70f;
                boolean enclosingShape = silhouetteBounds[4] > validCount * 0.55f
                        && silhouetteW > boxWidth * 0.78f && silhouetteH > boxHeight * 0.78f;
                if (compactInnerMark && enclosingShape) {
                    invertedPolarity = true;
                    candidateCount = 0;
                    for (int i = 0; i < count; i++) {
                        if (!valid[i]) {
                            candidate[i] = false;
                            rawAlpha[i] = 0;
                        } else {
                            rawAlpha[i] = Math.max(0, alpha[i] - rawAlpha[i]); // soft edges and shadows stay soft
                            candidate[i] = rawAlpha[i] > 68;
                            if (candidate[i]) candidateCount++;
                        }
                    }
                }
            }
        }
        if (candidateCount == 0) return null;

        boolean[] seen = new boolean[count];
        int[] queue = new int[count];
        int[] outputAlpha = new int[count];
        int minComponent = Math.max(5, Math.round(count * 0.00065f));
        for (int start = 0; start < count; start++) {
            if (!candidate[start] || seen[start]) continue;
            int head = 0, tail = 0;
            queue[tail++] = start;
            seen[start] = true;
            while (head < tail) {
                int index = queue[head++];
                int x = index % width, y = index / width;
                for (int dy = -1; dy <= 1; dy++) {
                    int ny = y + dy;
                    if (ny < 0 || ny >= height) continue;
                    for (int dx = -1; dx <= 1; dx++) {
                        if (dx == 0 && dy == 0) continue;
                        int nx = x + dx;
                        if (nx < 0 || nx >= width) continue;
                        int ni = ny * width + nx;
                        if (candidate[ni] && !seen[ni]) {
                            seen[ni] = true;
                            queue[tail++] = ni;
                        }
                    }
                }
            }
            boolean nearOuterEdge = false;
            if (removedOuterMatte) {
                for (int i = 0; i < tail; i++) {
                    int x = queue[i] % width, y = queue[i] / width;
                    if (x < 6 || y < 6 || x >= width - 6 || y >= height - 6) { nearOuterEdge = true; break; }
                }
            }
            int componentMinX = width, componentMinY = height;
            int componentMaxX = -1, componentMaxY = -1;
            for (int i = 0; i < tail; i++) {
                int x = queue[i] % width, y = queue[i] / width;
                componentMinX = Math.min(componentMinX, x);
                componentMinY = Math.min(componentMinY, y);
                componentMaxX = Math.max(componentMaxX, x);
                componentMaxY = Math.max(componentMaxY, y);
            }
            int componentWidth = componentMaxX - componentMinX + 1;
            int componentHeight = componentMaxY - componentMinY + 1;
            float elongation = Math.max(componentWidth, componentHeight)
                    / (float) Math.max(1, Math.min(componentWidth, componentHeight));
            boolean thinSpeck = tail < count * 0.018f && elongation > 9f;
            boolean rimSpeck = nearOuterEdge && tail < count * 0.015f;
            if (tail >= minComponent && !rimSpeck && !thinSpeck) {
                for (int i = 0; i < tail; i++) outputAlpha[queue[i]] = rawAlpha[queue[i]];
            }
        }

        int kept = 0;
        for (int a : outputAlpha) if (a > 60) kept++;
        float foregroundRatio = kept / (float) validCount;

        if (foregroundRatio < 0.0015f || foregroundRatio > (invertedPolarity ? 0.96f : 0.72f)) return null;
        float fit = clamp(1f - borderError / 100f, 0f, 1f);
        float sizeFit = foregroundRatio < 0.018f ? foregroundRatio / 0.018f
                : foregroundRatio > 0.62f ? 0.62f / foregroundRatio : 1f;
        float confidence = fit * sizeFit;
        if (confidence < 0.20f) return null;
        return new Result(outputAlpha, confidence, removedOuterMatte, foregroundRatio, borderError);
    }

    private static int[] componentBounds(boolean[] mask, int width, int height) {
        boolean[] seen = new boolean[mask.length];
        int[] queue = new int[mask.length];
        int[] best = null;
        for (int start = 0; start < mask.length; start++) {
            if (!mask[start] || seen[start]) continue;
            int head = 0, tail = 0;
            queue[tail++] = start;
            seen[start] = true;
            int minX = width, minY = height, maxX = -1, maxY = -1;
            while (head < tail) {
                int index = queue[head++];
                int x = index % width, y = index / width;
                minX = Math.min(minX, x); minY = Math.min(minY, y);
                maxX = Math.max(maxX, x); maxY = Math.max(maxY, y);
                for (int dy = -1; dy <= 1; dy++) {
                    int ny = y + dy;
                    if (ny < 0 || ny >= height) continue;
                    for (int dx = -1; dx <= 1; dx++) {
                        int nx = x + dx;
                        if (dx == 0 && dy == 0) continue;
                        if (nx < 0 || nx >= width) continue;
                        int ni = ny * width + nx;
                        if (mask[ni] && !seen[ni]) {
                            seen[ni] = true;
                            queue[tail++] = ni;
                        }
                    }
                }
            }
            if (best == null || tail > best[4]) best = new int[] {minX, minY, maxX, maxY, tail};
        }
        return best;
    }

    private static void addSample(List<float[]> samples, int w, int h, int[] pixels,
                                  boolean[] valid, int x, int y) {
        if (x < 0 || x >= w || y < 0 || y >= h) return;
        int i = y * w + x;
        if (!valid[i]) return;
        int c = pixels[i];
        samples.add(new float[] {(c >> 16) & 255, (c >> 8) & 255, c & 255});
    }

    private static float[][] kmeans(List<float[]> samples, int clusters) {
        int k = Math.min(clusters, samples.size());
        float[][] centers = new float[k][3];
        centers[0] = samples.get(0).clone();
        for (int c = 1; c < k; c++) {
            float bestDistance = -1f;
            int best = 0;
            for (int i = 0; i < samples.size(); i++) {
                float d = nearestDistanceSquared(samples.get(i), centers, c);
                if (d > bestDistance) { bestDistance = d; best = i; }
            }
            centers[c] = samples.get(best).clone();
        }
        int[] labels = new int[samples.size()];
        int[] counts = new int[k];
        float[][] sums = new float[k][3];
        for (int pass = 0; pass < 10; pass++) {
            for (int c = 0; c < k; c++) {
                counts[c] = 0;
                sums[c][0] = sums[c][1] = sums[c][2] = 0f;
            }
            for (int i = 0; i < samples.size(); i++) {
                float[] sample = samples.get(i);
                int closest = 0;
                float best = distanceSquared(sample, centers[0]);
                for (int c = 1; c < k; c++) {
                    float d = distanceSquared(sample, centers[c]);
                    if (d < best) { best = d; closest = c; }
                }
                labels[i] = closest;
                counts[closest]++;
                sums[closest][0] += sample[0];
                sums[closest][1] += sample[1];
                sums[closest][2] += sample[2];
            }
            for (int c = 0; c < k; c++) {
                if (counts[c] > 0) {
                    centers[c][0] = sums[c][0] / counts[c];
                    centers[c][1] = sums[c][1] / counts[c];
                    centers[c][2] = sums[c][2] / counts[c];
                }
            }
        }
        int kept = 0;
        for (int count : counts) if (count >= 2) kept++;
        if (kept == 0) return centers;
        float[][] result = new float[kept][3];
        int at = 0;
        for (int c = 0; c < k; c++) if (counts[c] >= 2) result[at++] = centers[c];
        return result;
    }

    private static boolean[] detectOuterMatte(int w, int h, int[] pixels) {
        int patch = Math.max(2, Math.min(6, Math.min(w, h) / 20));
        float[][] corners = new float[4][3];
        corners[0] = patchMedian(w, h, pixels, 0, 0, patch, patch);
        corners[1] = patchMedian(w, h, pixels, w - patch, 0, w, patch);
        corners[2] = patchMedian(w, h, pixels, 0, h - patch, patch, h);
        corners[3] = patchMedian(w, h, pixels, w - patch, h - patch, w, h);
        float[] base = new float[3];
        for (int channel = 0; channel < 3; channel++) {
            float[] values = {corners[0][channel], corners[1][channel], corners[2][channel], corners[3][channel]};
            sort(values);
            base[channel] = (values[1] + values[2]) / 2f;
        }
        float consistency = 0f;
        for (float[] corner : corners) consistency = Math.max(consistency, distance(corner, base));
        if (consistency > 40f) return null;

        float[] inset = {0f, 0.015f, 0.030f, 0.050f, 0.070f, 0.090f};
        boolean[] sideDiffers = new boolean[4];
        for (float f : inset) {
            int topY = Math.round(f * (h - 1));
            int bottomY = h - 1 - topY;
            int leftX = Math.round(f * (w - 1));
            int rightX = w - 1 - leftX;
            sideDiffers[0] |= distance(color(pixels[topY * w + w / 2]), base) > 48f;
            sideDiffers[1] |= distance(color(pixels[bottomY * w + w / 2]), base) > 48f;
            sideDiffers[2] |= distance(color(pixels[(h / 2) * w + leftX]), base) > 48f;
            sideDiffers[3] |= distance(color(pixels[(h / 2) * w + rightX]), base) > 48f;
        }
        int differentSides = 0;
        for (boolean differs : sideDiffers) if (differs) differentSides++;
        if (differentSides < 3) return null; // protects full-bleed icons such as PhairPlay

        int[] top = new int[w], bottom = new int[w], left = new int[h], right = new int[h];
        fill(top, -1); fill(bottom, -1); fill(left, -1); fill(right, -1);
        int scanY = Math.max(1, Math.round(h * 0.30f));
        int scanX = Math.max(1, Math.round(w * 0.30f));
        for (int x = 0; x < w; x++) {
            for (int y = 0; y < scanY; y++) if (distance(color(pixels[y * w + x]), base) > 48f) { top[x] = y; break; }
            for (int y = h - 1; y >= h - scanY; y--) if (distance(color(pixels[y * w + x]), base) > 48f) { bottom[x] = y; break; }
        }
        for (int y = 0; y < h; y++) {
            for (int x = 0; x < scanX; x++) if (distance(color(pixels[y * w + x]), base) > 48f) { left[y] = x; break; }
            for (int x = w - 1; x >= w - scanX; x--) if (distance(color(pixels[y * w + x]), base) > 48f) { right[y] = x; break; }
        }
        if (coverage(top) < 0.50f || coverage(bottom) < 0.50f || coverage(left) < 0.50f || coverage(right) < 0.50f) return null;
        fillMissing(top, 0); fillMissing(bottom, h - 1); fillMissing(left, 0); fillMissing(right, w - 1);
        smooth(top); smooth(bottom); smooth(left); smooth(right);

        boolean[] shape = new boolean[w * h];
        for (int y = 0; y < h; y++) for (int x = 0; x < w; x++) {
            shape[y * w + x] = y >= top[x] && y <= bottom[x] && x >= left[y] && x <= right[y];
        }
        boolean[] eroded = new boolean[shape.length];
        for (int y = 2; y < h - 2; y++) for (int x = 2; x < w - 2; x++) {
            int i = y * w + x;
            boolean inside = true;
            for (int dy = -2; dy <= 2 && inside; dy++) for (int dx = -2; dx <= 2; dx++) {
                if (!shape[(y + dy) * w + x + dx]) { inside = false; break; }
            }
            if (inside && x >= 4 && y >= 4 && x < w - 4 && y < h - 4) eroded[i] = true;
        }
        return eroded;
    }

    private static float[] patchMedian(int w, int h, int[] pixels, int x0, int y0, int x1, int y1) {
        int n = (x1 - x0) * (y1 - y0);
        float[][] channels = new float[3][n];
        int at = 0;
        for (int y = y0; y < y1; y++) for (int x = x0; x < x1; x++) {
            int c = pixels[y * w + x];
            channels[0][at] = (c >> 16) & 255;
            channels[1][at] = (c >> 8) & 255;
            channels[2][at] = c & 255;
            at++;
        }
        for (float[] channel : channels) sort(channel);
        return new float[] {medianSorted(channels[0]), medianSorted(channels[1]), medianSorted(channels[2])};
    }

    private static float[] color(int argb) {
        return new float[] {(argb >> 16) & 255, (argb >> 8) & 255, argb & 255};
    }

    private static float nearestDistance(float[] sample, float[][] centers) {
        return (float) Math.sqrt(nearestDistanceSquared(sample, centers, centers.length));
    }

    private static float nearestDistance(int argb, float[][] centers) {
        return nearestDistance(color(argb), centers);
    }

    private static float nearestDistanceSquared(float[] sample, float[][] centers, int length) {
        float best = Float.MAX_VALUE;
        for (int i = 0; i < length; i++) best = Math.min(best, distanceSquared(sample, centers[i]));
        return best;
    }

    private static float distance(float[] a, float[] b) { return (float) Math.sqrt(distanceSquared(a, b)); }
    private static float distanceSquared(float[] a, float[] b) {
        float r = a[0] - b[0], g = a[1] - b[1], bl = a[2] - b[2];
        return r * r + g * g + bl * bl;
    }

    private static void sort(float[] values) {
        for (int i = 1; i < values.length; i++) {
            float v = values[i]; int j = i - 1;
            while (j >= 0 && values[j] > v) { values[j + 1] = values[j]; j--; }
            values[j + 1] = v;
        }
    }

    private static float medianSorted(float[] values) {
        int m = values.length / 2;
        return values.length % 2 == 0 ? (values[m - 1] + values[m]) / 2f : values[m];
    }
    private static float percentileSorted(float[] values, float q) {
        return values[Math.min(values.length - 1, Math.max(0, Math.round(q * (values.length - 1))))];
    }
    private static float clamp(float v, float low, float high) { return Math.max(low, Math.min(high, v)); }
    private static void fill(int[] values, int n) { for (int i = 0; i < values.length; i++) values[i] = n; }
    private static float coverage(int[] values) { int n = 0; for (int v : values) if (v >= 0) n++; return n / (float) values.length; }
    private static void fillMissing(int[] values, int fallback) { for (int i = 0; i < values.length; i++) if (values[i] < 0) values[i] = fallback; }
    private static void smooth(int[] values) {
        int[] copy = values.clone();
        for (int i = 0; i < values.length; i++) {
            int from = Math.max(0, i - 2), to = Math.min(values.length, i + 3);
            int[] window = new int[to - from];
            System.arraycopy(copy, from, window, 0, window.length);
            for (int j = 1; j < window.length; j++) {
                int v = window[j], k = j - 1;
                while (k >= 0 && window[k] > v) { window[k + 1] = window[k]; k--; }
                window[k + 1] = v;
            }
            values[i] = window[window.length / 2];
        }
    }
}
