package edu.hitsz.activity;

import android.content.Context;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.graphics.BitmapShader;
import android.graphics.BlurMaskFilter;
import android.graphics.Canvas;
import android.graphics.LinearGradient;
import android.graphics.Matrix;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.RadialGradient;
import android.graphics.Rect;
import android.graphics.RectF;
import android.graphics.Shader;
import android.util.AttributeSet;
import android.view.View;

import edu.hitsz.R;

public final class MenuFighterView extends View {
    private static final float SCENE_WIDTH = 941f;
    private static final float SCENE_HEIGHT = 1672f;
    private static final float PLUME_HEIGHT = 415f;
    private static final int PLUME_TOP_PADDING = 54;
    private static final RectF FIGHTER_BOUNDS = new RectF(18f, 1067f, 923f, 1344f);
    // Outline of the original foreground fighter in backdrop coordinates.
    private static final int[] FIGHTER_OUTLINE = {
            473, 1069, 486, 1071, 496, 1080, 503, 1094, 510, 1115, 537, 1135,
            564, 1153, 558, 1106, 557, 1090, 565, 1094, 574, 1105, 601, 1142,
            620, 1165, 671, 1182, 727, 1203, 779, 1223, 829, 1245, 883, 1266,
            917, 1300, 920, 1307, 915, 1317, 865, 1302, 799, 1284, 734, 1272,
            674, 1265, 638, 1262, 663, 1324, 662, 1334, 654, 1327, 619, 1288,
            609, 1313, 599, 1327, 577, 1335, 555, 1332, 539, 1320, 522, 1302,
            512, 1325, 502, 1338, 488, 1340, 462, 1340, 449, 1336, 440, 1317,
            429, 1304, 418, 1313, 403, 1330, 382, 1337, 361, 1333, 344, 1320,
            333, 1298, 325, 1286, 295, 1329, 289, 1334, 284, 1328, 305, 1274,
            308, 1261, 268, 1264, 215, 1271, 155, 1279, 93, 1294, 27, 1317,
            23, 1317, 20, 1308, 29, 1296, 65, 1261, 118, 1240, 181, 1216,
            228, 1198, 283, 1178, 328, 1167, 346, 1158, 373, 1102, 382, 1092,
            384, 1092, 376, 1116, 374, 1144, 416, 1118, 438, 1104, 448, 1084, 460, 1073
    };

