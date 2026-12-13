package edu.hitsz.activity;

import android.animation.ValueAnimator;
import android.content.Context;
import android.content.res.ColorStateList;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.graphics.BitmapShader;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.LightingColorFilter;
import android.graphics.LinearGradient;
import android.graphics.Matrix;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.PorterDuff;
import android.graphics.PorterDuffXfermode;
import android.graphics.Rect;
import android.graphics.Shader;
import android.graphics.drawable.BitmapDrawable;
import android.graphics.drawable.Drawable;
import android.graphics.drawable.LayerDrawable;
import android.graphics.drawable.RippleDrawable;
import android.graphics.drawable.ShapeDrawable;
import android.graphics.drawable.shapes.PathShape;
import android.view.Gravity;
import android.view.View;
import android.view.animation.LinearInterpolator;
import android.widget.FrameLayout;
import android.widget.ImageButton;
import android.widget.ImageView;

import java.util.ArrayList;
import java.util.List;

import edu.hitsz.R;
import edu.hitsz.music.GameAudioSettings;

/** 从菜单原图裁切素材，并依据原图坐标放置按钮、标题和装饰图层。 */
final class MenuArtwork {
    private static final int GOLD_GLOW = 0xFFFFBB58;
    private static final int BLUE_GLOW = 0xFF66D7FF;
    private static final int[] CORNER_OUTLINE = {
            22, 2, 80, 2, 99, 23, 99, 72, 80, 94, 20, 94, 2, 72, 2, 23
    };
    private static final int[] DIFFICULTY_OUTLINE = {
            0, 48, 9, 1, 23, 1, 25, 7, 92, 7, 100, 48, 92, 99, 9, 99
    };
    private static final Rect LOGO_REGION = new Rect(22, 48, 919, 400);
    private static final Rect SETTINGS_REGION = new Rect(21, 20, 112, 100);
    private static final Rect AUDIO_REGION = new Rect(831, 20, 919, 100);
    private static final Rect START_REGION = new Rect(106, 658, 835, 843);
    private static final Rect LEFT_SPLIT_REGION = new Rect(START_REGION.left, START_REGION.top,
            497, START_REGION.bottom);
    private static final Rect RIGHT_SPLIT_REGION = new Rect(421, START_REGION.top,
            START_REGION.right, START_REGION.bottom);
    private static final int[] SPLIT_CRACK = {
            489, 3, 480, 33, 467, 44, 475, 59, 463, 78, 449, 86, 455, 105,
            442, 119, 446, 136, 431, 150, 437, 161, 428, 181
    };
    private static final Rect PLANE_ICON_REGION = new Rect(13, 20, 137, 127);
    private static final Rect RANK_REGION = new Rect(143, 853, 800, 1021);
    private static final Rect LOCAL_RANK_REGION = mapSplitRegion(RANK_REGION, LEFT_SPLIT_REGION);
    private static final Rect CLOUD_RANK_REGION = mapSplitRegion(RANK_REGION, RIGHT_SPLIT_REGION);
    private static final Rect BACK_REGION = new Rect(20, 1555, 203, 1645);
    private static final Rect RANK_PANEL_REGION = new Rect(20, 226, 921, 1373);

    private final List<MenuEdgeGlow> edgeGlows = new ArrayList<>();
    private final ValueAnimator menuAnimator = ValueAnimator.ofFloat(0f, 1f);
    private final ImageView background;
    private final MenuFighterView fighter;
    private Bitmap animatedBackdrop;
    private boolean fighterLayerEnabled;
    private boolean buttonGlowEnabled = true;
    private float animationProgress;

