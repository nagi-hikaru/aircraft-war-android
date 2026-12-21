package edu.hitsz.aircraft.instance;

import edu.hitsz.bullet.BaseBullet;
import edu.hitsz.factory.PropFactory;
import edu.hitsz.prop.AbstractProp;
import edu.hitsz.prop.SubjectProp;

import java.util.List;

/** 敌机的击杀分数和护盾充能值分别计算。 */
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

    public abstract int getChargeReward();

    public List<AbstractProp> spawnProp() {
        return PropFactory.createProp(this);
    }

    /** 敌机发射的子弹也要响应炸弹和冰冻道具。 */
    @Override
    public List<BaseBullet> shoot() {
        List<BaseBullet> res = super.shoot();
        SubjectProp.addObservers(res);
        return res;
    }

    @Override
    public void vanish() {
        SubjectProp.removeObserver(this);
        super.vanish();
    }
}
