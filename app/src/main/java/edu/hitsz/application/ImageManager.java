package edu.hitsz.application;

import android.content.res.Resources;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;

import edu.hitsz.R;

public final class ImageManager {
    public static Bitmap EASY_BACKGROUND_IMAGE;
    public static Bitmap HERO_IMAGE;

    private ImageManager() {}

    public static synchronized void init(Resources res) {
        if (HERO_IMAGE != null) return;
        EASY_BACKGROUND_IMAGE = decode(res, R.drawable.bg2);
        HERO_IMAGE = decode(res, R.drawable.my_hero);
    }

    private static Bitmap decode(Resources res, int id) {
        Bitmap image = BitmapFactory.decodeResource(res, id);
        if (image == null) {
            throw new IllegalStateException(res.getResourceName(id));
        }
        return image;
    }
}
