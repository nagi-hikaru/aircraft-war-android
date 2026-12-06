package edu.hitsz.Image;

import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.RectF;

public final class InvincibilityOverlay {
    private static final int FADE_FRAMES = 15;

    private final RectF bounds = new RectF();
    private final Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG);

    public void draw(Canvas canvas, float x, float y, float width, float height, float scale,
                     int remainingFrames, int durationFrames) {
        if (remainingFrames <= 0) return;

        float fade = Math.min(1f, remainingFrames / (float) FADE_FRAMES);
        float radiusX = width * 0.51f;
        float radiusY = height * 0.49f;
        bounds.set(x - radiusX, y - radiusY, x + radiusX, y + radiusY);

        paint.setStyle(Paint.Style.FILL);
        paint.setColor(0xFFFFC95C);
        paint.setAlpha(Math.round(26 * fade));
        canvas.drawOval(bounds, paint);

        paint.setStyle(Paint.Style.STROKE);
        paint.setStrokeCap(Paint.Cap.ROUND);
        paint.setStrokeWidth(8f * scale);
        paint.setAlpha(Math.round(48 * fade));
        canvas.drawOval(bounds, paint);
        paint.setStrokeWidth(2.5f * scale);
        paint.setAlpha(Math.round(175 * fade));
        canvas.drawOval(bounds, paint);

        paint.setColor(0xFFFFF2BB);
        paint.setAlpha(Math.round(250 * fade));
        paint.setStrokeWidth(4f * scale);
        float angle = 720f * (durationFrames - remainingFrames) / durationFrames;
        canvas.drawArc(bounds, angle, 60f, false, paint);
        canvas.drawArc(bounds, angle + 180f, 60f, false, paint);
    }
}
