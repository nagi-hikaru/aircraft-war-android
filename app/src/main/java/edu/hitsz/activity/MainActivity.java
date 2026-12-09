package edu.hitsz.activity;

import android.app.Activity;
import android.content.Intent;
import android.graphics.Insets;
import android.os.Bundle;
import android.text.InputFilter;
import android.view.Gravity;
import android.view.View;
import android.view.WindowInsets;
import android.widget.EditText;
import android.widget.FrameLayout;
import android.widget.ImageButton;
import android.widget.ImageView;

import edu.hitsz.R;
import edu.hitsz.music.GameAudioSettings;
import edu.hitsz.utils.PlayerSettings;

public class MainActivity extends Activity {
    private ImageButton audioButton;
    private GameDialog menuDialog;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        getWindow().setDecorFitsSystemWindows(false);
        setContentView(R.layout.activity_main);

        View menu = findViewById(R.id.menu_root);
        menu.setOnApplyWindowInsetsListener((view, insets) -> {
            Insets bars = insets.getInsets(
                    WindowInsets.Type.systemBars() | WindowInsets.Type.displayCutout());
            view.setPadding(bars.left, bars.top, bars.right, bars.bottom);
            return WindowInsets.CONSUMED;
        });

        FrameLayout artFrame = findViewById(R.id.home_art_frame);
        ImageView artwork = findViewById(R.id.home_art);
        int artWidth = artwork.getDrawable().getIntrinsicWidth();
        int artHeight = artwork.getDrawable().getIntrinsicHeight();
        artFrame.addOnLayoutChangeListener((view, left, top, right, bottom,
                oldLeft, oldTop, oldRight, oldBottom) -> {
            int width = right - left;
            int height = bottom - top;
            if (width <= 0 || height <= 0) return;
            boolean portrait = height >= width;
            artwork.setScaleType(portrait ? ImageView.ScaleType.FIT_XY : ImageView.ScaleType.FIT_CENTER);
            float scale = Math.min(width / (float) artWidth, height / (float) artHeight);
            float drawnWidth = portrait ? width : artWidth * scale;
            float drawnHeight = portrait ? height : artHeight * scale;
            float x = (width - drawnWidth) / 2f;
            float y = (height - drawnHeight) / 2f;
            // Bounds are normalized to the control artwork in the supplied image.
            placeControl(R.id.button_home_settings, x, y, drawnWidth, drawnHeight,
                    .021f, .012f, .119f, .060f);
            placeControl(R.id.button_home_audio, x, y, drawnWidth, drawnHeight,
                    .883f, .012f, .977f, .060f);
            placeControl(R.id.button_start, x, y, drawnWidth, drawnHeight,
                    .113f, .394f, .887f, .503f);
            placeControl(R.id.button_rank, x, y, drawnWidth, drawnHeight,
                    .153f, .511f, .850f, .610f);
        });

        findViewById(R.id.button_home_settings).setOnClickListener(view -> showPlayerSettings());
        audioButton = findViewById(R.id.button_home_audio);
        audioButton.setOnClickListener(view -> {
            GameAudioSettings.setEnabled(this, !GameAudioSettings.isEnabled(this));
            refreshAudioButton();
        });
        findViewById(R.id.button_start).setOnClickListener(view -> startGame());
        findViewById(R.id.button_rank).setOnClickListener(view ->
                startActivity(new Intent(this, RankActivity.class)));
    }

    @Override
    protected void onResume() {
        super.onResume();
        refreshAudioButton();
    }

    @Override
    protected void onDestroy() {
        if (menuDialog != null) menuDialog.dismiss();
        super.onDestroy();
    }

    private void startGame() {
        if (!PlayerSettings.getName(this).isEmpty()) {
            startActivity(new Intent(this, GameModeActivity.class));
            return;
        }

        GameDialog dialog = new GameDialog(this, 0,
                R.string.dialog_cancel, R.string.player_open_settings);
        dialog.setMessage(getString(R.string.player_name_required));
        dialog.primary.setOnClickListener(view -> {
            dialog.dismiss();
            showPlayerSettings();
        });
        showMenuDialog(dialog);
    }

    private void showPlayerSettings() {
        GameDialog dialog = new GameDialog(this, R.string.home_settings,
                R.string.dialog_cancel, R.string.dialog_save);
        EditText input = dialog.showPlayerNameInput();
        input.setFilters(new InputFilter[]{new InputFilter.LengthFilter(24)});
        input.setText(PlayerSettings.getName(this));
        input.setSelection(input.length());
        dialog.primary.setOnClickListener(view -> {
            String name = input.getText().toString().trim();
            if (name.isEmpty()) {
                input.setError(getString(R.string.player_name_required));
                return;
            }
            PlayerSettings.setName(this, name);
            dialog.dismiss();
        });
        showMenuDialog(dialog);
    }

    private void showMenuDialog(GameDialog dialog) {
        menuDialog = dialog;
        dialog.setOnDismissListener(ignored -> {
            if (menuDialog == dialog) menuDialog = null;
        });
        dialog.show();
    }

    private void refreshAudioButton() {
        boolean enabled = GameAudioSettings.isEnabled(this);
        audioButton.setImageResource(enabled ? 0 : R.drawable.ic_home_sound_muted);
        audioButton.setContentDescription(getString(enabled ? R.string.game_mute : R.string.game_unmute));
    }

    private void placeControl(int id, float x, float y, float width, float height,
                              float left, float top, float right, float bottom) {
        View control = findViewById(id);
        FrameLayout.LayoutParams params = (FrameLayout.LayoutParams) control.getLayoutParams();
        int newWidth = Math.round(width * (right - left));
        int newHeight = Math.round(height * (bottom - top));
        int newLeft = Math.round(x + width * left);
        int newTop = Math.round(y + height * top);
        if (params.width == newWidth && params.height == newHeight
                && params.leftMargin == newLeft && params.topMargin == newTop) return;
        params.width = newWidth;
        params.height = newHeight;
        params.leftMargin = newLeft;
        params.topMargin = newTop;
        params.gravity = Gravity.TOP | Gravity.LEFT;
        control.setLayoutParams(params);
    }
}
