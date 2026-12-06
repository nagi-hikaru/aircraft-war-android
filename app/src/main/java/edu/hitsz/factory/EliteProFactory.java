package edu.hitsz.factory;

import edu.hitsz.aircraft.instance.AbstractEnemy;
import edu.hitsz.aircraft.instance.EliteProEnemy;
import edu.hitsz.Image.ImageManager;
import edu.hitsz.prop.SubjectProp;
import edu.hitsz.utils.PropReader;

//DONE: 添加一个精英敌机工厂类
public class EliteProFactory extends EnemyFactory {

    public EliteProFactory(String difficulty) {
        super(
                PropReader.getValue(difficulty, "eliteProSpeedX"),
                PropReader.getValue(difficulty, "eliteProSpeedY"),
                PropReader.getValue(difficulty, "eliteProHp"),
                PropReader.getValue(difficulty, "eliteProShootNum"),
                PropReader.getValue(difficulty, "eliteProPower"),
                PropReader.getValue(difficulty, "eliteProDirection"),
                PropReader.getValue(difficulty, "eliteProScore"),
                difficulty.equals("easy") ? 100 : PropReader.getValue("hpIncreaseFactor"),
                difficulty.equals("easy") ? 100 : PropReader.getValue("speedIncreaseFactor")
        );
    }

    /**
     * 创建一个王牌敌机实例
     * 位置在屏幕顶部区域随机生成，属性值根据等级进行缩放
     * X轴位置在整个屏幕宽度范围内随机，Y轴位置在屏幕顶部5%区域内随机
     * 速度、生命值等属性会根据传入的等级和增长因子进行指数增长
     *
     * @param level 游戏等级，用于计算敌机属性的增长倍数
     * @return 创建的王牌敌机对象
     */
    @Override
    public AbstractEnemy createAircraft(int level, float fieldWidth, float fieldHeight, float pixelScale) {
        AbstractEnemy eliteProEnemy = new EliteProEnemy(spawnX(fieldWidth, ImageManager.ElitePro_ENEMY_IMAGE.getWidth() * pixelScale)
                , spawnY(fieldHeight)
                , (int)(speedX * Math.pow(speedIncreaseFactor / 100.0, level))
                , (int)(speedY * Math.pow(speedIncreaseFactor / 100.0, level))
                , (int)(hp * Math.pow(hpIncreaseFactor / 100.0,  level))
                , shootNum, power, direction, score);
        eliteProEnemy.setPixelScale(pixelScale);
        SubjectProp.addObserver(eliteProEnemy);
        return eliteProEnemy;
    }
}
