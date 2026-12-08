package edu.hitsz.activity;

import android.app.Activity;
import android.content.Intent;
import android.content.SharedPreferences;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.graphics.Insets;
import android.graphics.Rect;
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
import edu.hitsz.game.Difficulty;
import edu.hitsz.music.GameAudioSettings;
import edu.hitsz.network.match.MatchClient;

import static edu.hitsz.activity.MenuArtwork.setArtwork;

public class DifficultyActivity extends Activity {
    static final String EXTRA_ONLINE_MODE = "online_mode";
    private static final int REQUEST_ONLINE_MATCH = 1;
    private static final String PLAYER_NAME = "player_name";
    private static final String SERVER_URL = "server_url";
    private static final int[] DIFFICULTY_OUTLINE = {
            0, 48, 9, 1, 23, 1, 25, 7, 92, 7, 100, 48, 92, 99, 9, 99
    };
    private static final int[] CORNER_OUTLINE = {
            22, 2, 80, 2, 99, 23, 99, 72, 80, 94, 20, 94, 2, 72, 2, 23
    };
    private ImageButton audioButton;
    private GameDialog joinDialog;
    private GameDialog matchDialog;
    private MatchClient waitingMatch;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        getWindow().setDecorFitsSystemWindows(false);
        setContentView(R.layout.activity_difficulty);

        View menu = findViewById(R.id.difficulty_root);
        menu.setOnApplyWindowInsetsListener((view, insets) -> {
            Insets bars = insets.getInsets(
                    WindowInsets.Type.systemBars() | WindowInsets.Type.displayCutout());
            view.setPadding(bars.left, bars.top, bars.right, bars.bottom);
            return WindowInsets.CONSUMED;
        });

        FrameLayout artFrame = findViewById(R.id.difficulty_art_frame);
        ImageView artwork = findViewById(R.id.difficulty_art);
        Bitmap home = BitmapFactory.decodeResource(getResources(), R.drawable.home_arcade);
        Bitmap difficulty = BitmapFactory.decodeResource(getResources(), R.drawable.difficulty_arcade);
        int homeWidth = home.getWidth();
        int homeHeight = home.getHeight();

        View settingsButton = findViewById(R.id.button_difficulty_settings);
        setArtwork(settingsButton, home, new Rect(21, 20, 112, 100), CORNER_OUTLINE);
        settingsButton.setEnabled(false);
        audioButton = findViewById(R.id.button_difficulty_audio);
        setArtwork(audioButton, home, new Rect(831, 20, 919, 100), CORNER_OUTLINE);
        audioButton.setOnClickListener(view -> {
            GameAudioSettings.setEnabled(this, !GameAudioSettings.isEnabled(this));
            refreshAudioButton();
        });
        setArtwork(findViewById(R.id.button_easy), difficulty,
                new Rect(91, 510, 855, 701), DIFFICULTY_OUTLINE);
        setArtwork(findViewById(R.id.button_medium), difficulty,
                new Rect(91, 732, 855, 924), DIFFICULTY_OUTLINE);
        setArtwork(findViewById(R.id.button_hell), difficulty,
                new Rect(90, 952, 856, 1148), DIFFICULTY_OUTLINE);
        setArtwork(findViewById(R.id.button_difficulty_back), difficulty,
                new Rect(20, 1555, 203, 1645),
                10, 13, 89, 13, 99, 37, 99, 60, 89, 84, 10, 84, 1, 60, 1, 37);

