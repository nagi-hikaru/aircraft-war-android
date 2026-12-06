package edu.hitsz.bullet;

/**
 * 英雄机子弹
 * @Author hitsz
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
