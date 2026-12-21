package edu.hitsz.aircraft.instance;

import edu.hitsz.aircraft.shootmode.StraightShoot;

import java.util.Timer;

/** 使用直线射击策略、可被冰冻暂时定身的精锐敌机。 */
public class ElitePlusEnemy extends AbstractEnemy {
    @Override
    public int getChargeReward() {
        return 9;
    }

    public ElitePlusEnemy(float locationX, float locationY, int speedX, int speedY, int hp,
                          int shootNum, int power, int direction, int score) {
        super(locationX, locationY, speedX, speedY, hp, shootNum, power, direction, score);
        this.shootMode = new StraightShoot(this);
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
        }, 3000);
    }
}
