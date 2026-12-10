package edu.hitsz.factory;

import edu.hitsz.Image.ImageManager;
import edu.hitsz.aircraft.instance.AbstractEnemy;
import edu.hitsz.game.Difficulty;
import edu.hitsz.game.GameConfig;
import edu.hitsz.prop.SubjectProp;

/** 按难度读取敌机属性，统一生成位置、应用屏幕比例并注册道具观察者。 */
public abstract class EnemyFactory {
    private final Class<? extends AbstractEnemy> enemyType;
    private final boolean observesProps;
    protected final int speedX;
    protected final int speedY;
    protected final int hp;
    protected final int shootNum;
    protected final int power;
    protected final int direction;
    protected final int score;

    protected EnemyFactory(Difficulty difficulty, Class<? extends AbstractEnemy> enemyType,
                           String prefix, boolean observesProps) {
        this.enemyType = enemyType;
        this.observesProps = observesProps;
        speedX = GameConfig.getValue(difficulty, prefix + "SpeedX");
        speedY = GameConfig.getValue(difficulty, prefix + "SpeedY");
        hp = GameConfig.getValue(difficulty, prefix + "Hp");
        shootNum = GameConfig.getValue(difficulty, prefix + "ShootNum");
        power = GameConfig.getValue(difficulty, prefix + "Power");
        direction = GameConfig.getValue(difficulty, prefix + "Direction");
        score = GameConfig.getValue(difficulty, prefix + "Score");
    }

    public final AbstractEnemy createAircraft(float fieldWidth, float fieldHeight, float pixelScale) {
        float spriteWidth = ImageManager.getSpriteWidth(enemyType) * pixelScale;
        float x = (float) (spriteWidth / 2f + Math.random() * (fieldWidth - spriteWidth));
        float y = (float) (Math.random() * fieldHeight * .05);
        AbstractEnemy enemy = createAt(x, y);
        enemy.setPixelScale(pixelScale);
        if (observesProps) SubjectProp.addObserver(enemy);
        return enemy;
    }

    protected abstract AbstractEnemy createAt(float x, float y);
}