    MenuArtwork(FrameLayout artFrame) {
        background = artFrame.findViewById(R.id.menu_background);
        fighter = artFrame.findViewById(R.id.menu_fighter);
        setFighterLayerEnabled(ValueAnimator.areAnimatorsEnabled());
        menuAnimator.setDuration(12600);
        menuAnimator.setRepeatCount(ValueAnimator.INFINITE);
        menuAnimator.setInterpolator(new LinearInterpolator());
        menuAnimator.addUpdateListener(animation -> {
            animationProgress = (float) animation.getAnimatedValue();
            fighter.update(animationProgress);
            if (buttonGlowEnabled) {
                for (MenuEdgeGlow glow : edgeGlows) glow.update(animationProgress);
            }
        });

        Bitmap home = BitmapFactory.decodeResource(artFrame.getResources(), R.drawable.home_arcade);
        Bitmap difficulty = BitmapFactory.decodeResource(artFrame.getResources(), R.drawable.difficulty_arcade);
        ImageView logo = artFrame.findViewById(R.id.menu_home_logo);
        logo.setImageBitmap(cropLogo(home));

        setArtwork(artFrame.findViewById(R.id.button_home_settings), home, SETTINGS_REGION,
                BLUE_GLOW, CORNER_OUTLINE);
        setArtwork(artFrame.findViewById(R.id.button_home_audio), home, AUDIO_REGION,
                BLUE_GLOW, CORNER_OUTLINE);
        setArtwork(artFrame.findViewById(R.id.button_start), home, START_REGION, GOLD_GLOW,
                0, 50, 9, 8, 11, 1, 89, 1, 92, 5, 100, 50, 100, 56, 93, 91, 91, 98, 10, 98, 7, 90, 0, 59);
        setArtwork(artFrame.findViewById(R.id.button_rank), home, RANK_REGION, BLUE_GLOW,
                0, 45, 8, 8, 10, 3, 89, 3, 91, 8, 100, 45, 100, 55, 92, 92, 90, 98, 10, 98, 7, 93, 0, 56);
        ModeButton singlePlayer = artFrame.findViewById(R.id.button_mode_local);
        ModeButton multiplayer = artFrame.findViewById(R.id.button_mode_online);
        Bitmap hero = BitmapFactory.decodeResource(artFrame.getResources(), R.drawable.hero_aircraft);
        setLobbyArtwork(artFrame.findViewById(R.id.button_random_match), home, hero, R.string.lobby_random);
        setLobbyArtwork(artFrame.findViewById(R.id.button_create_room), home, hero, R.string.lobby_create);
        setLobbyArtwork(artFrame.findViewById(R.id.button_join_room), home, hero, R.string.lobby_join);
        setSplitArtwork(singlePlayer, home, hero, false, false);
        setSplitArtwork(multiplayer, home, hero, false, true);
        setSplitArtwork(artFrame.findViewById(R.id.button_rank_local), home, hero, true, false);
        setSplitArtwork(artFrame.findViewById(R.id.button_rank_cloud), home, hero, true, true);
        setArtwork(artFrame.findViewById(R.id.button_easy), difficulty,
                new Rect(91, 510, 855, 701), 0xFF67FFB1, DIFFICULTY_OUTLINE);
        setArtwork(artFrame.findViewById(R.id.button_medium), difficulty,
                new Rect(91, 732, 855, 924), BLUE_GLOW, DIFFICULTY_OUTLINE);
        setArtwork(artFrame.findViewById(R.id.button_hell), difficulty,
                new Rect(90, 952, 856, 1148), 0xFFFF8069, DIFFICULTY_OUTLINE);
        setArtwork(artFrame.findViewById(R.id.button_menu_back), difficulty, BACK_REGION, BLUE_GLOW,
                10, 13, 89, 13, 99, 37, 99, 60, 89, 84, 10, 84, 1, 60, 1, 37);

        int artWidth = home.getWidth();
        int artHeight = home.getHeight();
        Rect scene = new Rect(0, 0, artWidth, artHeight);
        artFrame.addOnLayoutChangeListener((view, left, top, right, bottom,
                oldLeft, oldTop, oldRight, oldBottom) -> {
            int width = right - left;
            int height = bottom - top;
            if (width <= 0 || height <= 0) return;

            boolean portrait = height >= width;
            background.setScaleType(portrait ? ImageView.ScaleType.FIT_XY : ImageView.ScaleType.FIT_CENTER);
            float scale = Math.min(width / (float) artWidth, height / (float) artHeight);
            float scaleX = portrait ? width / (float) artWidth : scale;
            float scaleY = portrait ? height / (float) artHeight : scale;
            float x = (width - artWidth * scaleX) / 2f;
            float y = (height - artHeight * scaleY) / 2f;

            place(artFrame, R.id.menu_fighter, x, y, scaleX, scaleY, scene);
            place(artFrame, R.id.menu_home_logo, x, y, scaleX, scaleY, LOGO_REGION);
            place(artFrame, R.id.button_home_settings, x, y, scaleX, scaleY, SETTINGS_REGION);
            place(artFrame, R.id.button_home_audio, x, y, scaleX, scaleY, AUDIO_REGION);
            place(artFrame, R.id.button_start, x, y, scaleX, scaleY, START_REGION);
            place(artFrame, R.id.button_rank, x, y, scaleX, scaleY, RANK_REGION);
            place(artFrame, R.id.button_rank_local, x, y, scaleX, scaleY, LOCAL_RANK_REGION);
            place(artFrame, R.id.button_rank_cloud, x, y, scaleX, scaleY, CLOUD_RANK_REGION);
            place(artFrame, R.id.button_mode_local, x, y, scaleX, scaleY, LEFT_SPLIT_REGION);
            place(artFrame, R.id.button_mode_online, x, y, scaleX, scaleY, RIGHT_SPLIT_REGION);
            place(artFrame, R.id.button_random_match, x, y, scaleX, scaleY, new Rect(86, 620, 855, 814));
            place(artFrame, R.id.button_create_room, x, y, scaleX, scaleY, new Rect(86, 840, 463, 987));
            place(artFrame, R.id.button_join_room, x, y, scaleX, scaleY, new Rect(478, 840, 855, 987));
            place(artFrame, R.id.button_easy, x, y, scaleX, scaleY, new Rect(91, 538, 855, 702));
            place(artFrame, R.id.button_medium, x, y, scaleX, scaleY, new Rect(91, 719, 855, 883));
            place(artFrame, R.id.button_hell, x, y, scaleX, scaleY, new Rect(90, 900, 856, 1064));
            place(artFrame, R.id.rank_panel_art, x, y, scaleX, scaleY, RANK_PANEL_REGION);
            place(artFrame, R.id.rank_difficulty_tabs, x, y, scaleX, scaleY, new Rect(37, 350, 905, 437));
            place(artFrame, R.id.rank_header, x, y, scaleX, scaleY, new Rect(37, 450, 905, 506));
            place(artFrame, R.id.lv_rank, x, y, scaleX, scaleY, new Rect(39, 519, 903, 1195));
            place(artFrame, R.id.rank_status, x, y, scaleX, scaleY, new Rect(39, 519, 903, 1195));
            place(artFrame, R.id.rank_personal, x, y, scaleX, scaleY, new Rect(38, 1209, 904, 1340));
            place(artFrame, R.id.button_menu_back, x, y, scaleX, scaleY, BACK_REGION);
        });
    }

