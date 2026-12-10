package edu.hitsz.prop;

import edu.hitsz.aircraft.instance.HeroAircraft;
import edu.hitsz.aircraft.shootmode.CircleShoot;
import edu.hitsz.game.GameConfig;

/** 按配置时长将英雄机的弹道临时切换为环射。 */
public class BulletPlusProp extends AbstractProp {

    private static final int BULLET_PLUS_PROP_DURATION = GameConfig.getValue("bulletPlusPropDuration");

    public BulletPlusProp(float locationX, float locationY, int speedX, int speedY) {
        super(locationX, locationY, speedX, speedY);
    }

    @Override
    public void activate() {
        HeroAircraft hero = HeroAircraft.getInstance();
        hero.setShootMode(new CircleShoot(hero), BULLET_PLUS_PROP_DURATION);
    }
}
