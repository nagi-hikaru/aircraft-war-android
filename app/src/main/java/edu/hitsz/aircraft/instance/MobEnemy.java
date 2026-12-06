package edu.hitsz.aircraft.instance;

import edu.hitsz.aircraft.shootmode.StraightShoot;

/**
 * 普通敌机
 * 不可射击、不掉落道具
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

    /**
     * 炸弹爆炸效果处理
     * 当普通敌机触发爆炸时，调用此方法使敌机从游戏中消失
     */
    @Override
    public void bomb() {
        vanish();
    }

    /**
     * 冻结效果处理
     * 当普通敌机被冻结时，将其速度设置为0，使其停止移动
     */
    @Override
    public void freeze() {
        setSpeedX(0);
        setSpeedY(0);
    }
}
