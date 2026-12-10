package edu.hitsz.aircraft.shootmode;

import edu.hitsz.aircraft.instance.AbstractAircraft;
import edu.hitsz.bullet.BaseBullet;

import java.util.LinkedList;
import java.util.List;

/** 以飞机为中心排开子弹，沿竖直方向发射。 */
public class StraightShoot extends ShootMode {

    /**
     * 相邻子弹之间的水平间距（像素）
     */
    private static final int BULLET_GAP = 10;

    /**
     * 构造函数
     *
     * @param aircraft 执行射击的飞机对象
     */
    public StraightShoot(AbstractAircraft aircraft) {
        super(aircraft);
    }

    /**
     * 执行直线射击，根据飞机属性创建一排水平排列的子弹
     * 子弹会在水平方向上均匀分布，以飞机当前位置为中心
     *
     * @return 创建的子弹列表，英雄飞机创建HeroBullet，敌机创建EnemyBullet
     */
    @Override
    public List<BaseBullet> shoot() {
        int shootNum = aircraft.getShootNum();
        float locationX = aircraft.getLocationX();
        float locationY = aircraft.getLocationY();
        int power = aircraft.getPower();
        int baseSpeed = calculateBaseSpeed();

        List<BaseBullet> bullets = new LinkedList<>();

        // 计算子弹排的总宽度，使子弹以飞机为中心对称分布
        float bulletGap = BULLET_GAP * aircraft.getPixelScale();
        float totalWidth = (shootNum - 1) * bulletGap;
        float startX = locationX - totalWidth / 2f;

        // 创建每颗子弹，水平速度为0，垂直向下或向上飞行
        for (int i = 0; i < shootNum; i++) {
            float bulletX = startX + i * bulletGap;
            bullets.add(createBullet(bulletX, locationY, 0, baseSpeed, power));
        }

        return bullets;
    }
}
