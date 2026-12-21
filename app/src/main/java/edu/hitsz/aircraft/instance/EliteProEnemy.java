package edu.hitsz.aircraft.instance;

import edu.hitsz.aircraft.shootmode.SpreadShoot;

import java.util.Timer;

/** 王牌敌机采用散射，冰冻时速度减半，炸弹只造成部分伤害。 */
public class EliteProEnemy extends AbstractEnemy {
    @Override
    public int getChargeReward() {
        return 12;
    }

    public EliteProEnemy(float locationX, float locationY, int speedX, int speedY, int hp,
                         int shootNum, int power, int direction, int score) {
        super(locationX, locationY, speedX, speedY, hp, shootNum, power, direction, score);
        this.shootMode = new SpreadShoot(this);
    }

    @Override
    public void bomb() {
        decreaseHp(30);
    }

    @Override
    public void freeze() {
        if (freezeTimer != null) {
            freezeTimer.cancel();
        }
        int oldSpeedX = getSpeedX();
        int oldSpeedY = getSpeedY();
        setSpeedX(oldSpeedX / 2);
        setSpeedY(oldSpeedY / 2);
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