    void setAnimationRunning(boolean running) {
        boolean allowMotion = ValueAnimator.areAnimatorsEnabled();
        setFighterLayerEnabled(allowMotion);
        if (running && allowMotion) {
            if (!menuAnimator.isStarted()) {
                float resumeAt = animationProgress;
                menuAnimator.start();
                menuAnimator.setCurrentFraction(resumeAt);
            }
        } else if (menuAnimator.isStarted()) {
            menuAnimator.cancel();
            for (MenuEdgeGlow glow : edgeGlows) glow.clear();
        }
    }

    void setButtonGlowEnabled(boolean enabled) {
        if (buttonGlowEnabled == enabled) return;
        buttonGlowEnabled = enabled;
        if (!enabled) {
            for (MenuEdgeGlow glow : edgeGlows) glow.clear();
        }
    }

    private void setFighterLayerEnabled(boolean enabled) {
        if (fighterLayerEnabled == enabled) return;
        fighterLayerEnabled = enabled;
        if (enabled) {
            if (animatedBackdrop == null) animatedBackdrop = createAnimatedBackdrop();
            background.setImageBitmap(animatedBackdrop);
        } else {
            background.setImageResource(R.drawable.difficulty_backdrop);
        }
        fighter.setVisibility(enabled ? View.VISIBLE : View.INVISIBLE);
    }

