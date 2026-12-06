package edu.hitsz.prop;

import edu.hitsz.basic.AbstractFlyingObject;

//DONE: 冻结道具
public class FreezeProp extends SubjectProp {

    public FreezeProp(float locationX, float locationY, int speedX, int speedY) {
        super(locationX, locationY, speedX, speedY);
    }

    /**
     * 通知所有观察者执行冻结操作
     * 遍历观察者列表，调用每个观察者的freeze()方法，使其暂停移动一段时间
     */
    @Override
    public void notifyObservers() {
        // 遍历所有观察者并调用其冻结方法
        for (AbstractFlyingObject observer : observers) {
            observer.freeze();
        }
    }

    /**
     * 激活冰冻道具效果
     * 当英雄飞机拾取该道具时，播放补给音效，并通知所有观察者（敌机子弹等）执行冻结操作
     */
    @Override
    public void activate() {
        // 播放补给音效
        // 通知所有观察者执行冻结
        notifyObservers();
    }
}
