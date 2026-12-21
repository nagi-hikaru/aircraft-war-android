package edu.hitsz.aircraft.instance;

import edu.hitsz.bullet.BaseBullet;
import edu.hitsz.basic.AbstractFlyingObject;
import edu.hitsz.aircraft.shootmode.ShootMode;

import java.util.List;

/**
 * 管理飞机的生命值，并将射击行为委托给当前射击策略。
 *
 * @author hitsz
 */
public abstract class AbstractAircraft extends AbstractFlyingObject {

    protected ShootMode shootMode;
    protected int shootNum;
    protected int power;
    protected int direction;

    protected int maxHp;
    protected int hp;

    public AbstractAircraft(float locationX, float locationY, int speedX, int speedY, int hp,
                            int shootNum, int power, int direction) {
        super(locationX, locationY, speedX, speedY);
        this.hp = hp;
        this.maxHp = hp;
        this.shootNum = shootNum;
        this.power = power;
        this.direction = direction;
    }

    /** 生命值降至零时标记飞机失效，子类可在 vanish() 中注销观察者。 */
    public void decreaseHp(int decrease){
        hp -= decrease;
        if(hp <= 0){
            hp=0;
            vanish();
        }
    }

    public int getHp() { return hp; }

    public int getMaxHp() { return maxHp; }

    public int getShootNum() { return shootNum; }

    public int getPower() {
        return power;
    }

    public int getDirection() {
        return direction;
    }

    public List<BaseBullet> shoot() {
        return shootMode.shoot();
    }
}

