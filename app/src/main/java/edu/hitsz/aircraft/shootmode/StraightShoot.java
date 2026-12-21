package edu.hitsz.aircraft.shootmode;

import edu.hitsz.aircraft.instance.AbstractAircraft;
import edu.hitsz.bullet.BaseBullet;

import java.util.LinkedList;
import java.util.List;

/** 以飞机为中心排开子弹，沿竖直方向发射。 */
public class StraightShoot extends ShootMode {

    private static final int BULLET_GAP = 10;

    public StraightShoot(AbstractAircraft aircraft) {
        super(aircraft);
    }

    @Override
    public List<BaseBullet> shoot() {
        int shootNum = aircraft.getShootNum();
        float locationX = aircraft.getLocationX();
        float locationY = aircraft.getLocationY();
        int power = aircraft.getPower();
        int baseSpeed = calculateBaseSpeed();

        List<BaseBullet> bullets = new LinkedList<>();

        // 间距随飞机缩放，整排子弹以机身中心对齐。
        float bulletGap = BULLET_GAP * aircraft.getPixelScale();
        float totalWidth = (shootNum - 1) * bulletGap;
        float startX = locationX - totalWidth / 2f;

        for (int i = 0; i < shootNum; i++) {
            float bulletX = startX + i * bulletGap;
            bullets.add(createBullet(bulletX, locationY, 0, baseSpeed, power));
        }

        return bullets;
    }
}
