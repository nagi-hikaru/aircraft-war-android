package edu.hitsz.prop;

import edu.hitsz.basic.AbstractFlyingObject;

/** 触发已注册飞行物各自的冰冻反应。 */
public class FreezeProp extends SubjectProp {

    public FreezeProp(float locationX, float locationY, int speedX, int speedY) {
        super(locationX, locationY, speedX, speedY);
    }

    @Override
    public void notifyObservers() {
        for (AbstractFlyingObject observer : observers) {
            observer.freeze();
        }
    }

    @Override
    public void activate() {
        notifyObservers();
    }
}
