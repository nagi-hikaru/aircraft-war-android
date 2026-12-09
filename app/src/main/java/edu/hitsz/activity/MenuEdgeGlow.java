package edu.hitsz.activity;

import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.ColorFilter;
import android.graphics.Matrix;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.PathMeasure;
import android.graphics.PixelFormat;
import android.graphics.drawable.Drawable;
import android.view.View;

final class MenuEdgeGlow extends Drawable {
    private static final double TURN = 2 * Math.PI;

    private final View button;
    private final int artworkWidth;
    private final int artworkHeight;
    private final int glowColor;
    private final float phase;
    private final float strokeScale;
    private final PathMeasure border;
    private final float borderLength;
    private final Path streak = new Path();
    private final Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private float progress = Float.NaN;
    private int alpha = 255;

    MenuEdgeGlow(View button, Path outline, int width, int height, int glowColor) {
        this.button = button;
        artworkWidth = width;
        artworkHeight = height;
        this.glowColor = glowColor;
        phase = (button.getId() & 31) * .618034f;
        strokeScale = Math.min(width, height) / 185f;

        // Trace just inside the cutout, over the metallic rim in the original artwork.
        Path rim = new Path(outline);
        Matrix inset = new Matrix();
        inset.setScale(.984f, .925f, width / 2f, height / 2f);
        rim.transform(inset);
        border = new PathMeasure(rim, true);
        borderLength = border.getLength();

        paint.setStyle(Paint.Style.STROKE);
        paint.setStrokeCap(Paint.Cap.ROUND);
        paint.setStrokeJoin(Paint.Join.ROUND);
    }

    void update(float progress) {
        if (!button.isShown()) return;
        this.progress = progress;
        invalidateSelf();
    }

    void clear() {
        progress = Float.NaN;
        if (button.isShown()) invalidateSelf();
    }

    @Override
    public void draw(Canvas canvas) {
        if (getBounds().isEmpty() || Float.isNaN(progress)) return;
        float wave = wave(5 * progress + phase);
        float drift = wave(2 * progress - phase);
        float pulse = wave(7 * progress - phase);
        float lead = (3 * progress + phase + .035f * drift) * borderLength;
        float follow = (-2 * progress + phase + .42f + .04f * wave) * borderLength;

        canvas.save();
        canvas.translate(getBounds().left, getBounds().top);
        canvas.scale(getBounds().width() / (float) artworkWidth,
                getBounds().height() / (float) artworkHeight);
        drawStreak(canvas, lead, (.09f + .085f * wave) * borderLength, .58f + .42f * pulse);
        drawStreak(canvas, follow, (.035f + .035f * drift) * borderLength, .23f + .45f * wave);
        canvas.restore();
    }

    private void drawStreak(Canvas canvas, float center, float length, float intensity) {
        stroke(canvas, center, length, 13f, glowColor, intensity * 62);
        stroke(canvas, center, length * .76f, 6f, glowColor, intensity * 163);
        stroke(canvas, center, length * .48f, 2.4f, Color.WHITE, intensity * 219);
    }

    private void stroke(Canvas canvas, float center, float length, float width, int color, float opacity) {
        float start = (center - length / 2f) % borderLength;
        if (start < 0) start += borderLength;
        float end = start + length;
        streak.rewind();
        border.getSegment(start, Math.min(end, borderLength), streak, true);
        if (end > borderLength) border.getSegment(0, end - borderLength, streak, false);
        paint.setColor(color);
        paint.setAlpha(Math.round(opacity * alpha / 255f));
        paint.setStrokeWidth(width * strokeScale);
        canvas.drawPath(streak, paint);
    }

    private static float wave(float progress) {
        return .5f + .5f * (float) Math.sin(progress * TURN);
    }

    @Override
    public void setAlpha(int alpha) {
        this.alpha = alpha;
        invalidateSelf();
    }

    @Override
    public void setColorFilter(ColorFilter filter) {
        paint.setColorFilter(filter);
        invalidateSelf();
    }

    @Override
    public int getOpacity() {
        return PixelFormat.TRANSLUCENT;
    }
}
