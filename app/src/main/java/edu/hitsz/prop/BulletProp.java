package edu.hitsz.prop;

import edu.hitsz.aircraft.instance.HeroAircraft;
import edu.hitsz.aircraft.shootmode.SpreadShoot;
import edu.hitsz.game.GameConfig;

/** 按配置时长将英雄机的弹道临时切换为散射。 */
public class BulletProp extends AbstractProp {

    private static final int BULLET_PROP_DURATION = GameConfig.getValue("bulletPropDuration");

    public BulletProp(float locationX, float locationY, int speedX, int speedY) {
        super(locationX, locationY, speedX, speedY);
    }

    @Override
    public void activate() {
        HeroAircraft hero = HeroAircraft.getInstance();
        hero.setShootMode(new SpreadShoot(hero), BULLET_PROP_DURATION);
    }
}
