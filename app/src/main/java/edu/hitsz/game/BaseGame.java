package edu.hitsz.game;

import android.content.Context;
import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.Paint;
import android.graphics.RectF;
import android.os.SystemClock;
import android.util.Log;
import android.view.SurfaceHolder;
import android.view.SurfaceView;

import java.util.concurrent.TimeUnit;

/** 独立步进游戏逻辑，并在绘制线程显示最新的画面快照。 */
public abstract class BaseGame<RenderState> extends SurfaceView
        implements SurfaceHolder.Callback {
    private static final String TAG = "AircraftWar";
    private static final long UPDATE_INTERVAL_MS = 40;
    private static final int TARGET_RENDER_FPS = 60;
    private static final long RENDER_INTERVAL_NANOS = TimeUnit.SECONDS.toNanos(1) / TARGET_RENDER_FPS;
    private static final int MAX_UPDATES_PER_CYCLE = 3;
    private static final long PAUSED = -1;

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
            // 用较小的比例等比缩放素材。子弹的飞行速度另按画布高度换算。
            return Math.min(width / REFERENCE_ART_WIDTH, height / REFERENCE_ART_HEIGHT);
        }
    }

    private static final class Frame<State> {
        final Playfield playfield;
        final State state;

        Frame(Playfield playfield, State state) {
            this.playfield = playfield;
            this.state = state;
        }
    }

    protected final Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG
            | Paint.FILTER_BITMAP_FLAG);
    private final RectF spriteBounds = new RectF();
    private volatile Playfield playfield;
    private Playfield appliedPlayfield;
    // 将画布尺寸与同一逻辑步的状态一起发布，绘制线程只需读取最新快照。
    private volatile Frame<RenderState> latestFrame;
    private volatile boolean running;
    private volatile long resumedAtMs = SystemClock.uptimeMillis();
    private Thread logicThread;
    private Thread renderThread;

    public BaseGame(Context context) {
        super(context);
        getHolder().addCallback(this);
    }

    @Override
    public void surfaceCreated(SurfaceHolder holder) {
        running = true;
        logicThread = new Thread(this::runLogic, "aircraft-war-logic");
        renderThread = new Thread(() -> runRendering(holder), "aircraft-war-render");
        logicThread.start();
        renderThread.start();
        Log.d(TAG, "logic and render threads started");
    }

    @Override
    public void surfaceChanged(SurfaceHolder holder, int format, int w, int h) {
        playfield = w > 0 && h > 0 ? new Playfield(w, h) : null;
    }

    @Override
    public void surfaceDestroyed(SurfaceHolder holder) {
        running = false;
        if (logicThread == null) return;
        logicThread.interrupt();
        renderThread.interrupt();
        // 等待两个线程退出，防止 Surface 销毁后仍有旧线程绘制。
        boolean interrupted = false;
        while (logicThread.isAlive() || renderThread.isAlive()) {
            try {
                logicThread.join();
                renderThread.join();
            } catch (InterruptedException e) {
                interrupted = true;
            }
        }
        logicThread = null;
        renderThread = null;
        latestFrame = null;
        playfield = null;
        Log.d(TAG, "logic and render threads stopped");
        if (interrupted) Thread.currentThread().interrupt();
    }

    private void runLogic() {
        Playfield previousFrame = null;
        long previousResumeTime = PAUSED;
        long nextUpdateAt = SystemClock.uptimeMillis();

        while (running) {
            long now = SystemClock.uptimeMillis();
            Playfield frame = playfield;
            long resumeTime = resumedAtMs;
            boolean frameChanged = frame != previousFrame;
            boolean updated = false;

            // 暂停和画布重建期间不累计待补算的逻辑步。
            if (frame == null || resumeTime == PAUSED || frameChanged) {
                nextUpdateAt = now + UPDATE_INTERVAL_MS;
            } else if (resumeTime != previousResumeTime) {
                nextUpdateAt = resumeTime + UPDATE_INTERVAL_MS;
            }
            previousResumeTime = resumeTime;
            previousFrame = frame;

            if (frame != null) {
                if (frameChanged) applyPlayfield(frame);
                // 短暂延迟时补算逻辑步，长时间停顿后丢弃过期的步数，避免持续追赶。
                long earliestUpdateAt = now - (MAX_UPDATES_PER_CYCLE - 1) * UPDATE_INTERVAL_MS;
                nextUpdateAt = Math.max(nextUpdateAt, earliestUpdateAt);
                while (running && resumedAtMs == resumeTime && resumeTime != PAUSED
                        && playfield == frame && nextUpdateAt <= now) {
                    updateGame(frame);
                    // 以计划时刻为基准递增，避免逻辑计算耗时逐步累积。
                    nextUpdateAt += UPDATE_INTERVAL_MS;
                    updated = true;
                }
                if (frameChanged || updated) {
                    latestFrame = new Frame<>(frame, captureRenderState());
                }
            }
            if (!sleepUntil(nextUpdateAt)) return;
        }
    }

    private void applyPlayfield(Playfield frame) {
        if (appliedPlayfield == null || appliedPlayfield.width != frame.width
                || appliedPlayfield.height != frame.height) {
            onPlayfieldChanged(appliedPlayfield, frame);
        }
        appliedPlayfield = frame;
    }

    private void runRendering(SurfaceHolder holder) {
        long nextRenderAt = System.nanoTime();
        while (running) {
            long startedAt = System.nanoTime();
            if (startedAt - nextRenderAt >= RENDER_INTERVAL_NANOS) {
                // 跳过已错过的绘制时隙，让下一帧回到正常节奏。
                nextRenderAt = startedAt;
            }
            nextRenderAt += RENDER_INTERVAL_NANOS;
            if (latestFrame != null) renderFrame(holder);
            try {
                TimeUnit.NANOSECONDS.sleep(nextRenderAt - System.nanoTime());
            } catch (InterruptedException e) {
                return;
            }
        }
    }

    private static boolean sleepUntil(long timeMs) {
        try {
            Thread.sleep(Math.max(1, timeMs - SystemClock.uptimeMillis()));
            return true;
        } catch (InterruptedException e) {
            return false;
        }
    }

    private void renderFrame(SurfaceHolder holder) {
        Canvas canvas;
        try {
            canvas = holder.lockHardwareCanvas();
        } catch (IllegalStateException unavailableSurface) {
            // Surface 重建时可能暂时无法锁定画布，等待下一帧重试。
            return;
        }
        if (canvas == null) return;
        try {
            canvas.drawColor(Color.BLACK);
            // 锁定画布后再读取快照，等待画布的时间不会继续拉长位置显示延迟。
            Frame<RenderState> frame = latestFrame;
            if (frame != null && frame.playfield == playfield) {
                drawGame(canvas, frame.playfield, frame.state);
            }
        } finally {
            holder.unlockCanvasAndPost(canvas);
        }
    }

    /** 暂停逻辑更新，保留游戏画面的绘制。 */
    public final void setPaused(boolean paused) {
        if (paused != isPaused()) {
            resumedAtMs = paused ? PAUSED : SystemClock.uptimeMillis();
        }
    }

    protected final boolean isPaused() {
        return resumedAtMs == PAUSED;
    }

    protected abstract void onPlayfieldChanged(Playfield previous, Playfield current);

    protected abstract void updateGame(Playfield frame);

    /** 在逻辑线程上获取发布后不再修改的绘制数据。 */
    protected abstract RenderState captureRenderState();

    protected abstract void drawGame(Canvas canvas, Playfield frame, RenderState state);

    protected final void drawSprite(Canvas c, Bitmap image, float x, float y,
                                    float width, float height) {
        float halfW = width / 2f;
        float halfH = height / 2f;
        spriteBounds.set(x - halfW, y - halfH, x + halfW, y + halfH);
        c.drawBitmap(image, null, spriteBounds, paint);
    }
}
