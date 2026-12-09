package edu.hitsz.activity;

import android.content.Context;
import android.graphics.Path;
import android.graphics.Region;
import android.util.AttributeSet;
import android.view.MotionEvent;
import android.widget.Button;

public final class ModeButton extends Button {
    private final Region touchOutline = new Region();
    private int artworkWidth;
    private int artworkHeight;

    public ModeButton(Context context, AttributeSet attrs) {
        super(context, attrs);
    }

    void setTouchOutline(Path outline, int width, int height) {
        artworkWidth = width;
        artworkHeight = height;
        touchOutline.setPath(outline, new Region(0, 0, width, height));
    }

    @Override
    public boolean onTouchEvent(MotionEvent event) {
        if (event.getActionMasked() == MotionEvent.ACTION_DOWN) {
            int x = (int) (event.getX() * artworkWidth / getWidth());
            int y = (int) (event.getY() * artworkHeight / getHeight());
            if (!touchOutline.contains(x, y)) return false;
        }
        return super.onTouchEvent(event);
    }
}
