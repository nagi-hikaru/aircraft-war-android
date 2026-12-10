package edu.hitsz.aircraft.shootmode;

import edu.hitsz.aircraft.instance.AbstractAircraft;
import edu.hitsz.bullet.BaseBullet;
import edu.hitsz.bullet.BulletStyle;

import java.util.LinkedList;
import java.util.List;

/** 按等角间隔向周围发射子弹。 */
public class CircleShoot extends ShootMode {

    /**
     * 完整圆周的角度（度）
     */
    private static final double FULL_CIRCLE_DEGREE = 360.0;

    /**
     * 起始角度偏移量，使第一颗子弹朝上发射（-90度）
     */
    private static final double START_ANGLE_OFFSET = -90.0;

    /**
     * 构造函数
     *
     * @param aircraft 执行射击的飞机对象
     */
    public CircleShoot(AbstractAircraft aircraft) {
        super(aircraft, BulletStyle.CIRCLE);
    }

    /**
     * 执行环形射击，从飞机位置创建呈360度圆形分布的子弹
     * 子弹均匀分布在圆周上，向各个方向散射
     *
     * @return 创建的子弹列表，英雄飞机创建HeroBullet，敌机创建EnemyBullet
     */
    @Override
    public List<BaseBullet> shoot() {
        int shootNum = isHero ? 25 : aircraft.getShootNum();
        float locationX = aircraft.getLocationX();
        float locationY = aircraft.getLocationY();
        int power = aircraft.getPower();
        int baseSpeed = calculateBaseSpeed();

        List<BaseBullet> bullets = new LinkedList<>();

        // 计算每颗子弹之间的角度间隔
        double angleStep = FULL_CIRCLE_DEGREE / shootNum;

        // 创建环形分布的子弹
        for (int i = 0; i < shootNum; i++) {
            // 计算当前子弹的角度（转换为弧度）
            double angle = Math.toRadians(START_ANGLE_OFFSET + angleStep * i);

            // 根据角度计算水平和垂直速度分量
            int horizontalSpeed = (int) (baseSpeed * Math.cos(angle));
            int verticalSpeed = (int) (baseSpeed * Math.sin(angle));

            bullets.add(createBullet(locationX, locationY, horizontalSpeed, verticalSpeed, power));
        }

        return bullets;
    }
}