        artFrame.addOnLayoutChangeListener((view, left, top, right, bottom,
                oldLeft, oldTop, oldRight, oldBottom) -> {
            int width = right - left;
            int height = bottom - top;
            if (width <= 0 || height <= 0) return;

            boolean portrait = height >= width;
            artwork.setScaleType(portrait ? ImageView.ScaleType.FIT_XY : ImageView.ScaleType.FIT_CENTER);
            int backdropWidth = artwork.getDrawable().getIntrinsicWidth();
            int backdropHeight = artwork.getDrawable().getIntrinsicHeight();
            float scale = Math.min(width / (float) backdropWidth, height / (float) backdropHeight);
            float drawnWidth = portrait ? width : backdropWidth * scale;
            float drawnHeight = portrait ? height : backdropHeight * scale;
            float x = (width - drawnWidth) / 2f;
            float y = (height - drawnHeight) / 2f;
            float scaleX = drawnWidth / homeWidth;
            float scaleY = drawnHeight / homeHeight;

            placeButton(R.id.button_difficulty_settings, x, y, scaleX, scaleY, 21, 20, 112, 100);
            placeButton(R.id.button_difficulty_audio, x, y, scaleX, scaleY, 831, 20, 919, 100);
            placeButton(R.id.button_easy, x, y, scaleX, scaleY, 91, 538, 855, 702);
            placeButton(R.id.button_medium, x, y, scaleX, scaleY, 91, 719, 855, 883);
            placeButton(R.id.button_hell, x, y, scaleX, scaleY, 90, 900, 856, 1064);
            placeButton(R.id.button_difficulty_back, x, y, scaleX, scaleY, 20, 1555, 203, 1645);
        });

