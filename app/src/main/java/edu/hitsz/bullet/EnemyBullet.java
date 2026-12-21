package edu.hitsz.bullet;

import java.util.Timer;

/**
 * 敌机子弹受炸弹和冰冻道具影响。
 *
 * @author HitSZ
 */
public class EnemyBullet extends BaseBullet {

    public EnemyBullet(float locationX, float locationY, int speedX, int speedY, int power) {
        super(locationX, locationY, speedX, speedY, power);
    }

    public EnemyBullet(float locationX, float locationY, int speedX, int speedY,
                       int power, BulletStyle style) {
        super(locationX, locationY, speedX, speedY, power, style);
    }

    @Override
    public void bomb() {
        vanish();
    }

    @Override
    public void freeze() {
        if (freezeTimer != null) {
            freezeTimer.cancel();
        }
        int oldSpeedX = getSpeedX();
        int oldSpeedY = getSpeedY();
        setSpeedX(0);
        setSpeedY(0);
        freezeTimer = new Timer("freeze-timer", true);
        freezeTimer.schedule(new java.util.TimerTask() {
            @Override
            public void run() {
                setSpeedX(oldSpeedX);
                setSpeedY(oldSpeedY);
            }
        }, 5000);
    }
}
