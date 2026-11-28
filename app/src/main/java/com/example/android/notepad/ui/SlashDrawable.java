package com.example.android.notepad.ui;

import android.graphics.Canvas;
import android.graphics.ColorFilter;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.PixelFormat;
import android.graphics.Rect;
import android.graphics.drawable.Drawable;

/**
 * 列表卡片背景：切角矩形 + 左侧分类色条 + 右上角强调三角。
 * 用来自定义绘制 P3R 风格的锐利卡片，避免大量嵌套 shape。
 */
public class SlashDrawable extends Drawable {

    private final Paint fillPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint strokePaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint accentPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint cornerPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Path path = new Path();
    private final Path cornerPath = new Path();

    private final float cut;
    private final float bar;
    private boolean accentBar = true;
    private boolean cornerAccent = true;

    public SlashDrawable(int fillColor, int strokeColor, int accentColor, float density) {
        cut = 18f * density;
        bar = 4f * density;

        fillPaint.setStyle(Paint.Style.FILL);
        fillPaint.setColor(fillColor);

        strokePaint.setStyle(Paint.Style.STROKE);
        strokePaint.setStrokeWidth(Math.max(1f, 1.1f * density));
        strokePaint.setColor(strokeColor);

        accentPaint.setStyle(Paint.Style.FILL);
        accentPaint.setColor(accentColor);

        cornerPaint.setStyle(Paint.Style.FILL);
        cornerPaint.setColor(accentColor);
    }

    public void setFillColor(int color) {
        fillPaint.setColor(color);
        invalidateSelf();
    }

    public void setStrokeColor(int color) {
        strokePaint.setColor(color);
        invalidateSelf();
    }

    public void setAccentColor(int color) {
        accentPaint.setColor(color);
        cornerPaint.setColor(color);
        invalidateSelf();
    }

    public void setAccentBarVisible(boolean visible) {
        accentBar = visible;
        invalidateSelf();
    }

    public void setCornerAccentVisible(boolean visible) {
        cornerAccent = visible;
        invalidateSelf();
    }

    @Override
    public void draw(Canvas canvas) {
        Rect bounds = getBounds();
        float width = bounds.width();
        float height = bounds.height();
        if (width <= 0 || height <= 0) {
            return;
        }

        path.reset();
        path.moveTo(cut, 0);
        path.lineTo(width, 0);
        path.lineTo(width, height - cut);
        path.lineTo(width - cut, height);
        path.lineTo(0, height);
        path.lineTo(0, cut);
        path.close();

        canvas.drawPath(path, fillPaint);
        canvas.drawPath(path, strokePaint);

        if (accentBar) {
            canvas.drawRect(0, cut * 0.6f, bar, height - cut * 0.6f, accentPaint);
        }

        if (cornerAccent) {
            cornerPath.reset();
            float size = cut * 1.9f;
            cornerPath.moveTo(width - size, 0);
            cornerPath.lineTo(width, 0);
            cornerPath.lineTo(width, size);
            cornerPath.close();
            canvas.drawPath(cornerPath, cornerPaint);
        }
    }

    @Override
    public void setAlpha(int alpha) {
        fillPaint.setAlpha(alpha);
        strokePaint.setAlpha(alpha);
        accentPaint.setAlpha(alpha);
        cornerPaint.setAlpha(alpha);
        invalidateSelf();
    }

    @Override
    public void setColorFilter(ColorFilter colorFilter) {
        fillPaint.setColorFilter(colorFilter);
        strokePaint.setColorFilter(colorFilter);
        accentPaint.setColorFilter(colorFilter);
        cornerPaint.setColorFilter(colorFilter);
        invalidateSelf();
    }

    @Override
    public int getOpacity() {
        return PixelFormat.TRANSLUCENT;
    }
}
