package com.fireframe.home;

import android.content.pm.PackageManager;
import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.Rect;
import android.graphics.Color;
import android.graphics.drawable.Drawable;
import android.os.Build;
import android.os.Handler;
import android.os.Looper;
import android.util.LruCache;

import java.lang.reflect.Method;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

final class MonochromeIconProcessor {
    static final class Result {
        final Bitmap bitmap; // null means use FireFrame's existing grey fallback
        final String method;
        final float confidence;

        Result(Bitmap bitmap, String method, float confidence) {
            this.bitmap = bitmap;
            this.method = method;
            this.confidence = confidence;
        }
        boolean processed() { return bitmap != null; }
    }

    interface Callback { void onReady(Result result); }

    private static final int SIZE = 96;
    private static final Object LOCK = new Object();
    private static final Handler MAIN = new Handler(Looper.getMainLooper());
    private static final ExecutorService WORKER = Executors.newSingleThreadExecutor(r -> {
        Thread thread = new Thread(r, "FireFrame-icon-processing");
        thread.setDaemon(true);
        return thread;
    });
    private static final LruCache<String, Result> CACHE = new LruCache<String, Result>(8 * 1024) {
        @Override protected int sizeOf(String key, Result value) {
            return value.bitmap == null ? 1 : Math.max(1, value.bitmap.getByteCount() / 1024);
        }
    };
    private static final Map<String, List<Callback>> PENDING = new HashMap<>();

    private MonochromeIconProcessor() {}

    static void request(PackageManager pm, String packageName, Callback callback) {
        String versionedKey = packageName;
        try { versionedKey += ":" + pm.getPackageInfo(packageName, 0).lastUpdateTime; }
        catch (Exception ignored) {}
        final String key = versionedKey;
        synchronized (LOCK) {
            Result cached = CACHE.get(key);
            if (cached != null) {
                MAIN.post(() -> callback.onReady(cached));
                return;
            }
            List<Callback> waiting = PENDING.get(key);
            if (waiting != null) {
                waiting.add(callback);
                return;
            }
            waiting = new ArrayList<>();
            waiting.add(callback);
            PENDING.put(key, waiting);
        }
        WORKER.execute(() -> {
            Result result;
            try {
                Drawable icon = pm.getApplicationIcon(packageName);
                result = process(icon);
            } catch (Throwable ignored) {
                result = new Result(null, "safe fallback", 0f);
            }
            final Result finished = result;
            List<Callback> callbacks;
            synchronized (LOCK) {
                CACHE.put(key, finished);
                callbacks = PENDING.remove(key);
            }
            if (callbacks != null) MAIN.post(() -> {
                for (Callback cb : callbacks) cb.onReady(finished);
            });
        });
    }

    static void clearCache() {
        synchronized (LOCK) { CACHE.evictAll(); }
    }

    private static Result process(Drawable original) {
        Drawable monochrome = adaptiveLayer(original, "getMonochrome", 33);
        if (monochrome != null) {
            Result separated = processBitmap(render(monochrome));
            if (separated.processed()) return new Result(separated.bitmap, "adaptive monochrome layer", separated.confidence);
        }
        Drawable foreground = adaptiveLayer(original, "getForeground", 26);
        if (foreground != null) {
            Result separated = processBitmap(render(foreground));
            if (separated.processed()) return new Result(separated.bitmap, "adaptive foreground", separated.confidence);
        }
        return processBitmap(render(original));
    }

    private static Drawable adaptiveLayer(Drawable drawable, String methodName, int minimumApi) {
        if (Build.VERSION.SDK_INT < minimumApi || drawable == null) return null;
        try {
            Method method = drawable.getClass().getMethod(methodName);
            Object value = method.invoke(drawable);
            return value instanceof Drawable ? (Drawable) value : null;
        } catch (Throwable ignored) {
            return null;
        }
    }

    private static Bitmap render(Drawable drawable) {
        if (drawable == null) return null;
        Bitmap bitmap = Bitmap.createBitmap(SIZE, SIZE, Bitmap.Config.ARGB_8888);
        Canvas canvas = new Canvas(bitmap);
        Drawable.ConstantState state = drawable.getConstantState();
        Drawable copy = state == null ? drawable.mutate() : state.newDrawable().mutate();
        copy.setBounds(0, 0, SIZE, SIZE);
        copy.draw(canvas);
        return bitmap;
    }

