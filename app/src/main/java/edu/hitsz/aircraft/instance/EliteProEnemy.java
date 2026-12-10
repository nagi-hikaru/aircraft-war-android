package edu.hitsz.aircraft.instance;

import edu.hitsz.aircraft.shootmode.SpreadShoot;

import java.util.Timer;

/** 使用散射策略，受到冰冻时在一段时间内降低速度。 */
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

    /**
     * 炸弹爆炸效果处理
     * 当王牌敌机触发爆炸时，调用此方法减少30点生命值
     */
    @Override
    public void bomb() {
        decreaseHp(30);
    }

    /**
     * 冻结效果处理
     * 当王牌敌机被冻结时，保存当前速度并将速度减半使其减速移动
     * 创建定时器在5秒后恢复原有速度，实现冻结效果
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
        // 将速度减半，实现减速效果
        setSpeedX(oldSpeedX / 2);
        setSpeedY(oldSpeedY / 2);
        // 创建新的冻结计时器，5秒后恢复原有速度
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
