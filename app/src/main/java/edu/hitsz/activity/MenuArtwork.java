package edu.hitsz.activity;

import android.content.Context;
import android.content.res.ColorStateList;
import android.graphics.Bitmap;
import android.graphics.BitmapShader;
import android.graphics.Canvas;
import android.graphics.Matrix;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.Rect;
import android.graphics.Shader;
import android.graphics.drawable.BitmapDrawable;
import android.graphics.drawable.RippleDrawable;
import android.graphics.drawable.ShapeDrawable;
import android.graphics.drawable.shapes.PathShape;
import android.view.View;
import android.widget.ImageButton;

import edu.hitsz.R;
import edu.hitsz.music.GameAudioSettings;

final class MenuArtwork {
    private static final int[] CORNER_OUTLINE = {
            22, 2, 80, 2, 99, 23, 99, 72, 80, 94, 20, 94, 2, 72, 2, 23
    };

    private MenuArtwork() {}

    static void configureCornerButtons(View settings, ImageButton audio, Bitmap home) {
        setArtwork(settings, home, new Rect(21, 20, 112, 100), CORNER_OUTLINE);
        settings.setEnabled(false);
        setArtwork(audio, home, new Rect(831, 20, 919, 100), CORNER_OUTLINE);
        audio.setOnClickListener(view -> {
            Context context = view.getContext();
            GameAudioSettings.setEnabled(context, !GameAudioSettings.isEnabled(context));
            refreshAudioButton(audio);
        });
    }

    static void refreshAudioButton(ImageButton audio) {
        Context context = audio.getContext();
        boolean enabled = GameAudioSettings.isEnabled(context);
        audio.setImageResource(enabled ? 0 : R.drawable.ic_home_sound_muted);
        audio.setContentDescription(context.getString(enabled ? R.string.game_mute : R.string.game_unmute));
    }

    static void setArtwork(View button, Bitmap source, Rect region, int... points) {
        int width = region.width();
        int height = region.height();
        Path outline = new Path();
        outline.moveTo(points[0] * width / 100f, points[1] * height / 100f);
        for (int i = 2; i < points.length; i += 2) {
            outline.lineTo(points[i] * width / 100f, points[i + 1] * height / 100f);
        }
        outline.close();

        Bitmap artwork = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888);
        BitmapShader shader = new BitmapShader(source, Shader.TileMode.CLAMP, Shader.TileMode.CLAMP);
        Matrix offset = new Matrix();
        offset.setTranslate(-region.left, -region.top);
        shader.setLocalMatrix(offset);
        Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG | Paint.FILTER_BITMAP_FLAG);
        paint.setShader(shader);
        new Canvas(artwork).drawPath(outline, paint);

        ShapeDrawable mask = new ShapeDrawable(new PathShape(outline, width, height));
        button.setBackground(new BitmapDrawable(button.getResources(), artwork));
        button.setForeground(new RippleDrawable(ColorStateList.valueOf(0x50FFFFFF), null, mask));
    }

    static void setSprite(View button, Bitmap source, Rect region) {
        Bitmap sprite = Bitmap.createBitmap(source, region.left, region.top, region.width(), region.height());
        BitmapDrawable artwork = new BitmapDrawable(button.getResources(), sprite);
        button.setBackground(new RippleDrawable(ColorStateList.valueOf(0x55FFFFFF), artwork, null));
    }
}
