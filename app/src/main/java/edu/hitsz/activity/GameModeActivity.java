package edu.hitsz.activity;

import android.app.Activity;
import android.content.Intent;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.graphics.Insets;
import android.graphics.Rect;
import android.os.Bundle;
import android.view.View;
import android.view.WindowInsets;
import android.widget.FrameLayout;
import android.widget.ImageButton;
import android.widget.ImageView;

import edu.hitsz.R;

public class GameModeActivity extends Activity {
    private ImageButton audioButton;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        getWindow().setDecorFitsSystemWindows(false);
        setContentView(R.layout.activity_game_mode);

        findViewById(R.id.game_mode_content).setOnApplyWindowInsetsListener((view, insets) -> {
            Insets bars = insets.getInsets(
                    WindowInsets.Type.systemBars() | WindowInsets.Type.displayCutout());
            view.setPadding(bars.left, bars.top, bars.right, bars.bottom);
            return WindowInsets.CONSUMED;
        });

        ImageView backdrop = findViewById(R.id.game_mode_backdrop);
        View decorations = findViewById(R.id.game_mode_decorations);
        FrameLayout artFrame = findViewById(R.id.game_mode_art);
        Bitmap spriteSheet = BitmapFactory.decodeResource(getResources(), R.drawable.game_mode_buttons);
        View local = findViewById(R.id.button_mode_local);
        View online = findViewById(R.id.button_mode_online);
        MenuArtwork.setSprite(local, spriteSheet, new Rect(106, 0, 1796, 414));
        MenuArtwork.setSprite(online, spriteSheet, new Rect(106, 414, 1796, 827));

        View settingsButton = findViewById(R.id.button_mode_settings);
        audioButton = findViewById(R.id.button_mode_audio);
        Bitmap home = BitmapFactory.decodeResource(getResources(), R.drawable.home_arcade);
        MenuArtwork.configureCornerButtons(settingsButton, audioButton, home);
        float homeWidth = home.getWidth();
        float homeHeight = home.getHeight();

        View back = findViewById(R.id.button_mode_back);
        Bitmap difficulty = BitmapFactory.decodeResource(getResources(), R.drawable.difficulty_arcade);
        MenuArtwork.setArtwork(back, difficulty, new Rect(20, 1555, 203, 1645),
                10, 13, 89, 13, 99, 37, 99, 60, 89, 84, 10, 84, 1, 60, 1, 37);

        artFrame.addOnLayoutChangeListener((view, left, top, right, bottom,
                oldLeft, oldTop, oldRight, oldBottom) -> {
            int width = right - left;
            int height = bottom - top;
            if (width <= 0 || height <= 0) return;

            boolean portrait = height >= width;
            backdrop.setScaleType(portrait ? ImageView.ScaleType.FIT_XY : ImageView.ScaleType.FIT_CENTER);
            int artWidth = backdrop.getDrawable().getIntrinsicWidth();
            int artHeight = backdrop.getDrawable().getIntrinsicHeight();
            float scale = Math.min(width / (float) artWidth, height / (float) artHeight);
            float drawnWidth = portrait ? width : artWidth * scale;
            float drawnHeight = portrait ? height : artHeight * scale;
            float x = (width - drawnWidth) / 2f;
            float y = (height - drawnHeight) / 2f;

            place(decorations, x, y, drawnWidth, drawnHeight, 0f, 0f, 1f, 1f);
            place(settingsButton, x, y, drawnWidth, drawnHeight,
                    21f / homeWidth, 20f / homeHeight, 112f / homeWidth, 100f / homeHeight);
            place(audioButton, x, y, drawnWidth, drawnHeight,
                    831f / homeWidth, 20f / homeHeight, 919f / homeWidth, 100f / homeHeight);
            place(local, x, y, drawnWidth, drawnHeight, .035f, .362f, .925f, .492f);
            place(online, x, y, drawnWidth, drawnHeight, .075f, .509f, .965f, .639f);
            place(back, x, y, drawnWidth, drawnHeight, .021f, .930f, .216f, .984f);
        });
        findViewById(R.id.button_mode_local).setOnClickListener(view -> openDifficulty(false));
        findViewById(R.id.button_mode_online).setOnClickListener(view -> openDifficulty(true));
        findViewById(R.id.button_mode_back).setOnClickListener(view -> finish());
    }

    @Override
    protected void onResume() {
        super.onResume();
        MenuArtwork.refreshAudioButton(audioButton);
    }

    private void place(View view, float x, float y, float width, float height,
                       float left, float top, float right, float bottom) {
        FrameLayout.LayoutParams params = (FrameLayout.LayoutParams) view.getLayoutParams();
        int newLeft = Math.round(x + width * left);
        int newTop = Math.round(y + height * top);
        int newWidth = Math.round(x + width * right) - newLeft;
        int newHeight = Math.round(y + height * bottom) - newTop;
        if (params.leftMargin == newLeft && params.topMargin == newTop
                && params.width == newWidth && params.height == newHeight) return;
        params.leftMargin = newLeft;
        params.topMargin = newTop;
        params.width = newWidth;
        params.height = newHeight;
        view.setLayoutParams(params);
    }

    private void openDifficulty(boolean online) {
        startActivity(new Intent(this, DifficultyActivity.class)
                .putExtra(DifficultyActivity.EXTRA_ONLINE_MODE, online));
    }
}
