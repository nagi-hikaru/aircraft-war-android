package edu.hitsz.prop;

import edu.hitsz.aircraft.instance.HeroAircraft;
import edu.hitsz.aircraft.shootmode.CircleShoot;
import edu.hitsz.utils.PropReader;

//DONE: 子弹道具
public class BulletPlusProp extends AbstractProp {

    private static final int BULLET_PLUS_PROP_DURATION = PropReader.getValue("bulletPlusPropDuration");

    public BulletPlusProp(float locationX, float locationY, int speedX, int speedY) {
        super(locationX, locationY, speedX, speedY);
    }

    /**
     * 激活子弹增强道具效果
     * 当英雄飞机拾取该道具时，播放补给音效，并将射击模式更改为环形射击模式
     * 环形射击模式会在持续时间内生效，持续时间由配置文件中的bulletPlusPropDuration指定
     */
    @Override
    public void activate() {
        // 播放补给音效
        // 获取英雄飞机实例并设置环形射击模式
        HeroAircraft hero = HeroAircraft.getInstance();
        hero.setShootMode(new CircleShoot(hero), BULLET_PLUS_PROP_DURATION);
    }
}
