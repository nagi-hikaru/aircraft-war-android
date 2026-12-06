package edu.hitsz.prop;

import edu.hitsz.aircraft.instance.HeroAircraft;
import edu.hitsz.aircraft.shootmode.SpreadShoot;
import edu.hitsz.utils.PropReader;

//DONE: 子弹道具
public class BulletProp extends AbstractProp {

    private static final int BULLET_PROP_DURATION = PropReader.getValue("bulletPropDuration");

    public BulletProp(float locationX, float locationY, int speedX, int speedY) {
        super(locationX, locationY, speedX, speedY);
    }

    /**
     * 激活子弹道具效果
     * 当英雄飞机拾取该道具时，播放补给音效，并将射击模式更改为散射模式
     * 散射模式会在持续时间内生效，持续时间由配置文件中的bulletPropDuration指定
     */
    @Override
    public void activate() {
        // 播放补给音效
        // 获取英雄飞机实例并设置散射射击模式
        HeroAircraft hero = HeroAircraft.getInstance();
        hero.setShootMode(new SpreadShoot(hero), BULLET_PROP_DURATION);
    }
}
