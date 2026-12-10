package edu.hitsz.aircraft.shootmode;

import edu.hitsz.aircraft.instance.AbstractAircraft;
import edu.hitsz.aircraft.instance.HeroAircraft;
import edu.hitsz.bullet.BaseBullet;
import edu.hitsz.bullet.BulletStyle;
import edu.hitsz.bullet.EnemyBullet;
import edu.hitsz.bullet.HeroBullet;

import java.util.List;

/** 封装射击策略，由各子类决定子弹出射位置和速度。 */
public abstract class ShootMode {

    protected AbstractAircraft aircraft;
    protected final boolean isHero;
    protected final int speedFactor;
    private final BulletStyle bulletStyle;

    /**
     * 构造函数，初始化射击模式
     *
     * @param aircraft 执行射击的飞机对象
     */
    public ShootMode(AbstractAircraft aircraft) {
        this(aircraft, BulletStyle.STRAIGHT);
    }

    protected ShootMode(AbstractAircraft aircraft, BulletStyle bulletStyle) {
        this.aircraft = aircraft;
        this.isHero = aircraft instanceof HeroAircraft;
        this.speedFactor = isHero ? 25 : 5;
        this.bulletStyle = bulletStyle;
    }

    /**
     * 执行射击逻辑，返回生成的子弹列表
     *
     * @return 包含本次射击产生的所有子弹的列表
     */
    public abstract List<BaseBullet> shoot();

    /**
     * 创建单个子弹对象，根据飞机类型自动选择英雄机子弹或敌机子弹
     *
     * @param locationX 子弹初始X坐标
     * @param locationY 子弹初始Y坐标
     * @param speedX    子弹X轴速度
     * @param speedY    子弹Y轴速度
     * @param power     子弹威力
     * @return 创建的子弹对象
     */
    protected BaseBullet createBullet(float locationX, float locationY, int speedX, int speedY, int power) {
        BaseBullet bullet = isHero
                ? new HeroBullet(locationX, locationY, speedX, speedY, power, bulletStyle)
                : new EnemyBullet(locationX, locationY, speedX, speedY, power, bulletStyle);
        bullet.setPixelScale(aircraft.getPixelScale());
        return bullet;
    }

    /**
     * 计算子弹的基础速度，考虑飞机速度和方向因子
     *
     * @return 计算后的基础速度
     */
    protected int calculateBaseSpeed() {
        return aircraft.getSpeedY() + aircraft.getDirection() * speedFactor;
    }
}
