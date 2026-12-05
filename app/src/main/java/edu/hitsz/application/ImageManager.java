package edu.hitsz.application;

import android.content.res.Resources;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;

import java.util.HashMap;
import java.util.Map;

import edu.hitsz.R;
import edu.hitsz.aircraft.instance.*;
import edu.hitsz.bullet.EnemyBullet;
import edu.hitsz.bullet.HeroBullet;
import edu.hitsz.prop.*;

public final class ImageManager {
    private static final Map<Class<?>, Bitmap> IMAGES = new HashMap<>();

    public static Bitmap HERO_IMAGE;
    public static Bitmap MOB_ENEMY_IMAGE;
    public static Bitmap Elite_ENEMY_IMAGE;
    public static Bitmap ElitePlus_ENEMY_IMAGE;
    public static Bitmap ElitePro_ENEMY_IMAGE;
    public static Bitmap BOSS_ENEMY_IMAGE;
    public static Bitmap HERO_BULLET_IMAGE;
    public static Bitmap ENEMY_BULLET_IMAGE;
    public static Bitmap PROP_BLOOD_IMAGE;
    public static Bitmap PROP_BOMB_IMAGE;
    public static Bitmap PROP_FREEZE_IMAGE;
    public static Bitmap PROP_BULLET_IMAGE;
    public static Bitmap PROP_BULLET_PLUS_IMAGE;

    private ImageManager() {}

    public static synchronized void init(Resources res) {
        if (!IMAGES.isEmpty()) return;
        HERO_IMAGE = decode(res, R.drawable.hero_aircraft);
        MOB_ENEMY_IMAGE = decode(res, R.drawable.mob_aircraft);
        Elite_ENEMY_IMAGE = decode(res, R.drawable.elite_aircraft);
        ElitePlus_ENEMY_IMAGE = decode(res, R.drawable.elite_plus_aircraft);
        ElitePro_ENEMY_IMAGE = decode(res, R.drawable.elite_pro_aircraft);
        BOSS_ENEMY_IMAGE = decode(res, R.drawable.boss_aircraft);
        HERO_BULLET_IMAGE = decode(res, R.drawable.hero_energy_bolt);
        ENEMY_BULLET_IMAGE = decode(res, R.drawable.enemy_energy_pellet);
        PROP_BLOOD_IMAGE = decode(res, R.drawable.pickup_health);
        PROP_BOMB_IMAGE = decode(res, R.drawable.pickup_bomb);
        PROP_FREEZE_IMAGE = decode(res, R.drawable.pickup_freeze);
        PROP_BULLET_IMAGE = decode(res, R.drawable.pickup_firepower);
        PROP_BULLET_PLUS_IMAGE = decode(res, R.drawable.pickup_firepower_plus);

        IMAGES.put(HeroAircraft.class, HERO_IMAGE);
        IMAGES.put(MobEnemy.class, MOB_ENEMY_IMAGE);
        IMAGES.put(EliteEnemy.class, Elite_ENEMY_IMAGE);
        IMAGES.put(ElitePlusEnemy.class, ElitePlus_ENEMY_IMAGE);
        IMAGES.put(EliteProEnemy.class, ElitePro_ENEMY_IMAGE);
        IMAGES.put(BossEnemy.class, BOSS_ENEMY_IMAGE);
        IMAGES.put(HeroBullet.class, HERO_BULLET_IMAGE);
        IMAGES.put(EnemyBullet.class, ENEMY_BULLET_IMAGE);
        IMAGES.put(BloodProp.class, PROP_BLOOD_IMAGE);
        IMAGES.put(BombProp.class, PROP_BOMB_IMAGE);
        IMAGES.put(FreezeProp.class, PROP_FREEZE_IMAGE);
        IMAGES.put(BulletProp.class, PROP_BULLET_IMAGE);
        IMAGES.put(BulletPlusProp.class, PROP_BULLET_PLUS_IMAGE);
    }

    public static Bitmap get(Object object) {
        return IMAGES.get(object.getClass());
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

    private static Bitmap decode(Resources res, int id) {
        Bitmap image = BitmapFactory.decodeResource(res, id);
        if (image == null) {
            throw new IllegalStateException(res.getResourceName(id));
        }
        return image;
    }
}
