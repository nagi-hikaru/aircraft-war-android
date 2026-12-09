package edu.hitsz.aircraft.instance;

import edu.hitsz.aircraft.shootmode.ShootMode;
import edu.hitsz.aircraft.shootmode.StraightShoot;
import edu.hitsz.game.GameConfig;

import java.util.Timer;
import java.util.TimerTask;

/**
 * 英雄飞机，游戏玩家操控
 * @author hitsz
 */
public class HeroAircraft extends AbstractAircraft {

    private static final int HERO_HP = GameConfig.getValue("heroHp");
    private static final int HERO_SHOOT_NUM = GameConfig.getValue("heroShootNum");
    private static final int HERO_POWER = GameConfig.getValue("heroPower");
    private static final int HERO_DIRECTION = GameConfig.getValue("heroDirection");

    private ShootMode originalShootMode;
    private Timer shootModeTimer;

    /**
     * 英雄飞机单例实例
     * 使用 volatile 关键字确保多线程环境下的可见性，配合双重检查锁定实现线程安全的单例模式
     */
    private volatile static HeroAircraft heroAircraft;

    private HeroAircraft(float locationX, float locationY, int speedX, int speedY) {
        super(locationX, locationY, speedX, speedY, HERO_HP, HERO_SHOOT_NUM, HERO_POWER, HERO_DIRECTION);
        this.shootMode = new StraightShoot(this);
        this.originalShootMode = this.shootMode;
    }

    /**
     * 获取英雄飞机单例实例的唯一入口方法
     * 使用双重检查锁定机制确保线程安全
     *
     * @return 英雄飞机单例实例
     */
    public static HeroAircraft getInstance() {
        if (heroAircraft == null) {
            synchronized (HeroAircraft.class) {
                if (heroAircraft == null) {
                    heroAircraft = new HeroAircraft(
                            0,
                            0,
                            0, 0);
                }
            }
        }
        return heroAircraft;
    }

    /**
     * 增加英雄飞机的生命值，增加后的生命值不会超过最大生命值上限
     *
     * @param increase 要增加的生命值数量
     */
    public void increaseHp(int increase){
        hp += increase;
        if(hp > maxHp){
            hp=maxHp;
        }
    }

    /**
     * 设置英雄飞机的射击模式，并在指定时长后恢复为原始射击模式
     *
     * @param mode      要设置的射击模式
     * @param durationMs 射击模式持续的毫秒数
     */
    public void setShootMode(ShootMode mode, int durationMs) {
        this.shootMode = mode;

        // 如果存在之前的射击模式计时器，先取消它
        if (shootModeTimer != null) {
            shootModeTimer.cancel();
        }

        // 创建新的计时器，在指定时间后恢复原始射击模式
        shootModeTimer = new Timer("shoot-mode-timer", true);
        shootModeTimer.schedule(new TimerTask() {
            @Override
            public void run() {
                shootMode = originalShootMode;
            }
        }, durationMs);
    }

    /**
     * 重置英雄飞机状态到新游戏初始状态
     */
    public void reset() {
        this.hp = HERO_HP;
        this.isValid = true;
        this.shootMode = new StraightShoot(this);
        this.originalShootMode = this.shootMode;
        setLocation(0, 0);
        setPixelScale(1f);
        
        if (shootModeTimer != null) {
            shootModeTimer.cancel();
            shootModeTimer = null;
        }
    }

    @Override
    public void forward(float fieldWidth, float fieldHeight) {
        // 英雄机的位置由触屏控制。
    }
}
