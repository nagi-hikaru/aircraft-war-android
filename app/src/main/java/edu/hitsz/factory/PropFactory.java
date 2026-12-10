package edu.hitsz.factory;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Random;

import edu.hitsz.aircraft.instance.AbstractEnemy;
import edu.hitsz.aircraft.instance.BossEnemy;
import edu.hitsz.aircraft.instance.EliteEnemy;
import edu.hitsz.aircraft.instance.ElitePlusEnemy;
import edu.hitsz.aircraft.instance.EliteProEnemy;
import edu.hitsz.game.GameConfig;
import edu.hitsz.prop.AbstractProp;
import edu.hitsz.prop.BloodProp;
import edu.hitsz.prop.BombProp;
import edu.hitsz.prop.BulletPlusProp;
import edu.hitsz.prop.BulletProp;
import edu.hitsz.prop.FreezeProp;

/** 根据被击落敌机的类型和掉落池生成道具，并继承敌机的屏幕比例。 */
public final class PropFactory {
    private interface PickupConstructor {
        AbstractProp create(float x, float y, int speedX, int speedY);
    }

    private static final Random RANDOM = new Random();
    private static final int FALL_SPEED = GameConfig.getValue("propSpeedY");
    private static final List<PickupConstructor> FULL_POOL = List.of(
            BloodProp::new, BombProp::new, FreezeProp::new, BulletProp::new, BulletPlusProp::new);
    private static final Map<Class<? extends AbstractEnemy>, List<PickupConstructor>> ELITE_POOLS =
            Map.of(EliteEnemy.class, List.of(BloodProp::new, BulletProp::new, BulletPlusProp::new),
                    ElitePlusEnemy.class, List.of(BloodProp::new, BombProp::new,
                            BulletProp::new, BulletPlusProp::new),
                    EliteProEnemy.class, FULL_POOL);

    private PropFactory() {}

    public static List<AbstractProp> createProp(AbstractEnemy enemy) {
        List<AbstractProp> drops = new ArrayList<>();
        if (enemy == null || !enemy.notValid()) return drops;

        float x = enemy.getLocationX();
        float y = enemy.getLocationY();
        float scale = enemy.getPixelScale();
        if (enemy instanceof BossEnemy) {
            for (int i = -1; i <= 1; i++) {
                drops.add(randomProp(FULL_POOL, x + 30f * scale * i, y, scale));
            }
        } else {
            List<PickupConstructor> pool = ELITE_POOLS.get(enemy.getClass());
            if (pool != null && RANDOM.nextBoolean()) {
                drops.add(randomProp(pool, x, y, scale));
            }
        }
        return drops;
    }

    private static AbstractProp randomProp(List<PickupConstructor> pool, float x, float y, float scale) {
        AbstractProp prop = pool.get(RANDOM.nextInt(pool.size())).create(x, y, 0, FALL_SPEED);
        prop.setPixelScale(scale);
        return prop;
    }
}
