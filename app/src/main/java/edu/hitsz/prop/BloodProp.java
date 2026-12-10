package edu.hitsz.prop;

import edu.hitsz.aircraft.instance.HeroAircraft;
import edu.hitsz.game.GameConfig;

/** 给英雄机恢复配置指定的生命值。 */
public class BloodProp extends AbstractProp {

    private static final int INCREASE_HP = GameConfig.getValue("increaseHp");

    public BloodProp(float locationX, float locationY, int speedX, int speedY) {
        super(locationX, locationY, speedX, speedY);
    }

    /**
     * 激活道具效果，增加英雄飞机的生命值
     */
    @Override
    public void activate() {
        HeroAircraft.getInstance().increaseHp(INCREASE_HP);
    }
}
