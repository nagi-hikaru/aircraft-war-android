package edu.hitsz.activity;

import android.app.Activity;
import android.app.AlertDialog;
import android.content.Intent;
import android.graphics.Insets;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.text.InputType;
import android.view.View;
import android.view.WindowInsets;
import android.view.WindowInsetsController;
import android.widget.Button;
import android.widget.EditText;
import android.widget.FrameLayout;
import android.widget.ImageButton;

import java.util.UUID;

import edu.hitsz.R;
import edu.hitsz.music.MyMediaPlayer;
import edu.hitsz.music.MySoundPool;
import edu.hitsz.rank.Rank;
import edu.hitsz.rank.dao.RankDao;
import edu.hitsz.rank.dao.RankStore;
import edu.hitsz.state.game.AircraftGame;

public class GameActivity extends Activity implements AircraftGame.GameEvents {
    private final Handler mainHandler = new Handler(Looper.getMainLooper());
    private final String rankId = UUID.randomUUID().toString();
    private MyMediaPlayer music;
    private MySoundPool effects;
    private AircraftGame game;
    private ImageButton audioButton;
    private ImageButton pauseButton;
    private View pauseMessage;
    private boolean visible;
    private boolean audioEnabled = true;
    private boolean paused;
    private Integer finalScore;
    private AlertDialog resultDialog;
    private AlertDialog saveDialog;
    private long finishedAt;
    private boolean scoreSaved;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        getWindow().setDecorFitsSystemWindows(false);
        setContentView(R.layout.activity_game);
        View root = findViewById(R.id.game_root);
        FrameLayout gameContainer = findViewById(R.id.game_surface_container);
        String mode = getIntent().getStringExtra("difficulty");
        if (!"medium".equals(mode) && !"hell".equals(mode)) {
            mode = "easy";
        }
        music = new MyMediaPlayer(this);
        effects = new MySoundPool(this);
        game = new AircraftGame(this, mode, this);
        game.setPaused(true);
        gameContainer.addView(game, new FrameLayout.LayoutParams(
                FrameLayout.LayoutParams.MATCH_PARENT,
                FrameLayout.LayoutParams.MATCH_PARENT));
        root.setOnApplyWindowInsetsListener((v, insets) -> {
            Insets bars = insets.getInsets(
                    WindowInsets.Type.systemBars() | WindowInsets.Type.displayCutout());
            v.setPadding(bars.left, bars.top, bars.right, bars.bottom);
            Insets gestures = insets.getInsetsIgnoringVisibility(WindowInsets.Type.systemGestures());
            game.setEdgeGestureInsets(Math.max(0, gestures.left - bars.left),
                    Math.max(0, gestures.right - bars.right));
            return WindowInsets.CONSUMED;
        });
        audioButton = findViewById(R.id.button_game_audio);
        pauseButton = findViewById(R.id.button_game_pause);
        pauseMessage = findViewById(R.id.game_paused_message);
        audioButton.setOnClickListener(view -> {
            audioEnabled = !audioEnabled;
            updateControls();
            updatePlayback();
        });
        pauseButton.setOnClickListener(view -> {
            if (finalScore != null) return;
            paused = !paused;
            updateControls();
            updatePlayback();
        });
        updateControls();
    }

    @Override
    protected void onStart() {
        super.onStart();
        visible = true;
        applyImmersiveMode();
        if (scoreSaved) {
            openRanking();
        } else if (finalScore != null) {
            showResult();
        } else {
            updatePlayback();
        }
    }

    @Override
    public void onWindowFocusChanged(boolean hasFocus) {
        super.onWindowFocusChanged(hasFocus);
        if (hasFocus && visible) applyImmersiveMode();
    }

    private void applyImmersiveMode() {
        WindowInsetsController controller = getWindow().getInsetsController();
        if (controller == null) return;
        if (finalScore != null) {
            controller.show(WindowInsets.Type.systemBars());
        } else {
            controller.setSystemBarsBehavior(
                    WindowInsetsController.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE);
            controller.hide(WindowInsets.Type.systemBars());
        }
    }

    private void updateControls() {
        audioButton.setImageResource(audioEnabled
                ? R.drawable.ic_game_volume_on : R.drawable.ic_game_volume_off);
        audioButton.setContentDescription(getString(audioEnabled
                ? R.string.game_mute : R.string.game_unmute));
        pauseButton.setImageResource(paused ? R.drawable.ic_game_play : R.drawable.ic_game_pause);
        pauseButton.setContentDescription(getString(paused ? R.string.game_resume : R.string.game_pause));
        pauseMessage.setVisibility(paused && finalScore == null ? View.VISIBLE : View.GONE);
    }

    private boolean canPlayGame() {
        return visible && !paused && finalScore == null;
    }

    private void updatePlayback() {
        boolean playing = canPlayGame();
        game.setPaused(!playing);
        game.updateEdgeGestureExclusion();
        if (audioEnabled && playing) {
            music.resume();
        } else {
            music.pause();
            effects.pause();
        }
    }

    @Override
    protected void onStop() {
        visible = false;
        updatePlayback();
        super.onStop();
    }

    @Override
    protected void onDestroy() {
        mainHandler.removeCallbacksAndMessages(null);
        if (music != null) {
            music.release();
            music = null;
        }
        if (effects != null) {
            effects.release();
            effects = null;
        }
        if (saveDialog != null) saveDialog.dismiss();
        if (resultDialog != null) resultDialog.dismiss();
        super.onDestroy();
    }

    @Override
    public void onBossChanged(boolean active) {
        mainHandler.post(() -> {
            if (music != null && finalScore == null) music.setBossActive(active);
        });
    }

    @Override
    public void onBulletHit() {
        mainHandler.post(() -> {
            if (audioEnabled && canPlayGame() && effects != null) effects.playHit();
        });
    }

    @Override
    public void onSupplyCollected(boolean bomb) {
        mainHandler.post(() -> {
            if (audioEnabled && canPlayGame() && effects != null) effects.playSupply(bomb);
        });
    }

    @Override
    public void onGameOver(int score) {
        mainHandler.post(() -> {
            if (isFinishing() || isDestroyed() || finalScore != null) return;
            finalScore = score;
            finishedAt = System.currentTimeMillis();
            applyImmersiveMode();
            updateControls();
            updatePlayback();
            showResult();
        });
    }

    private void showResult() {
        if (!visible || isFinishing() || resultDialog != null) return;
        if (audioEnabled && effects != null) effects.playGameOver();
        resultDialog = new AlertDialog.Builder(this)
                .setTitle(R.string.game_over_title)
                .setMessage(getString(R.string.game_over_score, finalScore))
                .setPositiveButton(R.string.return_to_menu, (dialog, which) ->
                        navigateUpTo(new Intent(this, MainActivity.class)))
                .setNeutralButton(R.string.rank_save_result, null)
                .setCancelable(false)
                .show();
        resultDialog.getButton(AlertDialog.BUTTON_NEUTRAL)
                .setOnClickListener(view -> showSaveScoreDialog());
    }

    private void showSaveScoreDialog() {
        if (saveDialog != null) return;
        EditText nameInput = new EditText(this);
        nameInput.setHint(R.string.rank_player_name);
        nameInput.setSingleLine(true);
        nameInput.setInputType(InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_VARIATION_PERSON_NAME);

        FrameLayout container = new FrameLayout(this);
        int padding = Math.round(24 * getResources().getDisplayMetrics().density);
        container.setPadding(padding, 0, padding, 0);
        container.addView(nameInput, new FrameLayout.LayoutParams(
                FrameLayout.LayoutParams.MATCH_PARENT, FrameLayout.LayoutParams.WRAP_CONTENT));

        AlertDialog dialog = new AlertDialog.Builder(this)
                .setTitle(R.string.rank_save_result)
                .setView(container)
                .setPositiveButton(R.string.rank_save, null)
                .setNegativeButton(android.R.string.cancel, null)
                .create();
        saveDialog = dialog;
        dialog.setOnDismissListener(ignored -> saveDialog = null);
        dialog.show();
        dialog.setCanceledOnTouchOutside(false);
        dialog.getButton(AlertDialog.BUTTON_POSITIVE)
                .setOnClickListener(view -> saveScore(nameInput, dialog));
    }

    private void saveScore(EditText nameInput, AlertDialog dialog) {
        String name = nameInput.getText().toString().trim();
        if (name.isEmpty()) {
            nameInput.setError(getString(R.string.rank_name_required));
            return;
        }
        Rank record = new Rank(rankId, name, finalScore, finishedAt);
        RankDao dao = RankStore.get(this);
        Button save = dialog.getButton(AlertDialog.BUTTON_POSITIVE);
        Button cancel = dialog.getButton(AlertDialog.BUTTON_NEGATIVE);
        save.setEnabled(false);
        cancel.setEnabled(false);
        nameInput.setEnabled(false);
        dialog.setCancelable(false);

        RankStore.execute(() -> {
            try {
                dao.insert(record);
                runOnUiThread(() -> {
                    if (isFinishing() || isDestroyed()) return;
                    scoreSaved = true;
                    if (visible) openRanking();
                });
            } catch (RuntimeException error) {
                runOnUiThread(() -> {
                    if (isFinishing() || isDestroyed()) return;
                    save.setEnabled(true);
                    cancel.setEnabled(true);
                    nameInput.setEnabled(true);
                    dialog.setCancelable(true);
                    nameInput.setError(getString(R.string.rank_save_failed));
                });
            }
        });
    }

    private void openRanking() {
        startActivity(new Intent(this, RankActivity.class));
        finish();
    }
}