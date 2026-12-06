package edu.hitsz.factory;

import edu.hitsz.aircraft.instance.AbstractEnemy;

//DONE: 敌机工厂抽象类
public abstract class EnemyFactory {

    protected final int speedX;
    protected final int speedY;
    protected final int hp;
    protected final int shootNum;
    protected final int power;
    protected final int direction;
    protected final int score;
    protected final int hpIncreaseFactor;
    protected final int speedIncreaseFactor;

    public EnemyFactory(int speedX, int speedY, int hp, int shootNum,
                        int power, int direction, int score,
                        int hpIncreaseFactor, int speedIncreaseFactor) {
        this.speedX = speedX;
        this.speedY = speedY;
        this.hp = hp;
        this.shootNum = shootNum;
        this.power = power;
        this.direction = direction;
        this.score = score;
        this.hpIncreaseFactor = hpIncreaseFactor;
        this.speedIncreaseFactor = speedIncreaseFactor;
    }

    protected final float spawnX(float fieldWidth, float spriteWidth) {
        return (float) (spriteWidth / 2f + Math.random() * (fieldWidth - spriteWidth));
    }

    protected final float spawnY(float fieldHeight) {
        return (float) (Math.random() * fieldHeight * 0.05);
    }

    public final AbstractEnemy createAircraft(int level, float fieldWidth, float fieldHeight) {
        return createAircraft(level, fieldWidth, fieldHeight, 1f);
    }

    public abstract AbstractEnemy createAircraft(int level, float fieldWidth, float fieldHeight,
                                                 float pixelScale);
}
