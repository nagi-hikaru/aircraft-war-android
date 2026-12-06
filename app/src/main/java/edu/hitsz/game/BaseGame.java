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

import edu.hitsz.Image.ImageManager;

public abstract class BaseGame extends SurfaceView
        implements SurfaceHolder.Callback, Runnable {
    private static final String TAG = "AircraftWar";
    private static final int FRAME_MS = 40;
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
            // Keep the original proportions for art and movement on tall and wide surfaces.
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
        ImageManager.init(getResources());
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
