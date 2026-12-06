package edu.hitsz.factory;

import edu.hitsz.aircraft.instance.AbstractAircraft;
import edu.hitsz.aircraft.instance.BossEnemy;
import edu.hitsz.aircraft.instance.MobEnemy;
import edu.hitsz.prop.*;
import edu.hitsz.utils.PropReader;

import java.util.ArrayList;
import java.util.List;
import java.util.Random;

//DONE: 创建道具简单工厂类
public class PropFactory {

    private static final Random random = new Random();

    private static final int speedY = PropReader.getValue("propSpeedY");

    // 敌机的道具掉落池
    private static final String[] eliteProps     = new String[]{"Blood", "Bullet", "BulletPlus"};
    private static final String[] elitePlusProps = new String[]{"Blood", "Bomb", "Bullet", "BulletPlus"};
    private static final String[] eliteProProps  = new String[]{"Blood", "Bomb", "Freeze", "Bullet", "BulletPlus"};
    private static final String[] bossProps   = new String[]{"Blood", "Bomb", "Freeze", "Bullet", "BulletPlus"};

    private PropFactory() {}

    /**
     * 根据被击败的敌机类型创建道具
     * Boss敌机会掉落3个道具，其它精英敌人有50%概率掉落道具，普通敌人不掉落道具
     *
     * @param aircraft 被摧毁的敌机对象
     * @return 生成的道具列表，如果没有生成道具则返回空列表
     */
    public static List<AbstractProp> createProp(AbstractAircraft aircraft) {
        List<AbstractProp> props = new ArrayList<>();
        if (aircraft == null || !aircraft.notValid()) {
            return props;
        }
        float locationX = aircraft.getLocationX();
        float locationY = aircraft.getLocationY();
        float pixelScale = aircraft.getPixelScale();
        if (aircraft instanceof MobEnemy) {
            return props;
        } else if (aircraft instanceof BossEnemy) {
            for (int i = 0; i < 3; i++) {
                props.add(randomProp(bossProps, locationX + 30f * pixelScale * (i - 1), locationY));
            }
        } else if (random.nextBoolean()) {
            switch (aircraft.getClass().getSimpleName()) {
                case "EliteEnemy" :
                    props.add(randomProp(eliteProps, locationX, locationY));
                    break;
                case "ElitePlusEnemy" :
                    props.add(randomProp(elitePlusProps, locationX, locationY));
                    break;
                case "EliteProEnemy" :
                    props.add(randomProp(eliteProProps, locationX, locationY));
                    break;
                default:
            }
        }
        for (AbstractProp prop : props) {
            prop.setPixelScale(pixelScale);
        }
        return props;
    }

    /**
     * 从给定的道具类型数组中随机选择一个类型并创建道具实例
     *
     * @param props 可选的道具类型数组
     * @param locationX 道具的X坐标位置
     * @param locationY 道具的Y坐标位置
     * @return 随机选择的道具实例
     */
    private static AbstractProp randomProp(String[] props, float locationX, float locationY) {
        int dex = random.nextInt(props.length);
        return getProp(props[dex], locationX, locationY);
    }
    
    /**
     * 根据道具类型创建具体的道具实例
     *
     * @param type 要创建的道具类型（Blood/Bomb/Freeze/Bullet/BulletPlus）
     * @param locationX 道具的X坐标
     * @param locationY 道具的Y坐标
     * @return 对应的道具实例，如果类型无效则返回null
     */
    private static AbstractProp getProp(String type, float locationX, float locationY) {
        switch (type) {
            case "Blood":
                return new BloodProp(locationX, locationY, 0, speedY);
            case "Bomb":
                return new BombProp(locationX, locationY, 0, speedY);
            case "Freeze":
                return new FreezeProp(locationX, locationY, 0, speedY);
            case "Bullet":
                return new BulletProp(locationX, locationY, 0, speedY);
            case "BulletPlus":
                return new BulletPlusProp(locationX, locationY, 0, speedY);
            default:
                return null;
        }
    }
}
