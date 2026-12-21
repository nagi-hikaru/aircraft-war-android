package edu.hitsz.basic;

import edu.hitsz.aircraft.instance.AbstractAircraft;
import edu.hitsz.Image.ImageManager;

import android.graphics.Bitmap;
import java.util.Timer;

/**
 * 统一管理飞机、子弹和道具的移动、碰撞与失效状态。
 *
 * @author hitsz
 */
public abstract class AbstractFlyingObject {

    // 坐标表示贴图中心在画布上的位置，单位为像素。
    protected float locationX;
    protected float locationY;

    // 每个逻辑步将基础速度按移动比例换算为像素位移。
    protected int speedX;
    protected int speedY;
    private float pixelScale = 1f;

    // 第一次读取时通过 ImageManager 取出共享贴图。
    protected Bitmap image = null;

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

    /** 按基础速度移动，碰到左右边界时反向，越过底边时失效。 */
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

    /** 按中心点和缩放后的矩形判定碰撞。飞机只取贴图中间一半的高度，边缘相切不算碰撞。 */
    public boolean crash(AbstractFlyingObject flyingObject) {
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