    private Bitmap createAnimatedBackdrop() {
        Bitmap original = BitmapFactory.decodeResource(background.getResources(), R.drawable.difficulty_backdrop);
        Bitmap clean = BitmapFactory.decodeResource(background.getResources(), R.drawable.menu_backdrop);
        Bitmap backdrop = Bitmap.createBitmap(original.getWidth(), original.getHeight(), Bitmap.Config.ARGB_8888);
        Canvas canvas = new Canvas(backdrop);
        Rect bounds = new Rect(0, 0, backdrop.getWidth(), backdrop.getHeight());
        Paint paint = new Paint(Paint.FILTER_BITMAP_FLAG);
        canvas.drawBitmap(clean, null, bounds, paint);

        // Keep the original upper scene and feather into the clean plate above the fighter.
        Rect upperScene = new Rect(0, 0, bounds.right, 980);
        Rect transition = new Rect(0, upperScene.bottom, bounds.right, 1060);
        canvas.drawBitmap(original, upperScene, upperScene, paint);
        int layer = canvas.saveLayer(transition.left, transition.top, transition.right, transition.bottom, null);
        canvas.drawBitmap(original, transition, transition, paint);
        paint.setShader(new LinearGradient(0, transition.top, 0, transition.bottom,
                Color.WHITE, Color.TRANSPARENT, Shader.TileMode.CLAMP));
        paint.setXfermode(new PorterDuffXfermode(PorterDuff.Mode.DST_IN));
        canvas.drawRect(transition, paint);
        canvas.restoreToCount(layer);
        return backdrop;
    }

    static void bindRankPanel(ImageView panel) {
        Bitmap source = BitmapFactory.decodeResource(panel.getResources(), R.drawable.rank_backdrop);
        int[] outline = {
                235, 278, 274, 228, 645, 228, 682, 278, 652, 320, 766, 320, 775, 331,
                838, 331, 846, 335, 888, 335, 920, 367, 920, 1327, 893, 1350, 858, 1350,
                850, 1359, 715, 1359, 701, 1372, 201, 1372, 187, 1359, 101, 1359,
                91, 1350, 54, 1350, 22, 1326, 22, 370, 59, 334, 116, 334, 131, 320, 269, 320
        };
        Path shape = new Path();
        shape.moveTo(outline[0], outline[1]);
        for (int i = 2; i < outline.length; i += 2) {
            shape.lineTo(outline[i], outline[i + 1]);
        }
        shape.close();
        shape.offset(-RANK_PANEL_REGION.left, -RANK_PANEL_REGION.top);
        panel.setImageBitmap(clipArtwork(source, RANK_PANEL_REGION, shape));
    }

    private static Bitmap cropLogo(Bitmap source) {
        int width = LOGO_REGION.width();
        int height = LOGO_REGION.height();
        Rect bounds = new Rect(0, 0, width, height);
        Bitmap logo = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888);
        Canvas canvas = new Canvas(logo);
        Paint paint = new Paint(Paint.FILTER_BITMAP_FLAG);
        canvas.drawBitmap(source, LOGO_REGION, bounds, paint);

