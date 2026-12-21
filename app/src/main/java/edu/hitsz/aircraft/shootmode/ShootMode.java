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

    public ShootMode(AbstractAircraft aircraft) {
        this(aircraft, BulletStyle.STRAIGHT);
    }

    protected ShootMode(AbstractAircraft aircraft, BulletStyle bulletStyle) {
        this.aircraft = aircraft;
        this.isHero = aircraft instanceof HeroAircraft;
        this.speedFactor = isHero ? 25 : 5;
        this.bulletStyle = bulletStyle;
    }

    public abstract List<BaseBullet> shoot();

    /** 子弹继承发射方的贴图缩放比例，飞行速度由子弹自身换算。 */
    protected BaseBullet createBullet(float locationX, float locationY, int speedX, int speedY, int power) {
        BaseBullet bullet = isHero
                ? new HeroBullet(locationX, locationY, speedX, speedY, power, bulletStyle)
                : new EnemyBullet(locationX, locationY, speedX, speedY, power, bulletStyle);
        bullet.setPixelScale(aircraft.getPixelScale());
        return bullet;
    }

    /** 结合飞机纵向速度和射击方向计算子弹的初始速度。 */
    protected int calculateBaseSpeed() {
        return aircraft.getSpeedY() + aircraft.getDirection() * speedFactor;
    }
}
