package edu.hitsz.aircraft.shootmode;

import edu.hitsz.aircraft.instance.AbstractAircraft;
import edu.hitsz.bullet.BaseBullet;
import edu.hitsz.bullet.BulletStyle;

import java.util.LinkedList;
import java.util.List;

/** 逐步改变子弹的横向速度，形成扇形弹道。 */
public class SpreadShoot extends ShootMode {

    /**
     * 散射子弹数量
     */
    private static final int HERO_SPREAD_BULLET_COUNT = 5;

    /**
     * 构造函数
     *
     * @param aircraft 执行射击的飞机对象
     */
    public SpreadShoot(AbstractAircraft aircraft) {
        super(aircraft, BulletStyle.SPREAD);
    }

    /**
     * 执行散射，从飞机位置创建多颗具有不同水平速度的子弹
     * 子弹呈扇形散开，每颗子弹的水平速度递增，形成散射效果
     *
     * @return 创建的子弹列表，英雄飞机创建HeroBullet，敌机创建EnemyBullet
     */
    @Override
    public List<BaseBullet> shoot() {
        int shootNum = isHero ? HERO_SPREAD_BULLET_COUNT : aircraft.getShootNum();
        float locationX = aircraft.getLocationX();
        float locationY = aircraft.getLocationY();
        int power = aircraft.getPower();
        int baseSpeed = calculateBaseSpeed();

        List<BaseBullet> bullets = new LinkedList<>();

        // 创建散射子弹，每颗子弹的水平速度递增
        for (int i = 0; i < shootNum; i++) {
            int horizontalSpeed = -shootNum/2 + shootNum/2 * i;
            bullets.add(createBullet(locationX, locationY, horizontalSpeed, baseSpeed, power));
        }

        return bullets;
    }
}
