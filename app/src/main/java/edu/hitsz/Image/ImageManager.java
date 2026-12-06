package edu.hitsz.Image;

import android.content.res.Resources;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;

import java.util.HashMap;
import java.util.Map;

import edu.hitsz.R;
import edu.hitsz.aircraft.instance.*;
import edu.hitsz.bullet.BaseBullet;
import edu.hitsz.bullet.HeroBullet;
import edu.hitsz.prop.*;

public final class ImageManager {
    // Minimum logical playfield size, independent of device pixels.
    public static final int WINDOW_WIDTH = 512;
    public static final int WINDOW_HEIGHT = 768;

    private static final float ENEMY_SPRITE_SCALE = 1.25f;
    private static final float PROP_SPRITE_SCALE = 1.25f;
    private static final Map<Class<?>, Bitmap> IMAGES = new HashMap<>();

    public static Bitmap HERO_IMAGE;
    public static Bitmap MOB_ENEMY_IMAGE;
    public static Bitmap Elite_ENEMY_IMAGE;
    public static Bitmap ElitePlus_ENEMY_IMAGE;
    public static Bitmap ElitePro_ENEMY_IMAGE;
    public static Bitmap BOSS_ENEMY_IMAGE;
    public static Bitmap HERO_BULLET_IMAGE;
    public static Bitmap ENEMY_BULLET_IMAGE;
    private static Bitmap heroSpreadBulletImage;
    private static Bitmap enemySpreadBulletImage;
    private static Bitmap heroCircleBulletImage;
    private static Bitmap enemyCircleBulletImage;
    public static Bitmap PROP_BLOOD_IMAGE;
    public static Bitmap PROP_BOMB_IMAGE;
    public static Bitmap PROP_FREEZE_IMAGE;
    public static Bitmap PROP_BULLET_IMAGE;
    public static Bitmap PROP_BULLET_PLUS_IMAGE;
    public static Bitmap FREEZE_OVERLAY_IMAGE;

    private ImageManager() {}

    public static synchronized void init(Resources res) {
        if (!IMAGES.isEmpty()) return;
        HERO_IMAGE = decode(res, R.drawable.hero_aircraft);
        MOB_ENEMY_IMAGE = decodeSprite(res, R.drawable.mob_aircraft, ENEMY_SPRITE_SCALE);
        Elite_ENEMY_IMAGE = decodeSprite(res, R.drawable.elite_aircraft, ENEMY_SPRITE_SCALE);
        ElitePlus_ENEMY_IMAGE = decodeSprite(res, R.drawable.elite_plus_aircraft, ENEMY_SPRITE_SCALE);
        ElitePro_ENEMY_IMAGE = decodeSprite(res, R.drawable.elite_pro_aircraft, ENEMY_SPRITE_SCALE);
        BOSS_ENEMY_IMAGE = decodeSprite(res, R.drawable.boss_aircraft, ENEMY_SPRITE_SCALE);
        HERO_BULLET_IMAGE = decode(res, R.drawable.hero_energy_bolt);
        ENEMY_BULLET_IMAGE = decode(res, R.drawable.enemy_energy_pellet);
        heroSpreadBulletImage = decode(res, R.drawable.hero_spread_bolt);
        enemySpreadBulletImage = decode(res, R.drawable.enemy_spread_bolt);
        heroCircleBulletImage = decode(res, R.drawable.hero_circle_pulse);
        enemyCircleBulletImage = decode(res, R.drawable.enemy_circle_pulse);
        PROP_BLOOD_IMAGE = decodeSprite(res, R.drawable.pickup_health, PROP_SPRITE_SCALE);
        PROP_BOMB_IMAGE = decodeSprite(res, R.drawable.pickup_bomb, PROP_SPRITE_SCALE);
        PROP_FREEZE_IMAGE = decodeSprite(res, R.drawable.pickup_freeze, PROP_SPRITE_SCALE);
        PROP_BULLET_IMAGE = decodeSprite(res, R.drawable.pickup_firepower, PROP_SPRITE_SCALE);
        PROP_BULLET_PLUS_IMAGE = decodeSprite(res, R.drawable.pickup_firepower_plus, PROP_SPRITE_SCALE);
        FREEZE_OVERLAY_IMAGE = decode(res, R.drawable.freeze_frost_edges);

        IMAGES.put(HeroAircraft.class, HERO_IMAGE);
        IMAGES.put(MobEnemy.class, MOB_ENEMY_IMAGE);
        IMAGES.put(EliteEnemy.class, Elite_ENEMY_IMAGE);
        IMAGES.put(ElitePlusEnemy.class, ElitePlus_ENEMY_IMAGE);
        IMAGES.put(EliteProEnemy.class, ElitePro_ENEMY_IMAGE);
        IMAGES.put(BossEnemy.class, BOSS_ENEMY_IMAGE);
        IMAGES.put(BloodProp.class, PROP_BLOOD_IMAGE);
        IMAGES.put(BombProp.class, PROP_BOMB_IMAGE);
        IMAGES.put(FreezeProp.class, PROP_FREEZE_IMAGE);
        IMAGES.put(BulletProp.class, PROP_BULLET_IMAGE);
        IMAGES.put(BulletPlusProp.class, PROP_BULLET_PLUS_IMAGE);
    }

    public static Bitmap get(Object object) {
        if (object instanceof BaseBullet) {
            return getBulletImage((BaseBullet) object);
        }
        return IMAGES.get(object.getClass());
    }

    private static Bitmap getBulletImage(BaseBullet bullet) {
        boolean hero = bullet instanceof HeroBullet;
        switch (bullet.getStyle()) {
            case SPREAD:
                return hero ? heroSpreadBulletImage : enemySpreadBulletImage;
            case CIRCLE:
                return hero ? heroCircleBulletImage : enemyCircleBulletImage;
            default:
                return hero ? HERO_BULLET_IMAGE : ENEMY_BULLET_IMAGE;
        }
    }

    public static Bitmap loadBackground(Resources res, String mode) {
        switch (mode) {
            case "medium":
                return decode(res, R.drawable.game_background_orbital_night);
            case "hell":
                return decode(res, R.drawable.game_background_solar_storm);
            default:
                return decode(res, R.drawable.game_background_cloudfront);
        }
    }

    private static Bitmap decodeSprite(Resources res, int id, float scale) {
        Bitmap image = decode(res, id);
        return Bitmap.createScaledBitmap(image, Math.round(image.getWidth() * scale),
                Math.round(image.getHeight() * scale), true);
    }

    private static Bitmap decode(Resources res, int id) {
        Bitmap image = BitmapFactory.decodeResource(res, id);
        if (image == null) {
            throw new IllegalStateException(res.getResourceName(id));
        }
        return image;
    }
}
