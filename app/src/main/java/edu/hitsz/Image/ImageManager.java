package edu.hitsz.Image;

import android.content.res.Resources;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;

import java.util.HashMap;
import java.util.Map;

import edu.hitsz.R;
import edu.hitsz.aircraft.instance.BossEnemy;
import edu.hitsz.aircraft.instance.EliteEnemy;
import edu.hitsz.aircraft.instance.ElitePlusEnemy;
import edu.hitsz.aircraft.instance.EliteProEnemy;
import edu.hitsz.aircraft.instance.HeroAircraft;
import edu.hitsz.aircraft.instance.MobEnemy;
import edu.hitsz.basic.AbstractFlyingObject;
import edu.hitsz.bullet.BaseBullet;
import edu.hitsz.bullet.HeroBullet;
import edu.hitsz.game.Difficulty;
import edu.hitsz.prop.BloodProp;
import edu.hitsz.prop.BombProp;
import edu.hitsz.prop.BulletPlusProp;
import edu.hitsz.prop.BulletProp;
import edu.hitsz.prop.FreezeProp;

/** 集中解码与缓存游戏素材，按飞行物类型和弹道样式选择贴图。 */
public final class ImageManager {
    private static final float ENEMY_SPRITE_SCALE = 1.30f;
    private static final float PROP_SPRITE_SCALE = 1.25f;
    private static volatile Map<Class<?>, Bitmap> sprites;

    private static Bitmap heroBulletImage;
    private static Bitmap enemyBulletImage;
    private static Bitmap heroSpreadBulletImage;
    private static Bitmap enemySpreadBulletImage;
    private static Bitmap heroCircleBulletImage;
    private static Bitmap enemyCircleBulletImage;
    private static Bitmap freezeOverlayImage;

    private ImageManager() {}

    public static synchronized void init(Resources res) {
        if (sprites != null) return;
        heroBulletImage = decode(res, R.drawable.hero_energy_bolt);
        enemyBulletImage = decode(res, R.drawable.enemy_energy_pellet);
        heroSpreadBulletImage = decode(res, R.drawable.hero_spread_bolt);
        enemySpreadBulletImage = decode(res, R.drawable.enemy_spread_bolt);
        heroCircleBulletImage = decode(res, R.drawable.hero_circle_pulse);
        enemyCircleBulletImage = decode(res, R.drawable.enemy_circle_pulse);
        freezeOverlayImage = decode(res, R.drawable.freeze_frost_edges);

        Map<Class<?>, Bitmap> loadedSprites = new HashMap<>();
        loadedSprites.put(HeroAircraft.class, decode(res, R.drawable.hero_aircraft));
        loadedSprites.put(MobEnemy.class, decodeSprite(res, R.drawable.mob_aircraft, ENEMY_SPRITE_SCALE));
        loadedSprites.put(EliteEnemy.class, decodeSprite(res, R.drawable.elite_aircraft, ENEMY_SPRITE_SCALE));
        loadedSprites.put(ElitePlusEnemy.class, decodeSprite(res, R.drawable.elite_plus_aircraft, ENEMY_SPRITE_SCALE));
        loadedSprites.put(EliteProEnemy.class, decodeSprite(res, R.drawable.elite_pro_aircraft, ENEMY_SPRITE_SCALE));
        loadedSprites.put(BossEnemy.class, decodeSprite(res, R.drawable.boss_aircraft, ENEMY_SPRITE_SCALE));
        loadedSprites.put(BloodProp.class, decodeSprite(res, R.drawable.pickup_health, PROP_SPRITE_SCALE));
        loadedSprites.put(BombProp.class, decodeSprite(res, R.drawable.pickup_bomb, PROP_SPRITE_SCALE));
        loadedSprites.put(FreezeProp.class, decodeSprite(res, R.drawable.pickup_freeze, PROP_SPRITE_SCALE));
        loadedSprites.put(BulletProp.class, decodeSprite(res, R.drawable.pickup_firepower, PROP_SPRITE_SCALE));
        loadedSprites.put(BulletPlusProp.class, decodeSprite(res, R.drawable.pickup_firepower_plus, PROP_SPRITE_SCALE));
        sprites = loadedSprites;
    }

    public static Bitmap get(AbstractFlyingObject object) {
        if (object instanceof BaseBullet) {
            return getBulletImage((BaseBullet) object);
        }
        return sprites.get(object.getClass());
    }

    public static int getSpriteWidth(Class<?> type) {
        return sprites.get(type).getWidth();
    }

    public static Bitmap getFreezeOverlayImage() {
        return freezeOverlayImage;
    }

    private static Bitmap getBulletImage(BaseBullet bullet) {
        boolean hero = bullet instanceof HeroBullet;
        switch (bullet.getStyle()) {
            case SPREAD:
                return hero ? heroSpreadBulletImage : enemySpreadBulletImage;
            case CIRCLE:
                return hero ? heroCircleBulletImage : enemyCircleBulletImage;
            default:
                return hero ? heroBulletImage : enemyBulletImage;
        }
    }

    public static Bitmap loadBackground(Resources res, Difficulty difficulty) {
        switch (difficulty) {
            case MEDIUM:
                return decode(res, R.drawable.game_background_orbital_night);
            case HELL:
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
