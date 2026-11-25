package edu.hitsz.state.game;

import android.content.Context;
import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.graphics.RectF;

import edu.hitsz.application.ImageManager;

public class EasyGame extends BaseGame {
    public EasyGame(Context context) {
        super(context);
    }

    @Override
    protected void drawGame(Canvas canvas) {
        canvas.drawBitmap(ImageManager.EASY_BACKGROUND_IMAGE, null,
                new RectF(0, 0, WIDTH, HEIGHT), paint);
        Bitmap hero = ImageManager.HERO_IMAGE;
        drawSprite(canvas, hero, WIDTH / 2f, HEIGHT - hero.getHeight());
    }
}