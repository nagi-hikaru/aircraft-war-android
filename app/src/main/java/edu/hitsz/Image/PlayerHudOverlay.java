package edu.hitsz.Image;

import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.LinearGradient;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.Shader;
import android.graphics.Typeface;

import androidx.core.graphics.ColorUtils;

import java.text.NumberFormat;

/** 绘制左上角的生命值和本局分数。 */
public final class PlayerHudOverlay {
    private static final float MARGIN = 12f;
    private static final float CONTENT_LEFT = 12f;
    private static final float CONTENT_RIGHT = 162f;
    private static final float BAR_TOP = 27f;
    private static final float BAR_BOTTOM = 35f;
    private static final float HEALTH_BASELINE = 20f;
    private static final float SCORE_BASELINE = 58f;
    private static final float SCORE_TEXT_SIZE = 20f;
    private static final int TEXT_COLOR = 0xFFCEE5FA;
    private static final int SCORE_COLOR = 0xFFFFE195;
    private static final int HEALTH_FULL = 0xFF56E9B2;
    private static final int HEALTH_HALF = 0xFFFFBD58;
    private static final int HEALTH_LOW = 0xFFFF6576;

    private final Path heart = new Path();
    private final Path scoreIcon = new Path();
    private final Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint text = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Typeface numberTypeface = Typeface.create("sans-serif-condensed", Typeface.BOLD);
    private final NumberFormat scoreFormat = NumberFormat.getIntegerInstance();
    private final String healthLabel;
    private final String scoreLabel;

    private int lastHp = -1;
    private int lastMaxHp = -1;
    private int lastScore = -1;
    private float healthFraction;
    private Shader healthFill;
    private String hpText;
    private String maxHpText;
    private String scoreText;
    private float scoreTextSize;

    public PlayerHudOverlay(String healthLabel, String scoreLabel) {
        this.healthLabel = healthLabel;
        this.scoreLabel = scoreLabel;
        text.setShadowLayer(2f, 0f, 1f, 0xE6001028);

        heart.moveTo(18.5f, 21f);
        heart.cubicTo(16f, 19f, 12f, 16.4f, 12f, 13.9f);
        heart.cubicTo(12f, 10.3f, 16.6f, 9.7f, 18.5f, 12.7f);
        heart.cubicTo(20.4f, 9.7f, 25f, 10.3f, 25f, 13.9f);
        heart.cubicTo(25f, 16.4f, 21f, 19f, 18.5f, 21f);
        heart.close();

        scoreIcon.moveTo(18.5f, 46f);
        scoreIcon.lineTo(24.5f, 52f);
        scoreIcon.lineTo(18.5f, 58f);
        scoreIcon.lineTo(12.5f, 52f);
        scoreIcon.close();
    }

    public void draw(Canvas canvas, float scale, int hp, int maxHp, int score) {
        updateValues(hp, maxHp, score);
        int saveCount = canvas.save();
        canvas.translate(MARGIN * scale, MARGIN * scale);
        canvas.scale(scale, scale);

        drawHealth(canvas);
        drawScore(canvas);
        canvas.restoreToCount(saveCount);
    }

    private void updateValues(int hp, int maxHp, int score) {
        if (hp != lastHp || maxHp != lastMaxHp) {
            lastHp = hp;
            lastMaxHp = maxHp;
            hpText = Integer.toString(hp);
            maxHpText = "/ " + maxHp;
            healthFraction = Math.max(0f, Math.min(1f, hp / (float) Math.max(1, maxHp)));
            int healthColor = healthFraction <= .5f
                    ? ColorUtils.blendARGB(HEALTH_LOW, HEALTH_HALF, healthFraction * 2f)
                    : ColorUtils.blendARGB(HEALTH_HALF, HEALTH_FULL, (healthFraction - .5f) * 2f);
            int shaded = ColorUtils.blendARGB(healthColor, 0xFF13263A, .34f);
            healthFill = new LinearGradient(0f, BAR_TOP, 0f, BAR_BOTTOM,
                    healthColor, shaded, Shader.TileMode.CLAMP);
        }
        if (score != lastScore) {
            lastScore = score;
            scoreText = scoreFormat.format(score);
            text.setTypeface(numberTypeface);
            text.setTextSize(SCORE_TEXT_SIZE);
            float availableWidth = CONTENT_RIGHT - 58f;
            scoreTextSize = SCORE_TEXT_SIZE * Math.min(1f, availableWidth / text.measureText(scoreText));
        }
    }

    private void drawHealth(Canvas canvas) {
        paint.setColor(0xFF8BDEFB);
        canvas.drawPath(heart, paint);
        drawLabel(canvas, healthLabel, HEALTH_BASELINE);

        text.setTextAlign(Paint.Align.RIGHT);
        text.setTypeface(numberTypeface);
        text.setTextSize(10.5f);
        text.setColor(0xFFAAC8E4);
        canvas.drawText(maxHpText, CONTENT_RIGHT, HEALTH_BASELINE, text);
        float hpRight = CONTENT_RIGHT - text.measureText(maxHpText) - 4f;
        text.setTextSize(16.5f);
        text.setColor(Color.WHITE);
        canvas.drawText(hpText, hpRight, HEALTH_BASELINE, text);

        paint.setColor(0xFF487397);
        canvas.drawRoundRect(CONTENT_LEFT - .5f, BAR_TOP - .5f, CONTENT_RIGHT + .5f,
                BAR_BOTTOM + .5f, 2.5f, 2.5f, paint);
        paint.setColor(0xFF071426);
        canvas.drawRoundRect(CONTENT_LEFT, BAR_TOP, CONTENT_RIGHT, BAR_BOTTOM, 2f, 2f, paint);
        if (healthFraction > 0f) {
            float filled = (CONTENT_RIGHT - CONTENT_LEFT) * healthFraction;
            float radius = Math.min(2f, filled * .5f);
            paint.setColor(Color.WHITE);
            paint.setShader(healthFill);
            canvas.drawRoundRect(CONTENT_LEFT, BAR_TOP, CONTENT_LEFT + filled, BAR_BOTTOM,
                    radius, radius, paint);
            paint.setShader(null);
        }
        paint.setColor(0x60030715);
        paint.setStrokeWidth(1f);
        for (int division = 1; division < 4; division++) {
            float x = CONTENT_LEFT + (CONTENT_RIGHT - CONTENT_LEFT) * division / 4f;
            canvas.drawLine(x, BAR_TOP, x, BAR_BOTTOM, paint);
        }
    }

    private void drawScore(Canvas canvas) {
        paint.setStyle(Paint.Style.STROKE);
        paint.setStrokeWidth(1.15f);
        paint.setColor(SCORE_COLOR);
        canvas.drawPath(scoreIcon, paint);
        paint.setStyle(Paint.Style.FILL);
        canvas.drawCircle(18.5f, 52f, 1.5f, paint);
        drawLabel(canvas, scoreLabel, 57f);

        text.setTextAlign(Paint.Align.RIGHT);
        text.setTypeface(numberTypeface);
        text.setTextSize(scoreTextSize);
        text.setColor(SCORE_COLOR);
        canvas.drawText(scoreText, CONTENT_RIGHT, SCORE_BASELINE, text);
    }

    private void drawLabel(Canvas canvas, String label, float baseline) {
        text.setTextAlign(Paint.Align.LEFT);
        text.setTypeface(Typeface.DEFAULT_BOLD);
        text.setTextSize(13f);
        text.setColor(TEXT_COLOR);
        canvas.drawText(label, 31f, baseline, text);
    }
}
