package edu.hitsz.game;

import android.content.Context;
import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.Paint;
import android.graphics.RectF;
import android.util.Log;
import android.view.SurfaceHolder;
import android.view.SurfaceView;

/** 管理 Surface 生命周期，在同一后台线程内更新画面状态并绘制每一帧。 */
public abstract class BaseGame extends SurfaceView
        implements SurfaceHolder.Callback, Runnable {
    private static final String TAG = "AircraftWar";
    private static final int FRAME_MS = 40;
    /** 画布尺寸以实际像素记录，缩放比例用于换算素材大小和基础速度。 */
    protected static final class Playfield {
        private static final float REFERENCE_ART_WIDTH = 512f;
        private static final float REFERENCE_ART_HEIGHT = 768f;

        final float width;
        final float height;
        final float pixelScale;

        Playfield(int pixelWidth, int pixelHeight) {
            width = pixelWidth;
            height = pixelHeight;
            pixelScale = pixelScaleFor(pixelWidth, pixelHeight);
        }

        static float pixelScaleFor(int width, int height) {
            // 取较短的缩放比例，使宽屏和窄屏上的素材与移动速度按同一比例换算。
            return Math.min(width / REFERENCE_ART_WIDTH, height / REFERENCE_ART_HEIGHT);
        }
    }

    protected final Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG
            | Paint.FILTER_BITMAP_FLAG);
    private final RectF spriteBounds = new RectF();
    private volatile Playfield playfield;
    private Playfield appliedPlayfield;
    private volatile boolean running;
    private volatile boolean paused;
    private Thread gameThread;

    public BaseGame(Context context) {
        super(context);
        getHolder().addCallback(this);
    }

    @Override
    public void surfaceCreated(SurfaceHolder holder) {
        running = true;
        gameThread = new Thread(this, "aircraft-war-render");
        gameThread.start();
        Log.d(TAG, "render thread started");
    }

    @Override
    public void surfaceChanged(SurfaceHolder holder, int format, int w, int h) {
        playfield = w > 0 && h > 0 ? new Playfield(w, h) : null;
    }

    @Override
    public void surfaceDestroyed(SurfaceHolder holder) {
        running = false;
        Thread thread = gameThread;
        if (thread == null) return;
        thread.interrupt();
        // 等待绘制线程退出，确保 Surface 销毁回调返回后画布已无人使用。
        boolean interrupted = false;
        while (thread.isAlive()) {
            try {
                thread.join();
            } catch (InterruptedException e) {
                interrupted = true;
            }
        }
        gameThread = null;
        playfield = null;
        Log.d(TAG, "render thread stopped");
        if (interrupted) Thread.currentThread().interrupt();
    }

    @Override
    public void run() {
        while (running) {
            long start = android.os.SystemClock.uptimeMillis();
            // 整帧使用同一份尺寸快照，尺寸变化先应用到对象位置，再进入逻辑和绘制。
            Playfield frame = playfield;
            if (frame != null) {
                if (appliedPlayfield == null || appliedPlayfield.width != frame.width
                        || appliedPlayfield.height != frame.height) {
                    onPlayfieldChanged(appliedPlayfield, frame);
                    appliedPlayfield = frame;
                }
                if (!paused) updateGame(frame);
                renderFrame(frame);
            }
            long remaining = FRAME_MS - (android.os.SystemClock.uptimeMillis() - start);
            try {
                Thread.sleep(Math.max(1, remaining));
            } catch (InterruptedException e) {
                return;
            }
        }
    }

    private void renderFrame(Playfield frame) {
        SurfaceHolder holder = getHolder();
        Canvas canvas = holder.lockCanvas();
        if (canvas == null) return;
        try {
            canvas.drawColor(Color.BLACK);
            drawGame(canvas, frame);
        } finally {
            holder.unlockCanvasAndPost(canvas);
        }
    }

    /** 暂停逻辑更新，保留游戏画面的绘制。 */
    public final void setPaused(boolean paused) {
        this.paused = paused;
    }

    protected final boolean isPaused() {
        return paused;
    }

    protected abstract void onPlayfieldChanged(Playfield previous, Playfield current);

    protected abstract void updateGame(Playfield frame);

    protected abstract void drawGame(Canvas canvas, Playfield frame);

    protected final void drawSprite(Canvas c, Bitmap image, float x, float y,
                                    float width, float height) {
        float halfW = width / 2f;
        float halfH = height / 2f;
        spriteBounds.set(x - halfW, y - halfH, x + halfW, y + halfH);
        c.drawBitmap(image, null, spriteBounds, paint);
    }
}
