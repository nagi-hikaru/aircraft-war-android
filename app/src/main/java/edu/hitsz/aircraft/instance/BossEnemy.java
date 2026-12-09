package edu.hitsz.aircraft.instance;

import edu.hitsz.aircraft.shootmode.CircleShoot;

public class BossEnemy extends AbstractEnemy {
    @Override
    public int getChargeReward() {
        return 22;
    }


    public BossEnemy(float locationX, float locationY, int speedX, int speedY, int hp,
                     int shootNum, int power, int direction, int score) {
        super(locationX, locationY, speedX, speedY, hp, shootNum, power, direction, score);
        this.shootMode = new CircleShoot(this);
    }
}
