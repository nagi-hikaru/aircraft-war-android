package edu.hitsz.aircraft.instance;

import edu.hitsz.aircraft.shootmode.StraightShoot;

/**
 * 普通敌机默认不发射子弹，也不掉落道具。
 *
 * @author hitsz
 */
public class MobEnemy extends AbstractEnemy {
    @Override
    public int getChargeReward() {
        return 4;
    }

    public MobEnemy(float locationX, float locationY, int speedX, int speedY, int hp,
                    int shootNum, int power, int direction, int score) {
        super(locationX, locationY, speedX, speedY, hp, shootNum, power, direction, score);
        this.shootMode = new StraightShoot(this);
    }

    @Override
    public void bomb() {
        vanish();
    }

    /** 普通敌机被冰冻后停在原地，不设置恢复计时器。 */
    @Override
    public void freeze() {
        setSpeedX(0);
        setSpeedY(0);
    }
}
