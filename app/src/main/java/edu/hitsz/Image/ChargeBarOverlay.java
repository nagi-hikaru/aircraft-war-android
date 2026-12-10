package edu.hitsz.Image;

import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.Typeface;

/** 根据游戏逻辑传入的比例绘制充能进度或护盾剩余时间。 */
public final class ChargeBarOverlay {
    private static final float HEIGHT = 12f;
    private static final float BOTTOM_MARGIN = 18f;
    private static final float BORDER = 2f;

    private final Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final String chargeLabel;
    private final String shieldLabel;

    public ChargeBarOverlay(String chargeLabel, String shieldLabel) {
        this.chargeLabel = chargeLabel;
        this.shieldLabel = shieldLabel;
        paint.setTextAlign(Paint.Align.CENTER);
        paint.setTypeface(Typeface.DEFAULT_BOLD);
    }

    public void draw(Canvas canvas, float width, float height, float scale,
                     float fraction, boolean shieldActive) {
        float barWidth = Math.min(width * 0.65f, 290f * scale);
        float left = (width - barWidth) / 2f;
        float right = left + barWidth;
        float bottom = height - BOTTOM_MARGIN * scale;
        float top = bottom - HEIGHT * scale;
        float border = BORDER * scale;
        float outerRadius = 6f * scale;
        float innerRadius = 4f * scale;

        paint.setColor(0xFFFFF0BC);
        paint.setTextSize(15f * scale);
        paint.setShadowLayer(2f * scale, 0f, scale, 0xE600091A);
        canvas.drawText(shieldActive ? shieldLabel : chargeLabel, width / 2f, top - 7f * scale, paint);
        paint.clearShadowLayer();
        paint.setColor(0xFF8F7750);
        canvas.drawRoundRect(left, top, right, bottom, outerRadius, outerRadius, paint);
        paint.setColor(0xFF19283D);
        canvas.drawRoundRect(left + border, top + border, right - border,
                bottom - border, innerRadius, innerRadius, paint);
        if (fraction > 0f) {
            float innerLeft = left + border;
            float filledWidth = (barWidth - 2f * border) * fraction;
            paint.setColor(0xFFFFC65A);
            canvas.drawRoundRect(innerLeft, top + border, innerLeft + filledWidth,
                    bottom - border, innerRadius, innerRadius, paint);
        }
    }
}
