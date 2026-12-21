package edu.hitsz.aircraft.shootmode;

import edu.hitsz.aircraft.instance.AbstractAircraft;
import edu.hitsz.bullet.BaseBullet;
import edu.hitsz.bullet.BulletStyle;

import java.util.LinkedList;
import java.util.List;

/** 逐步改变子弹的横向速度，形成扇形弹道。 */
public class SpreadShoot extends ShootMode {

    private static final int HERO_SPREAD_BULLET_COUNT = 5;

    public SpreadShoot(AbstractAircraft aircraft) {
        super(aircraft, BulletStyle.SPREAD);
    }

    @Override
    public List<BaseBullet> shoot() {
        int shootNum = isHero ? HERO_SPREAD_BULLET_COUNT : aircraft.getShootNum();
        float locationX = aircraft.getLocationX();
        float locationY = aircraft.getLocationY();
        int power = aircraft.getPower();
        int baseSpeed = calculateBaseSpeed();

        List<BaseBullet> bullets = new LinkedList<>();

        for (int i = 0; i < shootNum; i++) {
            int horizontalSpeed = -shootNum/2 + shootNum/2 * i;
            bullets.add(createBullet(locationX, locationY, horizontalSpeed, baseSpeed, power));
        }

        return bullets;
    }
}
