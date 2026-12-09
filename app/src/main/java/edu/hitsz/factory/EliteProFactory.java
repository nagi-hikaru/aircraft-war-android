package edu.hitsz.factory;

import edu.hitsz.aircraft.instance.EliteProEnemy;
import edu.hitsz.game.Difficulty;

public final class EliteProFactory extends EnemyFactory {
    public EliteProFactory(Difficulty difficulty) {
        super(difficulty, EliteProEnemy.class, "elitePro", true);
    }

    @Override
    protected EliteProEnemy createAt(float x, float y) {
        return new EliteProEnemy(x, y, speedX, speedY, hp, shootNum, power, direction, score);
    }
}
