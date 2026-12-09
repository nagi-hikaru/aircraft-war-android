package edu.hitsz.activity;

import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.ColorFilter;
import android.graphics.LinearGradient;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.PixelFormat;
import android.graphics.Rect;
import android.graphics.Shader;
import android.graphics.drawable.Drawable;

final class GameDialogPanel extends Drawable {
    private static final int[] FILL_COLORS = {0xFF0F356E, 0xFF091B3D, 0xFF081B42};
    private static final int[] BORDER_COLORS = {0xFFB5F8FF, 0xFF288DDE, 0xFF81E9FF};

    private final float density;
    private final int minimumHeight;
    private final Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Path outerEdge = new Path();
    private final Path innerEdge = new Path();
    private final Path highlights = new Path();
    private Shader fill;
    private Shader border;
    private int alpha = 255;

    GameDialogPanel(float density, int minimumHeightDp) {
        this.density = density;
        minimumHeight = Math.round(minimumHeightDp * density);
    }

    @Override
    public int getMinimumHeight() {
        return minimumHeight;
    }

    @Override
    protected void onBoundsChange(Rect bounds) {
        if (bounds.isEmpty()) return;

        float edgeInset = 5f * density;
        float top = bounds.top + edgeInset;
        float bottom = bounds.bottom - edgeInset;
        float left = bounds.left + edgeInset;
        float right = bounds.right - edgeInset;
        traceEdge(outerEdge, bounds, edgeInset, 14f * density);
        traceEdge(innerEdge, bounds, 8.5f * density, 12f * density);

        float width = right - left;
        highlights.rewind();
        highlights.moveTo(left + width * .35f, top);
        highlights.lineTo(right - width * .35f, top);
        highlights.moveTo(left + width * .10f, bottom);
        highlights.lineTo(left + width * .19f, bottom);
        highlights.moveTo(right - width * .19f, bottom);
        highlights.lineTo(right - width * .10f, bottom);

        fill = new LinearGradient(0, top, 0, bottom, FILL_COLORS, null, Shader.TileMode.CLAMP);
        border = new LinearGradient(0, top, 0, bottom, BORDER_COLORS, null, Shader.TileMode.CLAMP);
    }

    private static void traceEdge(Path edge, Rect bounds, float inset, float cut) {
        float left = bounds.left + inset;
        float right = bounds.right - inset;
        float top = bounds.top + inset;
        float bottom = bounds.bottom - inset;
        float corner = Math.max(0f, Math.min(cut, Math.min(right - left, bottom - top) / 2f));
        edge.rewind();
        edge.moveTo(left + corner, top);
        edge.lineTo(right - corner, top);
        edge.lineTo(right, top + corner);
        edge.lineTo(right, bottom - corner);
        edge.lineTo(right - corner, bottom);
        edge.lineTo(left + corner, bottom);
        edge.lineTo(left, bottom - corner);
        edge.lineTo(left, top + corner);
        edge.close();
    }

    @Override
    public void draw(Canvas canvas) {
        if (getBounds().isEmpty()) return;

        stroke(canvas, outerEdge, 0x4C24AEFF, 5f, null);
        paint.setStyle(Paint.Style.FILL);
        paint.setColor(Color.WHITE);
        paint.setAlpha(alpha);
        paint.setShader(fill);
        canvas.drawPath(outerEdge, paint);
        stroke(canvas, outerEdge, Color.WHITE, 1.6f, border);
        stroke(canvas, innerEdge, 0x5A44A9FB, 1f, null);
        stroke(canvas, highlights, 0xFFC4F8FF, 1.8f, null);
    }

    private void stroke(Canvas canvas, Path path, int color, float widthDp, Shader shader) {
        paint.setStyle(Paint.Style.STROKE);
        paint.setStrokeWidth(widthDp * density);
        paint.setColor(color);
        paint.setAlpha(Color.alpha(color) * alpha / 255);
        paint.setShader(shader);
        canvas.drawPath(path, paint);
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
