package edu.hitsz.prop;

import edu.hitsz.basic.AbstractFlyingObject;
import edu.hitsz.bullet.BaseBullet;

import java.util.ArrayList;
import java.util.List;

/** 维护一局游戏中可接收炸弹或冰冻效果的飞行物。 */
public abstract class SubjectProp extends AbstractProp {

    protected static List<AbstractFlyingObject> observers = new ArrayList<>();

    public SubjectProp(float locationX, float locationY, int speedX, int speedY) {
        super(locationX, locationY, speedX, speedY);
    }

    /**
     * 添加观察者到观察者列表中
     *
     * @param observer 要添加的观察者对象，通常是飞行物实例
     */
    public static void addObserver(AbstractFlyingObject observer) {
        observers.add(observer);
    }

    /**
     * 批量添加观察者到观察者列表中
     * 一次性将多个观察者添加到列表中，用于同时注册多个飞行物
     *
     * @param newObservers 要添加的观察者列表，包含多个BaseBullet实例
     */
    public static void addObservers(List<BaseBullet> newObservers) {
        observers.addAll(newObservers);
    }

    /**
     * 从观察者列表中移除指定的观察者
     * 当飞行物不再需要接收道具状态变化通知时，调用此方法取消注册
     *
     * @param observer 要移除的观察者对象，通常是飞行物实例
     */
    public static void removeObserver(AbstractFlyingObject observer) {
        observers.remove(observer);
    }

    /** 新一局开始前清除旧飞行物的注册记录。 */
    public static void clearObservers() {
        observers.clear();
    }

    abstract public void notifyObservers();
}
