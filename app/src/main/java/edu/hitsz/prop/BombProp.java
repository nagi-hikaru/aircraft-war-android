package edu.hitsz.prop;

import edu.hitsz.basic.AbstractFlyingObject;

import java.util.ArrayList;

/** 将炸弹效果分发给已注册的飞行物。 */
public class BombProp extends SubjectProp {

    public BombProp(float locationX, float locationY, int speedX, int speedY) {
        super(locationX, locationY, speedX, speedY);
    }

    /** 逐个触发已注册飞行物的炸弹反应。 */
    @Override
    public void notifyObservers() {
        // 爆炸可能移除观察者，遍历快照以保持迭代有效。
        for (AbstractFlyingObject observer : new ArrayList<>(observers)) {
            observer.bomb();
        }
    }

    @Override
    public void activate() {
        notifyObservers();
    }
}
