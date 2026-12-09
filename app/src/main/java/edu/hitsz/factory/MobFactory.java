package edu.hitsz.factory;

import edu.hitsz.aircraft.instance.MobEnemy;
import edu.hitsz.game.Difficulty;

public final class MobFactory extends EnemyFactory {
    public MobFactory(Difficulty difficulty) {
        super(difficulty, MobEnemy.class, "mob", true);
    }

    @Override
    protected MobEnemy createAt(float x, float y) {
        return new MobEnemy(x, y, speedX, speedY, hp, shootNum, power, direction, score);
    }
}