        // Feather the original logo artwork into the common backdrop at the crop edges.
        int[] colors = {Color.TRANSPARENT, Color.WHITE, Color.WHITE, Color.TRANSPARENT};
        paint.setXfermode(new PorterDuffXfermode(PorterDuff.Mode.DST_IN));
        paint.setShader(new LinearGradient(0, 0, width, 0, colors,
                new float[]{0, .027f, .973f, 1}, Shader.TileMode.CLAMP));
        canvas.drawRect(bounds, paint);
        paint.setShader(new LinearGradient(0, 0, 0, height, colors,
                new float[]{0, .07f, .93f, 1}, Shader.TileMode.CLAMP));
        canvas.drawRect(bounds, paint);
        return logo;
    }

    private static void place(View root, int id, float x, float y, float scaleX, float scaleY, Rect region) {
        View control = root.findViewById(id);
        FrameLayout.LayoutParams params = (FrameLayout.LayoutParams) control.getLayoutParams();
        int left = Math.round(x + region.left * scaleX);
        int top = Math.round(y + region.top * scaleY);
        int width = Math.round(x + region.right * scaleX) - left;
        int height = Math.round(y + region.bottom * scaleY) - top;
        if (params.leftMargin == left && params.topMargin == top
                && params.width == width && params.height == height) return;
        params.leftMargin = left;
        params.topMargin = top;
        params.width = width;
        params.height = height;
        params.gravity = Gravity.TOP | Gravity.LEFT;
        control.setLayoutParams(params);
    }

    static void refreshAudioButton(ImageButton audio) {
        Context context = audio.getContext();
        boolean enabled = GameAudioSettings.isEnabled(context);
        audio.setImageResource(enabled ? 0 : R.drawable.ic_home_sound_muted);
        audio.setContentDescription(context.getString(enabled ? R.string.game_mute : R.string.game_unmute));
    }

    private void setArtwork(View button, Bitmap source, Rect region, int glowColor, int... points) {
        int width = region.width();
        int height = region.height();
        Path outline = new Path();
        outline.moveTo(points[0] * width / 100f, points[1] * height / 100f);
        for (int i = 2; i < points.length; i += 2) {
            outline.lineTo(points[i] * width / 100f, points[i + 1] * height / 100f);
        }
        outline.close();

        setButtonArtwork(button, clipArtwork(source, region, outline), outline, glowColor);
    }

    private static Rect mapSplitRegion(Rect button, Rect half) {
        float scale = button.width() / (float) START_REGION.width();
        return new Rect(button.left + Math.round((half.left - START_REGION.left) * scale), button.top,
                button.left + Math.round((half.right - START_REGION.left) * scale), button.bottom);
    }

    // 复用首页按钮两端的金属包边和中间的无字纹理，按各自轮廓绘制高光与触控区域。
    private void setLobbyArtwork(ModeButton button, Bitmap home, Bitmap hero, int title) {
        boolean random = title == R.string.lobby_random;
        Rect source = random ? START_REGION : RANK_REGION;
        int width = random ? source.width() : 430;
        int height = source.height();
        int cap = random ? 119 : 74;
        int strip = random ? 336 : 398;
        Bitmap texture = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888);
        Canvas canvas = new Canvas(texture);
        Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG | Paint.FILTER_BITMAP_FLAG);
        canvas.drawBitmap(home, new Rect(strip, source.top, strip + 18, source.bottom),
                new Rect(0, 0, width, height), paint);
        drawMetalCap(canvas, paint, home, source, cap, cap, false);
        drawMetalCap(canvas, paint, home, source, cap, cap, true);

        int bevel = random ? 78 : 65;
        int inset = random ? 9 : 6;
        Path border = new Path();
        border.moveTo(0, height * .47f);
        border.lineTo(bevel, inset);
        border.lineTo(width - bevel, inset);
        border.lineTo(width, height * .47f);
        border.lineTo(width, height * .55f);
        border.lineTo(width - bevel, height - inset);
        border.lineTo(bevel, height - inset);
        border.lineTo(0, height * .55f);
        border.close();

        if (random) {
            canvas.drawBitmap(hero, PLANE_ICON_REGION, new Rect(136, 53, 226, 131), paint);
            canvas.drawBitmap(hero, PLANE_ICON_REGION, new Rect(190, 70, 268, 137), paint);
        } else {
            paint.setColor(0xFFE5FAFF);
            paint.setStrokeCap(Paint.Cap.ROUND);
            paint.setStrokeWidth(9f);
            canvas.drawLine(74, 84, 118, 84, paint);
            if (title == R.string.lobby_create) {
                canvas.drawLine(96, 62, 96, 106, paint);
            } else {
                canvas.drawLine(99, 65, 118, 84, paint);
                canvas.drawLine(99, 103, 118, 84, paint);
            }
        }
        paint.setFakeBoldText(true);
        paint.setTextSkewX(-.15f);
        paint.setTextSize(random ? 73 : 49);
        paint.setTextScaleX(1.08f);
        paint.setTextAlign(Paint.Align.CENTER);
        paint.setColor(Color.WHITE);
        paint.setShadowLayer(4, 1, 5, random ? 0xFF912500 : 0xFF001D65);
        float baseline = (height - paint.ascent() - paint.descent()) / 2f;
        canvas.drawText(button.getResources().getString(title), random ? 430 : 237, baseline, paint);
        button.setTouchOutline(border, width, height);
        setButtonArtwork(button, clipArtwork(texture, new Rect(0, 0, width, height), border),
                border, random ? GOLD_GLOW : BLUE_GLOW);
    }

    private void setSplitArtwork(ModeButton button, Bitmap home, Bitmap hero, boolean rank, boolean right) {
        Rect source = rank ? RANK_REGION : START_REGION;
        Rect position = right ? RIGHT_SPLIT_REGION : LEFT_SPLIT_REGION;
        int width = position.width();
        int height = position.height();
        int capWidth = rank ? 84 : 128;
        int sourceCapWidth = Math.round(capWidth * source.width() / (float) START_REGION.width());
        int stripLeft = rank ? 398 : source.left + 230;
        Rect strip = new Rect(stripLeft, source.top, stripLeft + (rank ? 18 : 22), source.bottom);
        Rect bounds = new Rect(0, 0, width, height);
        Bitmap texture = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888);
        Canvas canvas = new Canvas(texture);
        Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG | Paint.FILTER_BITMAP_FLAG);
        canvas.drawBitmap(home, strip, bounds, paint);
        drawMetalCap(canvas, paint, home, source, sourceCapWidth, capWidth, right);

        // Both sides use the same crack, with a narrow gap between their edges.
        int offset = (right ? 4 : -4) - position.left;
        Path crack = new Path();
        crack.moveTo(SPLIT_CRACK[0] + offset, SPLIT_CRACK[1]);
        for (int i = 2; i < SPLIT_CRACK.length; i += 2) {
            crack.lineTo(SPLIT_CRACK[i] + offset, SPLIT_CRACK[i + 1]);
        }
        Path outline = new Path(crack);
        int outerEdge = right ? width : 0;
        int inward = right ? -1 : 1;
        outline.lineTo(outerEdge + 73 * inward, height - 4);
        outline.lineTo(outerEdge + 53 * inward, height - 14);
        outline.lineTo(outerEdge, 109);
        outline.lineTo(outerEdge, 92);
        outline.lineTo(outerEdge + 65 * inward, 14);
        outline.lineTo(outerEdge + 80 * inward, 3);
        outline.close();

        int labelResource;
        if (rank) {
            Drawable icon = button.getContext().getDrawable(right ? R.drawable.ic_home_rank_cloud
                    : R.drawable.ic_home_rank_local);
            int iconLeft = right ? 219 : 81;
            icon.setBounds(iconLeft, 55, iconLeft + 76, 131);
            icon.draw(canvas);
            labelResource = right ? R.drawable.menu_cloud_rank_label : R.drawable.menu_local_rank_label;
        } else {
            drawModePlanes(canvas, paint, hero, right);
            labelResource = right ? R.drawable.menu_multiplayer_label : R.drawable.menu_single_player_label;
        }
        Bitmap label = BitmapFactory.decodeResource(button.getResources(), labelResource);
        float labelCenterX = right ? 131f : 236f;
        canvas.drawBitmap(label, labelCenterX - label.getWidth() / 2f,
                (height - label.getHeight()) / 2f, paint);
        drawSplitCrack(canvas, paint, crack, right, rank);
        button.setTouchOutline(outline, width, height);
        setButtonArtwork(button, clipArtwork(texture, bounds, outline), outline, rank ? BLUE_GLOW : GOLD_GLOW);
    }

    private static void drawMetalCap(Canvas canvas, Paint paint, Bitmap home, Rect source,
                                     int sourceCapWidth, int capWidth, boolean right) {
        int width = canvas.getWidth();
        int height = canvas.getHeight();
        Rect cap = new Rect(right ? source.right - sourceCapWidth : source.left, source.top,
                right ? source.right : source.left + sourceCapWidth, source.bottom);
        Rect capBounds = new Rect(right ? width - capWidth : 0, 0,
                right ? width : capWidth, height);
        int capLayer = canvas.saveLayer(capBounds.left, 0, capBounds.right, height, null);
        canvas.drawBitmap(home, cap, capBounds, paint);
        // Blend the inner edge of the original metal cap into the stretched center texture.
        int seam = right ? capBounds.left : capBounds.right;
        int insideCap = seam + (right ? 32 : -32);
        paint.setShader(new LinearGradient(seam, 0, insideCap, 0,
                Color.TRANSPARENT, Color.WHITE, Shader.TileMode.CLAMP));
        paint.setXfermode(new PorterDuffXfermode(PorterDuff.Mode.DST_IN));
        canvas.drawRect(capBounds, paint);
        canvas.restoreToCount(capLayer);
        paint.setShader(null);
        paint.setXfermode(null);
    }

    private static void drawModePlanes(Canvas canvas, Paint paint, Bitmap hero, boolean online) {
        if (online) {
            paint.setColorFilter(new LightingColorFilter(0xFF93CFFF, 0x00112230));
            canvas.drawBitmap(hero, PLANE_ICON_REGION, new Rect(244, 58, 310, 115), paint);
            canvas.drawBitmap(hero, PLANE_ICON_REGION, new Rect(197, 64, 266, 124), paint);
        } else {
            paint.setColorFilter(new LightingColorFilter(0xFFFFEDB5, 0x00241300));
            canvas.drawBitmap(hero, PLANE_ICON_REGION, new Rect(73, 52, 164, 131), paint);
        }
        paint.setColorFilter(null);
    }

    private static void drawSplitCrack(Canvas canvas, Paint paint, Path crack, boolean right, boolean rank) {
        canvas.save();
        canvas.translate(right ? 2f : -2f, 0);
        paint.setStyle(Paint.Style.STROKE);
        paint.setStrokeWidth(7f);
        paint.setColor(rank ? 0xCF0A276C : 0xCF673B18);
        canvas.drawPath(crack, paint);
        paint.setStrokeWidth(2.7f);
        paint.setColor(rank ? 0xEB39B9FF : 0xEBEFB260);
        canvas.drawPath(crack, paint);
        paint.setStrokeWidth(1.1f);
        paint.setColor(rank ? 0xE2D0FAFF : 0xE2FFF1CA);
        canvas.drawPath(crack, paint);
        canvas.restore();
    }

    private void setButtonArtwork(View button, Bitmap artwork, Path outline, int glowColor) {
        ShapeDrawable mask = new ShapeDrawable(new PathShape(outline, artwork.getWidth(), artwork.getHeight()));
        RippleDrawable ripple = new RippleDrawable(ColorStateList.valueOf(0x50FFFFFF), null, mask);
        MenuEdgeGlow glow = new MenuEdgeGlow(button, outline, artwork.getWidth(), artwork.getHeight(), glowColor);
        edgeGlows.add(glow);
        button.setBackground(new BitmapDrawable(button.getResources(), artwork));
        button.setForeground(new LayerDrawable(new Drawable[]{glow, ripple}));
    }

    private static Bitmap clipArtwork(Bitmap source, Rect region, Path outline) {
        Bitmap artwork = Bitmap.createBitmap(region.width(), region.height(), Bitmap.Config.ARGB_8888);
        BitmapShader shader = new BitmapShader(source, Shader.TileMode.CLAMP, Shader.TileMode.CLAMP);
        Matrix offset = new Matrix();
        offset.setTranslate(-region.left, -region.top);
        shader.setLocalMatrix(offset);
        Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG | Paint.FILTER_BITMAP_FLAG);
        paint.setShader(shader);
        new Canvas(artwork).drawPath(outline, paint);
        return artwork;
    }
}
