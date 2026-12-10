package edu.hitsz.Image;

import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.Rect;
import android.graphics.RectF;
import android.os.SystemClock;

/** 绘制画面两侧的霜冻效果，结束前逐渐淡出。 */
public final class FreezeOverlay {
    // 显示时长与敌方子弹、王牌敌机的最长冻结时间一致。
    private static final int DURATION_MS = 5000;
    private static final int FADE_OUT_MS = 450;
    private static final int MAX_ALPHA = 195;
    private static final float MAX_EDGE_WIDTH_FRACTION = 0.17f;

    private final Bitmap frost;
    private final Rect leftSource;
    private final Rect rightSource;
    private final RectF edgeBounds = new RectF();
    private final Paint paint = new Paint(Paint.FILTER_BITMAP_FLAG);
    private long visibleUntilMs;

    public FreezeOverlay(Bitmap frost) {
        this.frost = frost;
        int stripWidth = frost.getWidth() / 2;
        leftSource = new Rect(0, 0, stripWidth, frost.getHeight());
        rightSource = new Rect(stripWidth, 0, frost.getWidth(), frost.getHeight());
    }

    public void activate() {
        visibleUntilMs = SystemClock.elapsedRealtime() + DURATION_MS;
    }

    public long getVisibleUntilMs() {
        return visibleUntilMs;
    }

    public void draw(Canvas canvas, float width, float height, long visibleUntilMs) {
        long remainingMs = visibleUntilMs - SystemClock.elapsedRealtime();
        if (remainingMs <= 0) return;

        paint.setAlpha(Math.round(MAX_ALPHA * Math.min(1f, remainingMs / (float) FADE_OUT_MS)));
        float edgeWidth = Math.min(width * MAX_EDGE_WIDTH_FRACTION,
                height * leftSource.width() / frost.getHeight());
        edgeBounds.set(0f, 0f, edgeWidth, height);
        canvas.drawBitmap(frost, leftSource, edgeBounds, paint);
        edgeBounds.set(width - edgeWidth, 0f, width, height);
        canvas.drawBitmap(frost, rightSource, edgeBounds, paint);
    }
}
