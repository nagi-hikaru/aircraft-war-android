package edu.hitsz.basic;

import edu.hitsz.aircraft.instance.AbstractAircraft;
import edu.hitsz.Image.ImageManager;

import android.graphics.Bitmap;
import java.util.Timer;

/**
 * 可飞行对象的基类
 * @author hitsz
 */
public abstract class AbstractFlyingObject {

    // 图片中心在游戏画布上的像素位置
    protected float locationX;
    protected float locationY;

    // 基础速度用于难度配置和弹道计算，每帧按屏幕比例换算为像素位移。
    protected int speedX;
    protected int speedY;
    private float pixelScale = 1f;

    // 第一次读取时通过 ImageManager 取出共享贴图。
    protected Bitmap image = null;

    // 无效对象在当帧结算结束后由游戏循环移除。
    protected boolean isValid = true;

    // 子类用于在冻结或减速结束后恢复速度。
    protected Timer freezeTimer;

    public AbstractFlyingObject(float locationX, float locationY, int speedX, int speedY) {
        this.locationX = locationX;
        this.locationY = locationY;
        this.speedX = speedX;
        this.speedY = speedY;
        this.freezeTimer = null;
    }

    /**
     * 可飞行对象根据速度移动
     * 若飞行对象触碰到横向边界，横向速度反向
     */
    public void forward(float fieldWidth, float fieldHeight) {
        advancePosition(pixelScale);
        if (locationX <= 0) {
            locationX = 0;
            speedX = Math.abs(speedX);
        } else if (locationX >= fieldWidth) {
            locationX = fieldWidth;
            speedX = -Math.abs(speedX);
        }
        if (locationY >= fieldHeight) {
            vanish();
        }
    }

    protected final void advancePosition(float movementScale) {
        locationX += speedX * movementScale;
        locationY += speedY * movementScale;
    }

    /**
     * 碰撞检测，当对方坐标进入我方范围，判定我方击中<br>
     * 对方与我方覆盖区域有交叉即判定撞击。
     *  <br>
     * 非飞机对象区域：
     *  横向，[x - width/2, x + width/2]
     *  纵向，[y - height/2, y + height/2]
     *  <br>
     * 飞机对象区域：
     *  横向，[x - width/2, x + width/2]
     *  纵向，[y - height/4, y + height/4]
     *
     * @param flyingObject 撞击对方
     * @return true: 我方被击中; false 我方未被击中
     */
    public boolean crash(AbstractFlyingObject flyingObject) {
        // 飞机沿纵向使用一半的贴图高度作为碰撞区域。
        int factor = this instanceof AbstractAircraft ? 2 : 1;
        int fFactor = flyingObject instanceof AbstractAircraft ? 2 : 1;

        float halfWidth = (flyingObject.getWidth() + getWidth()) / 2f;
        float halfHeight = (flyingObject.getHeight() / fFactor + getHeight() / factor) / 2f;
        return Math.abs(flyingObject.getLocationX() - locationX) < halfWidth
                && Math.abs(flyingObject.getLocationY() - locationY) < halfHeight;
    }

    public float getLocationX() {
        return locationX;
    }

    public float getLocationY() {
        return locationY;
    }

    public void setLocation(double locationX, double locationY){
        this.locationX = (float) locationX;
        this.locationY = (float) locationY;
    }

    public void setSpeedX(int speedX) {
        this.speedX = speedX;
    }

    public void setSpeedY(int speedY) {
        this.speedY = speedY;
    }

    public int getSpeedX() { return speedX; }

    public int getSpeedY() {
        return speedY;
    }

    public Bitmap getImage() {
        if (image == null){
            image = ImageManager.get(this);
        }
        return image;
    }

    public final void setPixelScale(float pixelScale) {
        this.pixelScale = pixelScale;
    }

    public final float getPixelScale() {
        return pixelScale;
    }

    public float getWidth() {
        return getImage().getWidth() * pixelScale;
    }

    public float getHeight() {
        return getImage().getHeight() * pixelScale;
    }


    /** 标记对象失效，等待游戏循环统一回收。 */
    public void vanish() {
        isValid = false;
    }

    public boolean notValid() {
        return !this.isValid;
    }

    public void bomb() {}

    public void freeze() {}
}

