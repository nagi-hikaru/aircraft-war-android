package edu.hitsz.aircraft.instance;

import edu.hitsz.bullet.BaseBullet;
import edu.hitsz.basic.AbstractFlyingObject;
import edu.hitsz.aircraft.shootmode.ShootMode;

import java.util.List;

/**
 * 所有种类飞机的抽象父类
 * @author hitsz
 */
public abstract class AbstractAircraft extends AbstractFlyingObject {

    protected ShootMode shootMode;
    protected int shootNum;
    protected int power;
    protected int direction;

    //最大生命值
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
    
    /**
     * 减少飞机生命值
     * 当受到伤害时调用此方法减少生命值，如果生命值降至0或以下，则将生命值设为0并使飞机消失
     *
     * @param decrease 要减少的生命值数量
     */
    public void decreaseHp(int decrease){
        hp -= decrease;
        // 如果生命值降至0或以下，使飞机消失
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

    /**
     * 飞机射击方法
     * @return
     *  可射击对象需实现，返回子弹列表
     *  非可射击对象空实现，返回空列表
     */
    public List<BaseBullet> shoot() {
        return shootMode.shoot();
    }
}


