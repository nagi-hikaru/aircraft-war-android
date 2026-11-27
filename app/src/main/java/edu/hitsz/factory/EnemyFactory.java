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

    protected final int spawnX(float fieldWidth, int spriteWidth) {
        return (int) (spriteWidth / 2f + Math.random() * (fieldWidth - spriteWidth));
    }

    protected final int spawnY(float fieldHeight) {
        return (int) (Math.random() * fieldHeight * 0.05);
    }

    public abstract AbstractEnemy createAircraft(int level, float fieldWidth, float fieldHeight);
}
