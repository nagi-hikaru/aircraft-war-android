package edu.hitsz.factory;

import edu.hitsz.aircraft.instance.ElitePlusEnemy;
import edu.hitsz.game.Difficulty;

public final class ElitePlusFactory extends EnemyFactory {
    public ElitePlusFactory(Difficulty difficulty) {
        super(difficulty, ElitePlusEnemy.class, "elitePlus", true);
    }

    @Override
    protected ElitePlusEnemy createAt(float x, float y) {
        return new ElitePlusEnemy(x, y, speedX, speedY, hp, shootNum, power, direction, score);
    }
}
