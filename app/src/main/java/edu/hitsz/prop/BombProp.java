package edu.hitsz.prop;

import edu.hitsz.basic.AbstractFlyingObject;

import java.util.ArrayList;

//DONE: 炸弹道具
public class BombProp extends SubjectProp {

    public BombProp(float locationX, float locationY, int speedX, int speedY) {
        super(locationX, locationY, speedX, speedY);
    }

    /**
     * 通知所有观察者执行爆炸操作
     * 遍历观察者列表，调用每个观察者的bomb()方法，使其触发爆炸效果
     */
    @Override
    public void notifyObservers() {
        // 使用副本遍历，避免在遍历过程中观察者被移除导致ConcurrentModificationException
        for (AbstractFlyingObject observer : new ArrayList<>(observers)) {
            observer.bomb();
        }
    }

    /**
     * 激活炸弹道具效果
     * 当英雄飞机拾取该道具时，播放炸弹音效，并通知所有观察者（敌机子弹等）执行爆炸操作
     */
    @Override
    public void activate() {
        // 播放炸弹音效
        // 通知所有观察者执行爆炸
        notifyObservers();
    }
}
