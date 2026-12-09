package edu.hitsz.factory;

import edu.hitsz.aircraft.instance.EliteEnemy;
import edu.hitsz.game.Difficulty;

public final class EliteFactory extends EnemyFactory {
    public EliteFactory(Difficulty difficulty) {
        super(difficulty, EliteEnemy.class, "elite", true);
    }

    @Override
    protected EliteEnemy createAt(float x, float y) {
        return new EliteEnemy(x, y, speedX, speedY, hp, shootNum, power, direction, score);
    }
}
