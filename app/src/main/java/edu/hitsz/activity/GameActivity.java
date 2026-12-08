package edu.hitsz.activity;

import android.app.Activity;
import android.content.Intent;
import android.graphics.Insets;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.view.View;
import android.view.WindowInsets;
import android.view.WindowInsetsController;
import android.widget.Button;
import android.widget.EditText;
import android.widget.FrameLayout;
import android.widget.ImageButton;
import android.widget.TextView;
import android.widget.Toast;

import java.util.UUID;

import edu.hitsz.R;
import edu.hitsz.music.GameAudioSettings;
import edu.hitsz.music.MyMediaPlayer;
import edu.hitsz.music.MySoundPool;
import edu.hitsz.network.match.MatchClient;
import edu.hitsz.rank.Rank;
import edu.hitsz.rank.dao.RankDao;
import edu.hitsz.rank.dao.RankStore;
import edu.hitsz.game.AircraftGame;
import edu.hitsz.game.Difficulty;

public class GameActivity extends Activity implements AircraftGame.GameEvents, MatchClient.Listener {
    static final String EXTRA_MATCH_URL = "match_url";
    static final String EXTRA_MATCH_NAME = "match_name";

    private final Handler mainHandler = new Handler(Looper.getMainLooper());
    private final String rankId = UUID.randomUUID().toString();
    private MyMediaPlayer music;
    private MySoundPool effects;
    private AircraftGame game;
    private ImageButton audioButton;
    private ImageButton pauseButton;
    private View pauseMessage;
    private boolean visible;
    private boolean audioEnabled;
    private boolean paused;
    private Integer finalScore;
    private Difficulty difficulty;
    private GameDialog resultDialog;
    private GameDialog saveDialog;
    private long finishedAt;
    private String savedPlayerName;
    private String matchUrl;
    private MatchClient matchClient;
    private GameDialog matchDialog;
    private TextView opponentScoreView;
    private String opponentName;
    private int matchEndTitle;
    private String matchEndMessage;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        getWindow().setDecorFitsSystemWindows(false);
        setContentView(R.layout.activity_game);
        View root = findViewById(R.id.game_root);
        FrameLayout gameContainer = findViewById(R.id.game_surface_container);
        difficulty = Difficulty.fromKey(getIntent().getStringExtra(Difficulty.EXTRA));
        matchUrl = getIntent().getStringExtra(EXTRA_MATCH_URL);
        String mode = difficulty.key;
        audioEnabled = GameAudioSettings.isEnabled(this);
        music = new MyMediaPlayer(this, difficulty);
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
        opponentScoreView = findViewById(R.id.game_opponent_score);
        if (matchUrl != null) pauseButton.setVisibility(View.GONE);
        audioButton.setOnClickListener(view -> {
            audioEnabled = !audioEnabled;
            GameAudioSettings.setEnabled(this, audioEnabled);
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
        if (matchUrl != null) {
            if (matchEndTitle != 0) showMatchEnd();
            else if (matchClient == null) startMatching();
        } else if (savedPlayerName != null) {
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
        if (finalScore != null || matchEndTitle != 0) {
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
        return visible && !paused && finalScore == null
                && (matchUrl == null || opponentName != null && matchEndTitle == 0);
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
        if (matchClient != null && !isFinishing()) {
            endMatch(R.string.match_interrupted, getString(R.string.match_left_in_background));
        } else {
            closeMatch();
            updatePlayback();
        }
        super.onStop();
    }

    @Override
    protected void onDestroy() {
        closeMatch();
        dismissMatchDialog();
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
    public void onScoreChanged(int score) {
        if (matchUrl == null) return;
        mainHandler.post(() -> {
            if (matchClient != null && finalScore == null) matchClient.sendScore(score);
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
            if (matchUrl == null) {
                showResult();
            } else if (matchClient != null) {
                matchClient.sendDeath(score);
                if (matchClient != null) {
                    if (audioEnabled && effects != null) effects.playGameOver();
                    showMatchStatus(R.string.match_wait_result,
                            getString(R.string.match_wait_result_message, score), R.string.match_leave);
                }
            }
        });
    }

    private void startMatching() {
        showMatchStatus(R.string.match_wait_title,
                getString(R.string.match_connecting), R.string.match_cancel);
        matchClient = new MatchClient(this);
        matchClient.join(matchUrl, getIntent().getStringExtra(EXTRA_MATCH_NAME), difficulty.key);
    }

    @Override
    public void onWaiting() {
        if (matchDialog != null) matchDialog.setMessage(getString(R.string.match_waiting));
    }

    @Override
    public void onMatchStarted(String name) {
        if (isFinishing()) return;
        opponentName = name;
        dismissMatchDialog();
        onOpponentScore(0);
        applyImmersiveMode();
        updatePlayback();
    }

    @Override
    public void onOpponentScore(int score) {
        opponentScoreView.setText(getString(R.string.match_opponent_score, opponentName, score));
        opponentScoreView.setVisibility(View.VISIBLE);
    }

    @Override
    public void onMatchResult(int score, int opponentScore, MatchClient.Outcome outcome) {
        finalScore = score;
        onOpponentScore(opponentScore);
        int title;
        switch (outcome) {
            case WIN: title = R.string.match_win; break;
            case LOSS: title = R.string.match_loss; break;
            default: title = R.string.match_draw; break;
        }
        endMatch(title, getString(R.string.match_result_scores, score, opponentName, opponentScore));
    }

    @Override
    public void onMatchDisconnected(boolean opponentLeft) {
        int message = opponentLeft ? R.string.match_opponent_left : opponentName == null
                ? R.string.match_connection_failed : R.string.match_connection_lost;
        endMatch(R.string.match_interrupted, getString(message));
    }

    private void showMatchStatus(int title, String message, int cancelLabel) {
        dismissMatchDialog();
        matchDialog = new GameDialog(this, title, cancelLabel, R.string.match_join);
        matchDialog.primary.setVisibility(View.GONE);
        matchDialog.secondary.setOnClickListener(view -> finish());
        matchDialog.setOnCancelListener(dialog -> finish());
        matchDialog.setMessage(message);
        matchDialog.show();
        if (title == R.string.match_wait_result && matchDialog.getWindow() != null) {
            matchDialog.getWindow().setDimAmount(.25f);
        }
    }

    private void endMatch(int title, String message) {
        closeMatch();
        dismissMatchDialog();
        matchEndTitle = title;
        matchEndMessage = message;
        applyImmersiveMode();
        updatePlayback();
        showMatchEnd();
    }

    private void showMatchEnd() {
        if (!visible || isFinishing() || matchDialog != null) return;
        matchDialog = new GameDialog(this, matchEndTitle, R.string.match_back, R.string.match_retry);
        matchDialog.setMessage(matchEndMessage);
        matchDialog.secondary.setOnClickListener(view -> finish());
        matchDialog.primary.setOnClickListener(view -> recreate());
        matchDialog.setOnCancelListener(dialog -> finish());
        matchDialog.show();
    }

    private void closeMatch() {
        if (matchClient == null) return;
        matchClient.close();
        matchClient = null;
    }

    private void dismissMatchDialog() {
        if (matchDialog == null) return;
        matchDialog.dismiss();
        matchDialog = null;
    }

    private void showResult() {
        if (!visible || isFinishing() || resultDialog != null) return;
        if (audioEnabled && effects != null) effects.playGameOver();
        resultDialog = GameDialog.forResult(this, view -> {
            resultDialog.dismiss();
            recreate();
        });
        resultDialog.setMessage(getString(R.string.game_over_score, finalScore));
        resultDialog.secondary.setOnClickListener(view ->
                navigateUpTo(new Intent(this, MainActivity.class)));
        resultDialog.primary.setOnClickListener(view -> showSaveScoreDialog());
        resultDialog.setCancelable(false);
        resultDialog.show();
    }

    private void showSaveScoreDialog() {
        if (saveDialog != null) return;
        GameDialog dialog = new GameDialog(this, R.string.rank_save_result,
                R.string.dialog_cancel, R.string.rank_save);
        EditText nameInput = dialog.showPlayerNameInput();
        saveDialog = dialog;
        dialog.setOnDismissListener(ignored -> saveDialog = null);
        dialog.primary.setOnClickListener(view -> saveScore(nameInput, dialog));
        dialog.show();
    }

    private void saveScore(EditText nameInput, GameDialog dialog) {
        String name = nameInput.getText().toString().trim();
        if (name.isEmpty()) {
            nameInput.setError(getString(R.string.rank_name_required));
            return;
        }
        Rank record = new Rank(rankId, name, finalScore, finishedAt, difficulty);
        RankDao dao = RankStore.get(this);
        Button save = dialog.primary;
        Button cancel = dialog.secondary;
        save.setEnabled(false);
        cancel.setEnabled(false);
        nameInput.setEnabled(false);
        dialog.setCancelable(false);

        RankStore.execute(() -> {
            try {
                boolean newBest = dao.saveBest(record);
                runOnUiThread(() -> {
                    if (isFinishing() || isDestroyed()) return;
                    savedPlayerName = name;
                    if (visible) {
                        if (!newBest) {
                            Toast.makeText(this, R.string.rank_best_unchanged, Toast.LENGTH_SHORT).show();
                        }
                        openRanking();
                    }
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
        startActivity(new Intent(this, RankActivity.class)
                .putExtra(Difficulty.EXTRA, difficulty.key)
                .putExtra(RankActivity.EXTRA_PLAYER_NAME, savedPlayerName));
        finish();
    }
}
