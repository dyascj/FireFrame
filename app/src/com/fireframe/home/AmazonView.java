package com.fireframe.home;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.LinearGradient;
import android.graphics.Paint;
import android.graphics.Shader;
import android.os.SystemClock;
import android.text.Layout;
import android.text.StaticLayout;
import android.text.TextPaint;
import android.text.TextUtils;
import android.view.View;

// Draws the Ukrainian copy over Amazon's settings, in Amazon's colours and sizes. Positions come from Amazon's page;
// what is inside a row was measured on a screen of 1920 x 1080 and is scaled to others.
final class AmazonView extends View {
    private static final int BACKGROUND = 0xFF0A0A0A, TITLE = 0xFFF0F0F0, TEXT = 0xFFC2C2C2, SELECTED_TEXT = 0xFF1A1A1A,
            SUB = 0xFF9A9A9A, SELECTED_SUB = 0xFF3A3A3A, CAPTION = 0xFF242424, TILE = 0xFF3A3A3A;

    private final AmazonCopy copy;
    private final Runnable failed;
    private final Paint background = new Paint(), selected = new Paint(Paint.ANTI_ALIAS_FLAG), caption = new Paint(Paint.ANTI_ALIAS_FLAG),
            tile = new Paint();
    private final TextPaint text = new TextPaint(Paint.ANTI_ALIAS_FLAG);
    private int shadedFrom, shadedTo;
    private float scale = 1;

    AmazonView(Context c, AmazonCopy copy, Runnable failed) {
        super(c);
        this.copy = copy;
        this.failed = failed;
        background.setColor(BACKGROUND);
        caption.setColor(CAPTION);
        tile.setColor(TILE);
        setImportantForAccessibility(IMPORTANT_FOR_ACCESSIBILITY_NO);
    }

    @Override
    protected void onDraw(Canvas c) {
        try {
            AmazonCopy.Frame f = copy.frame(SystemClock.uptimeMillis());
            if (f.empty()) return;
            scale = getHeight() / 1080f;
            if (f.cover) {
                c.drawColor(BACKGROUND);
                return;
            }
            if (f.parts.grid) grid(c, f);
            if (f.parts.title) title(c, f);
            if (f.parts.list) list(c, f);
            if (f.parts.details) details(c, f);
            if (f.parts.caption) caption(c, f);
            if (f.moving) postInvalidateOnAnimation();
        } catch (RuntimeException e) {
            android.util.Log.w("FireFrame", "Can't draw over Amazon's settings", e);
            post(failed); // not from here: that changes the window
        }
    }

    private int px(float v) { return Math.round(v * scale); }

    // A text of at most so many lines, in a box of this width. Too long a single line gets smaller first.
    private StaticLayout layout(String s, float size, float smallest, int colour, int width, int lines, Layout.Alignment align) {
        text.setColor(colour);
        text.setTextSize(size * scale);
        while (lines == 1 && size > smallest && text.measureText(s) > width) text.setTextSize(--size * scale);
        return StaticLayout.Builder.obtain(s, 0, s.length(), text, width).setAlignment(align).setMaxLines(lines)
                .setEllipsize(TextUtils.TruncateAt.END).setIncludePad(false).build();
    }

    private void draw(Canvas c, StaticLayout l, float x, float y) {
        c.save();
        c.translate(x, y);
        l.draw(c);
        c.restore();
    }

    // Only the names. The lower part of a tile is covered, which hides the name at both sizes a tile can have, so
    // this needn't follow Amazon's animation. The heading isn't in what can be read; its place was measured.
    private void grid(Canvas c, AmazonCopy.Frame f) {
        c.drawRect(px(90), px(40), px(420), px(100), background);
        StaticLayout l = layout(copy.translated("Settings"), 28, 28, TITLE, px(600), 1, Layout.Alignment.ALIGN_NORMAL);
        draw(c, l, px(102), px(66) - l.getHeight() / 2f);
        for (AmazonPage.Tile t : f.page.tiles) {
            int top = t.nameBox[1] - px(8), left = t.box[0] + px(14), right = t.box[2] - px(14);
            c.drawRect(left, top, right, t.box[3] - px(14), tile);
            draw(c, layout(copy.translated(t.name), 28, 28, TITLE, right - left, 2, Layout.Alignment.ALIGN_CENTER), left, t.nameBox[1]);
        }
    }

