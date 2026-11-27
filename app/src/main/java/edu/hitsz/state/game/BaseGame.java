package edu.hitsz.state.game;

import android.content.Context;
import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.Paint;
import android.graphics.RectF;
import android.util.Log;
import android.view.SurfaceHolder;
import android.view.SurfaceView;

import edu.hitsz.application.ImageManager;
import edu.hitsz.application.Main;

public abstract class BaseGame extends SurfaceView
        implements SurfaceHolder.Callback, Runnable {
    private static final String TAG = "AircraftWar";
    private static final int FRAME_MS = 40;
    protected static final int WIDTH = Main.WINDOW_WIDTH;
    protected static final int HEIGHT = Main.WINDOW_HEIGHT;

    protected final Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG
            | Paint.FILTER_BITMAP_FLAG);
    private volatile RectF viewport = new RectF();
    private volatile boolean running;
    private volatile boolean paused;
    private Thread gameThread;

    public BaseGame(Context context) {
        super(context);
        getHolder().addCallback(this);
    }

    @Override
    public void surfaceCreated(SurfaceHolder holder) {
        ImageManager.init(getResources());
        running = true;
        gameThread = new Thread(this, "aircraft-war-render");
        gameThread.start();
        Log.d(TAG, "render thread started");
    }

    @Override
    public void surfaceChanged(SurfaceHolder holder, int format, int w, int h) {
        float scale = Math.min(w / (float) WIDTH, h / (float) HEIGHT);
        float left = (w - WIDTH * scale) / 2;
        float top = (h - HEIGHT * scale) / 2;
        viewport = new RectF(left, top, left + WIDTH * scale,
                top + HEIGHT * scale);
    }

    @Override
    public void surfaceDestroyed(SurfaceHolder holder) {
        running = false;
        Thread thread = gameThread;
        if (thread == null) return;
        thread.interrupt();
        boolean interrupted = false;
        while (thread.isAlive()) {
            try {
                thread.join();
            } catch (InterruptedException e) {
                interrupted = true;
            }
        }
        gameThread = null;
        viewport = new RectF();
        Log.d(TAG, "render thread stopped");
        if (interrupted) Thread.currentThread().interrupt();
    }

    @Override
    public void run() {
        while (running) {
            long start = android.os.SystemClock.uptimeMillis();
            if (!paused) updateGame();
            renderFrame();
            long remaining = FRAME_MS - (android.os.SystemClock.uptimeMillis() - start);
            try {
                Thread.sleep(Math.max(1, remaining));
            } catch (InterruptedException e) {
                return;
            }
        }
    }

    private void renderFrame() {
        RectF area = viewport;
        if (area.isEmpty()) return;
        SurfaceHolder holder = getHolder();
        Canvas canvas = holder.lockCanvas();
        if (canvas == null) return;
        try {
            canvas.drawColor(Color.BLACK);
            canvas.clipRect(area);
            canvas.translate(area.left, area.top);
            canvas.scale(area.width() / WIDTH, area.height() / HEIGHT);
            drawGame(canvas);
        } finally {
            holder.unlockCanvasAndPost(canvas);
        }
    }

    public final void setPaused(boolean paused) {
        this.paused = paused;
    }

    protected final boolean isPaused() {
        return paused;
    }

    protected void updateGame() {}

    protected final RectF gameViewport() {
        return new RectF(viewport);
    }

    protected abstract void drawGame(Canvas canvas);

    protected final void drawSprite(Canvas c, Bitmap image, float x, float y) {
        float halfW = image.getWidth() / 2f;
        float halfH = image.getHeight() / 2f;
        c.drawBitmap(image, null, new RectF(x - halfW, y - halfH,
                x + halfW, y + halfH), paint);
    }
}