    private final Bitmap fighter;
    private final Bitmap exhaust;
    private final Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG | Paint.FILTER_BITMAP_FLAG);
    private float progress;

    public MenuFighterView(Context context, AttributeSet attrs) {
        super(context, attrs);
        fighter = loadFighter();
        exhaust = createExhaust();
    }

    void update(float progress) {
        this.progress = progress;
        invalidate();
    }

    @Override
    protected void onDraw(Canvas canvas) {
        super.onDraw(canvas);
        float bob = -16f * wave(3f * progress);
        float sway = 7f * wave(2f * progress);
        float roll = .85f * wave(2f * progress);
        float thrust = wave(9f * progress);

        canvas.save();
        canvas.scale(getWidth() / SCENE_WIDTH, getHeight() / SCENE_HEIGHT);
        canvas.translate(sway, bob);
        canvas.rotate(roll, FIGHTER_BOUNDS.centerX(), FIGHTER_BOUNDS.centerY());
        drawExhaust(canvas, 382f, 1285f, 17f, thrust);
        drawExhaust(canvas, 572f, 1285f, -17f, wave(11f * progress + .17f));
        canvas.drawBitmap(fighter, null, FIGHTER_BOUNDS, paint);
        canvas.restore();
    }

    private void drawExhaust(Canvas canvas, float x, float y, float direction, float pulse) {
        canvas.save();
        canvas.translate(x, y);
        canvas.rotate(direction);
        canvas.scale(1f + .07f * pulse, 1f + .08f * pulse);
        paint.setAlpha(Math.round(237f + 15f * pulse));
        canvas.drawBitmap(exhaust, -exhaust.getWidth() / 2f, -PLUME_TOP_PADDING, paint);
        paint.setAlpha(255);
        canvas.restore();
    }

    private static Bitmap createExhaust() {
        Bitmap exhaust = Bitmap.createBitmap(170, (int) PLUME_HEIGHT + PLUME_TOP_PADDING + 28,
                Bitmap.Config.ARGB_8888);
        Canvas canvas = new Canvas(exhaust);
        canvas.translate(exhaust.getWidth() / 2f, PLUME_TOP_PADDING);
        Paint plumePaint = new Paint(Paint.ANTI_ALIAS_FLAG);
        plumePaint.setShader(new RadialGradient(0f, 19f, 57f, 0x9C6BEDFF, 0x006BEDFF,
                Shader.TileMode.CLAMP));
        canvas.drawCircle(0f, 19f, 57f, plumePaint);

        Shader glow = new LinearGradient(0f, 0f, 0f, PLUME_HEIGHT,
                new int[]{0xB345D9FF, 0x8918BFFF, 0x441083FF, 0x001083FF},
                new float[]{0f, .25f, .66f, 1f}, Shader.TileMode.CLAMP);
        Shader flame = new LinearGradient(0f, 0f, 0f, PLUME_HEIGHT,
                new int[]{0xFFE9FFFF, 0xD585F5FF, 0x7927CCFF, 0x001AAEFF},
                new float[]{0f, .18f, .56f, 1f}, Shader.TileMode.CLAMP);
        Shader core = new LinearGradient(0f, 0f, 0f, PLUME_HEIGHT,
                new int[]{0xFFFFFFFF, 0x9AC5FFFF, 0x001AAEFF},
                new float[]{0f, .20f, .67f}, Shader.TileMode.CLAMP);
        drawPlume(canvas, plumePaint, glow, 49f, 24f, 19f);
        drawPlume(canvas, plumePaint, flame, 29f, 12f, 9f);
        drawPlume(canvas, plumePaint, core, 14f, 3f, 4f);
        return exhaust;
    }

    private static void drawPlume(Canvas canvas, Paint paint, Shader shader,
                                  float nozzleHalfWidth, float tipHalfWidth, float feather) {
        Path plume = new Path();
        plume.moveTo(-nozzleHalfWidth, 0f);
        plume.cubicTo(-nozzleHalfWidth, 108f, -tipHalfWidth * 1.6f, 310f, -tipHalfWidth, PLUME_HEIGHT);
        plume.lineTo(tipHalfWidth, PLUME_HEIGHT);
        plume.cubicTo(tipHalfWidth * 1.6f, 310f, nozzleHalfWidth, 108f, nozzleHalfWidth, 0f);
        plume.close();
        paint.setShader(shader);
        paint.setMaskFilter(new BlurMaskFilter(feather, BlurMaskFilter.Blur.NORMAL));
        canvas.drawPath(plume, paint);
    }

    private static float wave(float turns) {
        return (float) Math.sin(turns * 2 * Math.PI);
    }

    private Bitmap loadFighter() {
        Bitmap source = BitmapFactory.decodeResource(getResources(), R.drawable.difficulty_backdrop);
        Rect bounds = new Rect();
        FIGHTER_BOUNDS.round(bounds);
        Bitmap cutout = Bitmap.createBitmap(bounds.width(), bounds.height(), Bitmap.Config.ARGB_8888);

        Path outline = new Path();
        outline.moveTo(FIGHTER_OUTLINE[0], FIGHTER_OUTLINE[1]);
        for (int i = 2; i < FIGHTER_OUTLINE.length; i += 2) {
            outline.lineTo(FIGHTER_OUTLINE[i], FIGHTER_OUTLINE[i + 1]);
        }
        outline.close();
        outline.offset(-bounds.left, -bounds.top);

        BitmapShader shader = new BitmapShader(source, Shader.TileMode.CLAMP, Shader.TileMode.CLAMP);
        Matrix offset = new Matrix();
        offset.setTranslate(-bounds.left, -bounds.top);
        shader.setLocalMatrix(offset);
        Paint cutoutPaint = new Paint(Paint.ANTI_ALIAS_FLAG | Paint.FILTER_BITMAP_FLAG);
        cutoutPaint.setShader(shader);
        new Canvas(cutout).drawPath(outline, cutoutPaint);
        return cutout;
    }
}
