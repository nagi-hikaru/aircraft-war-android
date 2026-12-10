package edu.hitsz.aircraft.instance;

import edu.hitsz.aircraft.shootmode.StraightShoot;

import java.util.Timer;

/** 使用直线射击策略的精英敌机。 */
public class EliteEnemy extends AbstractEnemy {
    @Override
    public int getChargeReward() {
        return 6;
    }


    public EliteEnemy(float locationX, float locationY, int speedX, int speedY, int hp,
                      int shootNum, int power, int direction, int score) {
        super(locationX, locationY, speedX, speedY, hp, shootNum, power, direction, score);
        this.shootMode = new StraightShoot(this);
    }

    /**
     * 炸弹爆炸效果处理
     * 当精英敌机触发爆炸时，调用此方法使敌机从游戏中消失
     */
    @Override
    public void bomb() {
        vanish();
    }

    /**
     * 冻结效果处理
     * 当精英敌机被冻结时，保存当前速度并将速度设为0使其停止移动
     * 创建定时器在4秒后恢复原有速度，实现冻结效果
     */
    @Override
    public void freeze() {
        // 取消之前可能存在的冻结计时器
        if (freezeTimer != null) {
            freezeTimer.cancel();
        }
        // 保存当前速度
        int oldSpeedX = getSpeedX();
        int oldSpeedY = getSpeedY();
        // 将速度设为0，实现冻结效果
        setSpeedX(0);
        setSpeedY(0);
        // 创建新的冻结计时器，4秒后恢复原有速度
        freezeTimer = new Timer("freeze-timer", true);
        freezeTimer.schedule(new java.util.TimerTask() {
            @Override
            public void run() {
                setSpeedX(oldSpeedX);
                setSpeedY(oldSpeedY);
            }
        }, 4000);
    }
}
