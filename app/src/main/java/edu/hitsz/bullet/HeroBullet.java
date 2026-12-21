package edu.hitsz.bullet;

/**
 * 英雄机发射的子弹，命中敌机时按弹丸威力扣除生命值。
 *
 * @author hitsz
 */
public class HeroBullet extends BaseBullet {

    public HeroBullet(float locationX, float locationY, int speedX, int speedY, int power) {
        super(locationX, locationY, speedX, speedY, power);
    }

    public HeroBullet(float locationX, float locationY, int speedX, int speedY,
                      int power, BulletStyle style) {
        super(locationX, locationY, speedX, speedY, power, style);
    }

}
