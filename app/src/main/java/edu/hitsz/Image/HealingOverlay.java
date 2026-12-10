package edu.hitsz.Image;

import android.graphics.Canvas;
import android.graphics.Paint;

public final class HealingOverlay {
    private static final int DURATION_FRAMES = 20;

    private final Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private int remainingFrames;

    public HealingOverlay() {
        paint.setStyle(Paint.Style.STROKE);
        paint.setStrokeCap(Paint.Cap.ROUND);
    }

    public void activate() {
        remainingFrames = DURATION_FRAMES;
    }

    public void update() {
        if (remainingFrames > 0) remainingFrames--;
    }

    public int getRemainingFrames() {
        return remainingFrames;
    }

    public void draw(Canvas canvas, float x, float y, float heroWidth, float scale, int remainingFrames) {
        if (remainingFrames == 0) return;

        float remaining = remainingFrames / (float) DURATION_FRAMES;
        float progress = 1f - remaining;
        float radius = heroWidth * (0.34f + 0.28f * (1f - remaining * remaining));

        paint.setColor(0xFF39FF9B);
        paint.setAlpha(Math.round(58 * remaining));
        paint.setStrokeWidth(8f * scale);
        canvas.drawCircle(x, y, radius, paint);
        paint.setAlpha(Math.round(215 * remaining));
        paint.setStrokeWidth(2.5f * scale);
        canvas.drawCircle(x, y, radius, paint);

        float lift = heroWidth * 0.34f * progress;
        paint.setColor(0xFFA9FFD0);
        paint.setAlpha(Math.round(245 * remaining));
        paint.setStrokeWidth(3f * scale);
        drawCross(canvas, x - heroWidth * 0.46f, y + heroWidth * 0.14f - lift, 7f * scale);
        drawCross(canvas, x + heroWidth * 0.46f, y - heroWidth * 0.03f - lift, 6f * scale);
        drawCross(canvas, x + heroWidth * 0.10f, y - heroWidth * 0.41f - lift, 5f * scale);
    }

    private void drawCross(Canvas canvas, float x, float y, float halfLength) {
        canvas.drawLine(x - halfLength, y, x + halfLength, y, paint);
        canvas.drawLine(x, y - halfLength, x, y + halfLength, paint);
    }
}
