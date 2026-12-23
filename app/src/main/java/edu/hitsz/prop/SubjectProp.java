package edu.hitsz.prop;

import edu.hitsz.basic.AbstractFlyingObject;
import edu.hitsz.bullet.BaseBullet;

import java.util.ArrayList;
import java.util.List;

/** 维护一局游戏中可接收炸弹或冰冻效果的飞行物。 */
public abstract class SubjectProp extends AbstractProp {

    protected static final List<AbstractFlyingObject> observers = new ArrayList<>();

    public SubjectProp(float locationX, float locationY, int speedX, int speedY) {
        super(locationX, locationY, speedX, speedY);
    }

    public static void addObserver(AbstractFlyingObject observer) {
        observers.add(observer);
    }

    public static void addObservers(List<BaseBullet> newObservers) {
        observers.addAll(newObservers);
    }

    public static void removeObserver(AbstractFlyingObject observer) {
        observers.remove(observer);
    }

    /** 新一局开始前清除旧飞行物的注册记录。 */
    public static void clearObservers() {
        observers.clear();
    }

    @Override
    public final void activate() {
        notifyObservers();
    }

    protected abstract void notifyObservers();
}
