package edu.hitsz.aircraft.shootmode;

import edu.hitsz.aircraft.instance.AbstractAircraft;
import edu.hitsz.bullet.BaseBullet;
import edu.hitsz.bullet.BulletStyle;

import java.util.LinkedList;
import java.util.List;

/** 按等角间隔向周围发射子弹。 */
public class CircleShoot extends ShootMode {

    private static final double FULL_CIRCLE_DEGREE = 360.0;

    // 以竖直方向为起始轴，实际朝向还取决于基础速度的正负。
    private static final double START_ANGLE_OFFSET = -90.0;

    public CircleShoot(AbstractAircraft aircraft) {
        super(aircraft, BulletStyle.CIRCLE);
    }

    @Override
    public List<BaseBullet> shoot() {
        int shootNum = isHero ? 25 : aircraft.getShootNum();
        float locationX = aircraft.getLocationX();
        float locationY = aircraft.getLocationY();
        int power = aircraft.getPower();
        int baseSpeed = calculateBaseSpeed();

        List<BaseBullet> bullets = new LinkedList<>();

        double angleStep = FULL_CIRCLE_DEGREE / shootNum;

        for (int i = 0; i < shootNum; i++) {
            double angle = Math.toRadians(START_ANGLE_OFFSET + angleStep * i);

            int horizontalSpeed = (int) (baseSpeed * Math.cos(angle));
            int verticalSpeed = (int) (baseSpeed * Math.sin(angle));

            bullets.add(createBullet(locationX, locationY, horizontalSpeed, verticalSpeed, power));
        }

        return bullets;
    }
}
