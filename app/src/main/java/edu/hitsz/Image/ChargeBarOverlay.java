package edu.hitsz.Image;

import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.Typeface;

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
        paint.setTextSize(15f);
    }

    public void draw(Canvas canvas, float width, float height, float fraction, boolean shieldActive) {
        float barWidth = Math.min(width * 0.65f, 290f);
        float left = (width - barWidth) / 2f;
        float right = left + barWidth;
        float bottom = height - BOTTOM_MARGIN;
        float top = bottom - HEIGHT;

        paint.setColor(0xFFFFF0BC);
        paint.setShadowLayer(2f, 0f, 1f, 0xE600091A);
        canvas.drawText(shieldActive ? shieldLabel : chargeLabel, width / 2f, top - 7f, paint);
        paint.clearShadowLayer();
        paint.setColor(0xFF8F7750);
        canvas.drawRoundRect(left, top, right, bottom, 6f, 6f, paint);
        paint.setColor(0xFF19283D);
        canvas.drawRoundRect(left + BORDER, top + BORDER, right - BORDER,
                bottom - BORDER, 4f, 4f, paint);
        if (fraction > 0f) {
            float innerLeft = left + BORDER;
            float filledWidth = (barWidth - 2 * BORDER) * fraction;
            paint.setColor(0xFFFFC65A);
            canvas.drawRoundRect(innerLeft, top + BORDER, innerLeft + filledWidth,
                    bottom - BORDER, 4f, 4f, paint);
        }
    }
}