    private static Result processBitmap(Bitmap source) {
        if (source == null) return new Result(null, "safe fallback", 0f);
        Bitmap bitmap = source.getWidth() == SIZE && source.getHeight() == SIZE
                ? source : Bitmap.createScaledBitmap(source, SIZE, SIZE, true);
        int count = SIZE * SIZE;
        int[] pixels = new int[count];
        bitmap.getPixels(pixels, 0, SIZE, 0, 0, SIZE, SIZE);

        int minX = SIZE, minY = SIZE, maxX = -1, maxY = -1;
        int visible = 0, solid = 0;
        int[] alpha = new int[count];
        for (int y = 0; y < SIZE; y++) for (int x = 0; x < SIZE; x++) {
            int i = y * SIZE + x;
            int a = Color.alpha(pixels[i]);
            alpha[i] = a;
            if (a > 10) {
                visible++;
                if (a > 245) solid++;
                minX = Math.min(minX, x); maxX = Math.max(maxX, x);
                minY = Math.min(minY, y); maxY = Math.max(maxY, y);
            }
        }
        if (visible < count * 0.005f || maxX < minX || maxY < minY) {
            return new Result(null, "safe fallback", 0f);
        }

        int boxArea = (maxX - minX + 1) * (maxY - minY + 1);
        float occupancy = solid / (float) boxArea;
        boolean hasTransparentMargin = boxArea < count * 0.96f;

        // A round icon fills about 0.78 of its box: its outline alone would be a blank white disc, so look for the
        // mark inside a shape that full first.
        if (hasTransparentMargin && occupancy < 0.70f) {
            Bitmap white = whiteFromAlpha(alpha);
            return new Result(white, "existing transparency", 0.98f);
        }

        OpaqueIconSegmenter.Result segmented = OpaqueIconSegmenter.segment(SIZE, SIZE, pixels, alpha);
        if (segmented == null && hasTransparentMargin && occupancy < 0.84f) { // a full shape in one colour
            return new Result(whiteFromAlpha(alpha), "existing transparency", 0.98f);
        }
        if (segmented == null) return new Result(null, "safe fallback", 0f);
        Bitmap white = whiteFromAlpha(segmented.alpha);
        String method = hasTransparentMargin ? "transparent tile segmentation" : "opaque background segmentation";
        return new Result(white, method, segmented.confidence);
    }

    private static Bitmap whiteFromAlpha(int[] alpha) {
        int[] output = new int[alpha.length];
        int minX = SIZE, minY = SIZE, maxX = -1, maxY = -1;
        for (int i = 0; i < alpha.length; i++) {
            int a = Math.max(0, Math.min(255, alpha[i]));
            output[i] = Color.argb(a, 255, 255, 255);
            if (a > 8) {
                int x = i % SIZE, y = i / SIZE;
                minX = Math.min(minX, x); maxX = Math.max(maxX, x);
                minY = Math.min(minY, y); maxY = Math.max(maxY, y);
            }
        }
        Bitmap full = Bitmap.createBitmap(SIZE, SIZE, Bitmap.Config.ARGB_8888);
        full.setPixels(output, 0, SIZE, 0, 0, SIZE, SIZE);
        if (maxX < minX || maxY < minY) return full;

        Bitmap crop = Bitmap.createBitmap(full, minX, minY, maxX - minX + 1, maxY - minY + 1);
        float target = SIZE;
        float scale = Math.min(target / crop.getWidth(), target / crop.getHeight());
        int width = Math.max(1, Math.round(crop.getWidth() * scale));
        int height = Math.max(1, Math.round(crop.getHeight() * scale));
        Bitmap normalized = Bitmap.createBitmap(SIZE, SIZE, Bitmap.Config.ARGB_8888);
        Canvas canvas = new Canvas(normalized);
        int left = (SIZE - width) / 2, top = (SIZE - height) / 2;
        Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG | Paint.FILTER_BITMAP_FLAG);
        canvas.drawBitmap(crop, null, new Rect(left, top, left + width, top + height), paint);
        crop.recycle();
        full.recycle();
        return normalized;
    }
}
