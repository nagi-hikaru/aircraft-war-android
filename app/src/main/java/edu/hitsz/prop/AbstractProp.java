package edu.hitsz.prop;

import edu.hitsz.basic.AbstractFlyingObject;

/** 表示可拾取的飞行物，被英雄机拾取时执行其效果。 */
public abstract class AbstractProp extends AbstractFlyingObject {

    public AbstractProp(float locationX, float locationY, int speedX, int speedY) {
        super(locationX, locationY, speedX, speedY);
    }

    /**
     * 激活道具效果。
     */
    public abstract void activate();
}
