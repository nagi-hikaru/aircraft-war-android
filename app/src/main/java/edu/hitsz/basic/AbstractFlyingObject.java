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

    //图片, null 表示未设置
    protected Bitmap image = null;

    //有效（生存）标记，标记为 false的对象会在下次刷新时清除
    protected boolean isValid = true;

    //freeze timer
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
        advancePosition();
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

    protected final void advancePosition() {
        locationX += speedX * pixelScale;
        locationY += speedY * pixelScale;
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
        // 缩放因子，用于控制 y轴方向区域范围
        int factor = this instanceof AbstractAircraft ? 2 : 1; //我方
        int fFactor = flyingObject instanceof AbstractAircraft ? 2 : 1;//对方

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


    /**
     * 标记消失
     * isValid = false.
     * notValid() => true.
     */
    public void vanish() {
        isValid = false;
    }

    public boolean notValid() {
        return !this.isValid;
    }

    public void bomb() {}

    public void freeze() {}
}

