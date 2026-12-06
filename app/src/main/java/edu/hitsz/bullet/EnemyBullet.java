package edu.hitsz.bullet;

import java.util.Timer;

/**
 * 敌机子弹
 * @Author HitSZ
 */
public class EnemyBullet extends BaseBullet {

    public EnemyBullet(float locationX, float locationY, int speedX, int speedY, int power) {
        super(locationX, locationY, speedX, speedY, power);
    }

    public EnemyBullet(float locationX, float locationY, int speedX, int speedY,
                       int power, BulletStyle style) {
        super(locationX, locationY, speedX, speedY, power, style);
    }

    /**
     * 炸弹爆炸效果处理
     * 触发爆炸时，使子弹从游戏中消失
     */
    @Override
    public void bomb() {
        vanish();
    }

    /**
     * 冻结效果处理
     * 使敌机子弹暂停飞行5秒钟，期间速度降为0，冻结结束后恢复原有速度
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