    private void title(Canvas c, AmazonCopy.Frame f) {
        int[] b = f.page.titleBox;
        int width = Math.max(b[2] - b[0], px(512)), x = (b[0] + b[2] - width) / 2;
        StaticLayout l = layout(copy.translated(f.page.title), 40, 40, TITLE, width, 3, Layout.Alignment.ALIGN_CENTER);
        c.drawRect(x - px(8), b[1] - px(8), x + width + px(8), Math.max(b[3], b[1] + l.getHeight()) + px(8), background);
        draw(c, l, x, b[1] + px(2));
    }

    private void list(Canvas c, AmazonCopy.Frame f) {
        int[] b = f.page.listBox, row = f.page.rows.get(f.page.selected).box;
        int[] slot = f.page.selectedBox != null ? f.page.selectedBox : row;
        int height = slot[3] - slot[1], x = b[0] + px(48), width = b[2] - px(32) - x;
        c.drawRect(b[0] - px(20), b[1], b[2] + px(20), b[3], background);
        if (shadedFrom != b[0] || shadedTo != b[2]) {
            selected.setShader(new LinearGradient(b[0], 0, b[2], 0, 0xFFDADADA, 0xFFEFEFEF, Shader.TileMode.CLAMP));
            shadedFrom = b[0];
            shadedTo = b[2];
        }
        c.drawRoundRect(slot[0], slot[1], slot[2], slot[3], px(16), px(16), selected);
        c.save();
        c.clipRect(b[0] - px(20), b[1], b[2] + px(20), b[3]);
        for (AmazonCopy.Line line : f.lines) {
            float y = slot[1] + px(4) + height * (line.index - f.position);
            if (y + height < b[1] || y > b[3]) continue;
            boolean on = !line.heading && Math.abs(line.index - f.position) < 0.5f;
            if (line.heading) {
                StaticLayout l = layout(line.title, 28, 22, TITLE, width, 1, Layout.Alignment.ALIGN_NORMAL);
                draw(c, l, x, y + px(45) - l.getHeight() / 2f);
                continue;
            }
            StaticLayout l = layout(line.title, 32, 22, on ? SELECTED_TEXT : TEXT, width, 1, Layout.Alignment.ALIGN_NORMAL);
            draw(c, l, x, y + px(line.sub == null ? 64 : 48) - l.getHeight() / 2f);
            if (line.sub == null) continue;
            l = layout(line.sub, 24, 18, on ? SELECTED_SUB : SUB, width, 1, Layout.Alignment.ALIGN_NORMAL);
            draw(c, l, x, y + px(86) - l.getHeight() / 2f);
        }
        c.restore();
    }

    private void details(Canvas c, AmazonCopy.Frame f) {
        int[] b = f.page.detailsBox;
        // Down to the edge, as the English text can be longer, and the next one may be there before it's read.
        c.drawRect(b[0] - px(20), b[1] - px(12), getWidth(), getHeight(), background);
        draw(c, layout(copy.translated(f.page.details), 28, 28, TEXT, b[2] - b[0] + px(20), 18, Layout.Alignment.ALIGN_NORMAL), b[0], b[1]);
    }

    // In the empty space under the title.
    private void caption(Canvas c, AmazonCopy.Frame f) {
        int[] b = f.page.titleBox;
        int pad = px(24), width = Math.max(b[2] - b[0], px(512)) - 2 * pad, x = (b[0] + b[2] - width) / 2;
        StaticLayout name = layout(f.captionTitle, 28, 28, TITLE, width, 2, Layout.Alignment.ALIGN_NORMAL);
        StaticLayout more = f.captionText == null ? null : layout(f.captionText, 24, 24, TEXT, width, 6, Layout.Alignment.ALIGN_NORMAL);
        int y = b[3] + px(48), height = name.getHeight() + (more == null ? 0 : px(12) + more.getHeight());
        c.drawRoundRect(x - pad, y - pad, x + width + pad, y + height + pad, px(16), px(16), caption);
        draw(c, name, x, y);
        if (more != null) draw(c, more, x, y + name.getHeight() + px(12));
    }
}
