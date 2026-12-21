package edu.hitsz.bullet;

import edu.hitsz.basic.AbstractFlyingObject;
import edu.hitsz.prop.SubjectProp;

/**
 * 子弹沿发射方向移动，触及画布边界时失效。
 *
 * @author hitsz
 */
public abstract class BaseBullet extends AbstractFlyingObject {
    private static final float REFERENCE_FLIGHT_HEIGHT = 768f;

    private final int power;
    private final BulletStyle style;

    public BaseBullet(float locationX, float locationY, int speedX, int speedY, int power) {
        this(locationX, locationY, speedX, speedY, power, BulletStyle.STRAIGHT);
    }

    protected BaseBullet(float locationX, float locationY, int speedX, int speedY,
                         int power, BulletStyle style) {
        super(locationX, locationY, speedX, speedY);
        this.power = power;
        this.style = style;
    }

    @Override
    public void forward(float fieldWidth, float fieldHeight) {
        // 两个方向共用高度比例，保持环射和散射的发射角度。
        advancePosition(fieldHeight / REFERENCE_FLIGHT_HEIGHT);
        if (locationX <= 0 || locationX >= fieldWidth
                || locationY <= 0 || locationY >= fieldHeight) {
            vanish();
        }
    }

    /** 子弹离场后解除道具订阅，避免观察者列表持续持有失效对象。 */
    @Override
    public void vanish() {
        SubjectProp.removeObserver(this);
        super.vanish();
    }

    public int getPower() {
        return power;
    }

    public BulletStyle getStyle() {
        return style;
    }
}