        findViewById(R.id.button_easy).setOnClickListener(view -> startGame(Difficulty.EASY));
        findViewById(R.id.button_medium).setOnClickListener(view -> startGame(Difficulty.MEDIUM));
        findViewById(R.id.button_hell).setOnClickListener(view -> startGame(Difficulty.HELL));
        findViewById(R.id.button_difficulty_back).setOnClickListener(view -> finish());
    }

    @Override
    protected void onResume() {
        super.onResume();
        refreshAudioButton();
    }

    @Override
    protected void onStop() {
        cancelMatching();
        super.onStop();
    }

    @Override
    protected void onDestroy() {
        if (joinDialog != null) joinDialog.dismiss();
        super.onDestroy();
    }

    private void refreshAudioButton() {
        boolean enabled = GameAudioSettings.isEnabled(this);
        audioButton.setImageResource(enabled ? 0 : R.drawable.ic_home_sound_muted);
        audioButton.setContentDescription(getString(enabled ? R.string.game_mute : R.string.game_unmute));
    }

    private void placeButton(int id, float x, float y, float scaleX, float scaleY,
                             int left, int top, int right, int bottom) {
        View button = findViewById(id);
        FrameLayout.LayoutParams params = (FrameLayout.LayoutParams) button.getLayoutParams();
        int newLeft = Math.round(x + left * scaleX);
        int newTop = Math.round(y + top * scaleY);
        int newWidth = Math.round(x + right * scaleX) - newLeft;
        int newHeight = Math.round(y + bottom * scaleY) - newTop;
        if (params.width == newWidth && params.height == newHeight
                && params.leftMargin == newLeft && params.topMargin == newTop) return;
        params.width = newWidth;
        params.height = newHeight;
        params.leftMargin = newLeft;
        params.topMargin = newTop;
        params.gravity = Gravity.TOP | Gravity.LEFT;
        button.setLayoutParams(params);
    }

    private void startGame(Difficulty difficulty) {
        if (getIntent().getBooleanExtra(EXTRA_ONLINE_MODE, false)) {
            showJoinDialog(difficulty);
        } else {
            startActivity(new Intent(this, GameActivity.class).putExtra(Difficulty.EXTRA, difficulty.key));
        }
    }

    private void showJoinDialog(Difficulty difficulty) {
        if (joinDialog != null) return;
        SharedPreferences preferences = getSharedPreferences("match", MODE_PRIVATE);
        GameDialog dialog = new GameDialog(this, R.string.match_wait_title,
                R.string.dialog_cancel, R.string.match_join);
        joinDialog = dialog;
        dialog.setOnDismissListener(ignored -> joinDialog = null);
        EditText name = dialog.showPlayerNameInput();
        name.setFilters(new InputFilter[]{new InputFilter.LengthFilter(24)});
        name.setText(preferences.getString(PLAYER_NAME, ""));
        EditText address = dialog.showServerUrlInput();
        address.setText(preferences.getString(SERVER_URL, getString(R.string.match_default_url)));
        dialog.primary.setOnClickListener(view -> {
            String playerName = name.getText().toString().trim();
            String url = address.getText().toString().trim();
            if (playerName.isEmpty()) {
                name.setError(getString(R.string.rank_name_required));
                return;
            }
            if (!MatchClient.isValidUrl(url)) {
                address.setError(getString(R.string.match_url_invalid));
                return;
            }
            preferences.edit().putString(PLAYER_NAME, playerName).putString(SERVER_URL, url).apply();
            dialog.dismiss();
            startMatching(difficulty, playerName, url);
        });
        dialog.show();
    }

    @Override
    protected void onActivityResult(int requestCode, int resultCode, Intent data) {
        super.onActivityResult(requestCode, resultCode, data);
        if (requestCode != REQUEST_ONLINE_MATCH || resultCode != RESULT_OK || data == null) return;

        Difficulty difficulty = Difficulty.fromKey(data.getStringExtra(Difficulty.EXTRA));
        SharedPreferences preferences = getSharedPreferences("match", MODE_PRIVATE);
        String name = preferences.getString(PLAYER_NAME, "");
        String url = preferences.getString(SERVER_URL, getString(R.string.match_default_url));
        if (name.isEmpty() || !MatchClient.isValidUrl(url)) showJoinDialog(difficulty);
        else startMatching(difficulty, name, url);
    }

    private void startMatching(Difficulty difficulty, String name, String url) {
        GameDialog dialog = GameDialog.forStatus(this, R.string.match_wait_title, R.string.match_cancel);
        matchDialog = dialog;
        dialog.setMessage(getString(R.string.match_connecting));
        dialog.primary.setOnClickListener(view -> cancelMatching());
        dialog.setOnCancelListener(ignored -> cancelMatching());
        dialog.show();
        if (dialog.getWindow() != null) dialog.getWindow().setDimAmount(.36f);

        waitingMatch = new MatchClient(new MatchClient.Listener() {
            @Override
            public void onWaiting() {
                dialog.setMessage(getString(R.string.match_waiting));
            }

            @Override
            public void onMatchStarted(String opponentName) {
                String token = waitingMatch.prepareHandoff();
                waitingMatch = null;
                dismissMatchDialog();
                startActivityForResult(new Intent(DifficultyActivity.this, GameActivity.class)
                        .putExtra(Difficulty.EXTRA, difficulty.key)
                        .putExtra(GameActivity.EXTRA_MATCH_TOKEN, token), REQUEST_ONLINE_MATCH);
            }

            @Override
            public void onMatchDisconnected(boolean opponentLeft) {
                cancelMatching();
                showMatchError(difficulty, name, url);
            }
        });
        waitingMatch.join(url, name, difficulty.key);
    }

    private void showMatchError(Difficulty difficulty, String name, String url) {
        GameDialog dialog = new GameDialog(this, R.string.match_interrupted,
                R.string.dialog_cancel, R.string.match_retry);
        matchDialog = dialog;
        dialog.setMessage(getString(R.string.match_connection_failed));
        dialog.setOnDismissListener(ignored -> {
            if (matchDialog == dialog) matchDialog = null;
        });
        dialog.primary.setOnClickListener(view -> {
            dismissMatchDialog();
            startMatching(difficulty, name, url);
        });
        dialog.show();
    }

    private void cancelMatching() {
        if (waitingMatch != null) {
            waitingMatch.close();
            waitingMatch = null;
        }
        dismissMatchDialog();
    }

    private void dismissMatchDialog() {
        if (matchDialog == null) return;
        matchDialog.dismiss();
        matchDialog = null;
    }
}
