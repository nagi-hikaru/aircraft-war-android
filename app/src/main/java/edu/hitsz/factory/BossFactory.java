package edu.hitsz.factory;

import edu.hitsz.aircraft.instance.AbstractEnemy;
import edu.hitsz.aircraft.instance.BossEnemy;
import edu.hitsz.application.ImageManager;
import edu.hitsz.application.Main;
import edu.hitsz.utils.PropReader;

//DONE:  boss 敌机工厂
public class BossFactory extends EnemyFactory {

    protected int num = 0;

    public BossFactory(String difficulty) {
        super(
                PropReader.getValue(difficulty, "bossSpeedX"),
                PropReader.getValue(difficulty, "bossSpeedY"),
                PropReader.getValue(difficulty, "bossHp"),
                PropReader.getValue(difficulty, "bossShootNum"),
                PropReader.getValue(difficulty, "bossPower"),
                PropReader.getValue(difficulty, "bossDirection"),
                PropReader.getValue(difficulty, "bossScore"),
                difficulty.equals("hell") ? PropReader.getValue(difficulty, "bossHpIncreaseFactor") : 0,
                0
        );
    }

    /**
     * 创建一个Boss敌机实例
     * 位置在屏幕顶部区域随机生成，播放Boss音乐，并累加Boss的额外生命值
     * 每次创建Boss时，num计数器递增，用于计算累积的额外生命值
     *
     * @param level 游戏等级（当前未使用，Boss属性通过num计数器增长）
     * @return 创建的Boss敌机对象
     */
    @Override
    public AbstractEnemy createAircraft(int level) {
        // 播放Boss音乐
        // 累加Boss计数器
        num++;
        // 计算当前Boss的生命值（基础生命值 + 计数器 * 增长因子）
        int currHp = hp + num * hpIncreaseFactor;
        System.out.println("Boss HP: " + currHp);
        return new BossEnemy((int) (Math.random() * (Main.WINDOW_WIDTH - ImageManager.BOSS_ENEMY_IMAGE.getWidth()))
                , (int) (Math.random() * Main.WINDOW_HEIGHT * 0.05)
                , speedX, speedY, currHp, shootNum, power, direction, score);
    }
}
