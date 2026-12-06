package edu.hitsz.aircraft.instance;

import edu.hitsz.bullet.BaseBullet;
import edu.hitsz.factory.PropFactory;
import edu.hitsz.prop.AbstractProp;
import edu.hitsz.prop.SubjectProp;

import java.util.List;

//DONE: 抽象敌机类
public abstract class AbstractEnemy extends AbstractAircraft {

    protected int score;

    public AbstractEnemy(float locationX, float locationY, int speedX, int speedY, int hp,
                         int shootNum, int power, int direction, int score) {
        super(locationX, locationY, speedX, speedY, hp, shootNum, power, direction);
        this.score = score;
    }

    public int getScore() {
        return score;
    }

    public int getChargeReward() {
        return 0;
    }

    /**
     * 通过道具工厂生成该敌机被击败后掉落的道具列表
     *
     * @return 生成的道具列表
     */
    public List<AbstractProp> spawnProp() {
        return PropFactory.createProp(this);
    }

    /**
     * 敌机射击方法
     * 重写父类射击方法，在发射子弹的同时将子弹注册为道具系统的观察者，
     * 使子弹能够接收道具状态变化的通知
     *
     * @return 发射的子弹列表
     */
    @Override
    public List<BaseBullet> shoot() {
        List<BaseBullet> res = super.shoot();
        SubjectProp.addObservers(res);
        return res;
    }

    /**
     * 敌机消失方法
     * 重写父类消失方法，在标记敌机消失的同时将其从道具系统的观察者列表中移除，
     * 确保该敌机不再接收道具状态变化的通知
     */
    @Override
    public void vanish() {
        SubjectProp.removeObserver(this);
        super.vanish();
    }
}
