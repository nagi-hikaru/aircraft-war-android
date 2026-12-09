package edu.hitsz.factory;

import edu.hitsz.aircraft.instance.BossEnemy;
import edu.hitsz.game.Difficulty;
import edu.hitsz.game.GameConfig;

public final class BossFactory extends EnemyFactory {
    private final int hpIncrease;
    private int spawned;

    public BossFactory(Difficulty difficulty) {
        super(difficulty, BossEnemy.class, "boss", false);
        hpIncrease = difficulty == Difficulty.HELL
                ? GameConfig.getValue(difficulty, "bossHpIncreaseFactor") : 0;
    }

    @Override
    protected BossEnemy createAt(float x, float y) {
        int currentHp = hp + ++spawned * hpIncrease;
        return new BossEnemy(x, y, speedX, speedY, currentHp, shootNum, power, direction, score);
    }
}
