package edu.hitsz.aircraft.instance;

import edu.hitsz.application.ImageManager;
import edu.hitsz.application.Main;
import edu.hitsz.aircraft.shootmode.ShootMode;
import edu.hitsz.aircraft.shootmode.StraightShoot;
import edu.hitsz.utils.PropReader;

import java.util.Timer;

/**
 * 英雄飞机，游戏玩家操控
 * @author hitsz
 */
public class HeroAircraft extends AbstractAircraft {

    private static final int HERO_HP = PropReader.getValue("heroHp");
    private static final int HERO_SHOOT_NUM = PropReader.getValue("heroShootNum");
    private static final int HERO_POWER= PropReader.getValue("heroPower");
    private static final int HERO_DIRECTION = PropReader.getValue("heroDirection");

    private ShootMode originalShootMode;
    private java.util.Timer shootModeTimer;

    //无敌状态
    private boolean invincible;
    private Timer invincibleTimer;

    /**
     * 英雄飞机单例实例
     * 使用 volatile 关键字确保多线程环境下的可见性，配合双重检查锁定实现线程安全的单例模式
     */
    private volatile static HeroAircraft heroAircraft;

    private HeroAircraft(int locationX, int locationY, int speedX, int speedY) {
        super(locationX, locationY, speedX, speedY, HERO_HP, HERO_SHOOT_NUM, HERO_POWER, HERO_DIRECTION);
        this.shootMode = new StraightShoot(this);
        this.originalShootMode = this.shootMode;
        this.invincible = false;
        this.invincibleTimer = null;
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
                            Main.WINDOW_WIDTH / 2,
                            Main.WINDOW_HEIGHT - ImageManager.HERO_IMAGE.getHeight() ,
                            0, 0);
                }
            }
        }
        return heroAircraft;
    }

    /**
     * 减少英雄飞机生命值
     * 如果英雄处于无敌状态，则不受伤害；否则减少生命值，当生命值降至0或以下时，将生命值设为0并使飞机消失
     *
     * @param decrease 要减少的生命值数量
     */
    @Override
    public void decreaseHp(int decrease){
        // 无敌状态下不受伤害
        if (invincible) {
            return;
        }
        hp -= decrease;
        // 如果生命值降至0或以下，使飞机消失
        if(hp <= 0){
            hp=0;
            vanish();
        }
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

    // 获取英雄飞机的射击模式，供测试使用
    public ShootMode getShootMode() {
        return shootMode;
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
        shootModeTimer = new java.util.Timer("shoot-mode-timer", true);
        shootModeTimer.schedule(new java.util.TimerTask() {
            @Override
            public void run() {
                shootMode = originalShootMode;
//                System.out.println("Shoot mode restored to original");
            }
        }, durationMs);
    }

    /**
     * 设置英雄飞机进入无敌状态，持续指定时长后自动解除
     *
     * @param durationMs 无敌状态持续的毫秒数
     */
    public void setInvincible(int durationMs) {
        // 如果存在之前的无敌计时器，先取消它
        if (invincibleTimer != null) {
            invincibleTimer.cancel();
        }
        
        // 设置无敌状态为真
        invincible = true;
        
        // 创建新的计时器，在指定时间后解除无敌状态
        invincibleTimer = new Timer("invincible-timer", true);
        invincibleTimer.schedule(new java.util.TimerTask() {
            @Override
            public void run() {
                invincible = false;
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
        this.invincible = false;
        this.invincibleTimer = null;
        this.locationX = Main.WINDOW_WIDTH / 2;
        this.locationY = Main.WINDOW_HEIGHT - ImageManager.HERO_IMAGE.getHeight();
        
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
