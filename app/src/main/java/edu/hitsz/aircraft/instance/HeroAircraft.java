package edu.hitsz.aircraft.instance;

import edu.hitsz.aircraft.shootmode.ShootMode;
import edu.hitsz.aircraft.shootmode.StraightShoot;
import edu.hitsz.game.GameConfig;

import java.util.Timer;
import java.util.TimerTask;

/**
 * 玩家控制的英雄机，跨局复用同一实例。
 *
 * @author hitsz
 */
public class HeroAircraft extends AbstractAircraft {

    private static final int HERO_HP = GameConfig.getValue("heroHp");
    private static final int HERO_SHOOT_NUM = GameConfig.getValue("heroShootNum");
    private static final int HERO_POWER = GameConfig.getValue("heroPower");
    private static final int HERO_DIRECTION = GameConfig.getValue("heroDirection");

    private ShootMode originalShootMode;
    private Timer shootModeTimer;

    // 双重检查依赖 volatile，确保其他线程拿到的实例已完成初始化。
    private volatile static HeroAircraft heroAircraft;

    private HeroAircraft(float locationX, float locationY, int speedX, int speedY) {
        super(locationX, locationY, speedX, speedY, HERO_HP, HERO_SHOOT_NUM, HERO_POWER, HERO_DIRECTION);
        this.shootMode = new StraightShoot(this);
        this.originalShootMode = this.shootMode;
    }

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

    public void increaseHp(int increase){
        hp += increase;
        if(hp > maxHp){
            hp=maxHp;
        }
    }

    /** 新道具替换当前弹道并重新计时，到期后恢复直射。 */
    public void setShootMode(ShootMode mode, int durationMs) {
        this.shootMode = mode;

        if (shootModeTimer != null) {
            shootModeTimer.cancel();
        }

        shootModeTimer = new Timer("shoot-mode-timer", true);
        shootModeTimer.schedule(new TimerTask() {
            @Override
            public void run() {
                shootMode = originalShootMode;
            }
        }, durationMs);
    }

    /** 开局前恢复生命值、有效状态和直射模式，并取消上一局的弹道计时器。 */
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
