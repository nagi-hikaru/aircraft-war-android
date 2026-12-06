package edu.hitsz.prop;

import edu.hitsz.basic.AbstractFlyingObject;

//DONE: 抽象道具类，定义抽象方法activate()
public abstract class AbstractProp extends AbstractFlyingObject {

    public AbstractProp(float locationX, float locationY, int speedX, int speedY) {
        super(locationX, locationY, speedX, speedY);
    }

    /**
     * 激活道具效果。
     */
    public abstract void activate();
}
