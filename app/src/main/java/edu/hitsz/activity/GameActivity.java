package edu.hitsz.activity;

import android.app.Activity;
import android.content.Intent;
import android.graphics.Insets;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.os.SystemClock;
import android.view.View;
import android.view.WindowInsets;
import android.view.WindowInsetsController;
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
import edu.hitsz.network.rank.CloudRankClient;
import edu.hitsz.rank.Rank;
import edu.hitsz.rank.dao.RankDao;
import edu.hitsz.rank.dao.RankStore;
import edu.hitsz.game.AircraftGame;
import edu.hitsz.game.Difficulty;
import edu.hitsz.utils.PlayerSettings;

/** 管理一局游戏的页面生命周期、音频、联机事件和结算操作。 */
public class GameActivity extends Activity implements AircraftGame.GameEvents, MatchClient.Listener {
    static final int RESULT_RETURN_LOBBY = RESULT_FIRST_USER;
    static final int RESULT_REMATCH = RESULT_FIRST_USER + 1;
    static final String EXTRA_FRIEND_MATCH = "friend_match";
    static final String EXTRA_MATCH_TOKEN = "match_token";
    private static final long COUNTDOWN_SECONDS = 3;
    private static final long SECOND_MS = 1000;

    private final Handler mainHandler = new Handler(Looper.getMainLooper());
    private final Runnable countdownTick = this::showCountdownTick;
    private final String rankId = UUID.randomUUID().toString();
    private MyMediaPlayer music;
    private MySoundPool effects;
    private AircraftGame game;
    private ImageButton audioButton;
    private ImageButton pauseButton;
    private View pausePanel;
    private TextView countdownView;
    private long countdownEnd;
    private boolean gameStarted;
    private boolean visible;
    private boolean audioEnabled;
    private boolean paused;
    private Integer finalScore;
    private Difficulty difficulty;
    private GameDialog resultDialog;
    private String playerName;
    private long finishedAt;
    private String savedPlayerName;
    private boolean savedToCloud;
    private boolean online;
    private boolean friends;
    private MatchClient matchClient;
    private GameDialog matchDialog;
    private View opponentHud;
    private TextView opponentScoreView;
    private TextView opponentStatusView;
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
        playerName = PlayerSettings.getName(this);
        online = getIntent().hasExtra(EXTRA_MATCH_TOKEN);
        friends = getIntent().getBooleanExtra(EXTRA_FRIEND_MATCH, false);
        if (online) matchClient = MatchClient.takeHandoff(getIntent().getStringExtra(EXTRA_MATCH_TOKEN));
        audioEnabled = GameAudioSettings.isEnabled(this);
        music = new MyMediaPlayer(this, difficulty);
        effects = new MySoundPool(this);
        game = new AircraftGame(this, difficulty, this);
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
        pausePanel = findViewById(R.id.game_pause_panel);
        findViewById(R.id.button_game_resume).setOnClickListener(view -> togglePause());
        findViewById(R.id.button_game_exit).setOnClickListener(view -> returnToMenu());
        countdownView = findViewById(R.id.game_countdown);
        opponentHud = findViewById(R.id.game_opponent_hud);
        opponentScoreView = findViewById(R.id.game_opponent_score);
        opponentStatusView = findViewById(R.id.game_opponent_status);
        if (online) pauseButton.setVisibility(View.GONE);
        audioButton.setOnClickListener(view -> {
            audioEnabled = !audioEnabled;
            GameAudioSettings.setEnabled(this, audioEnabled);
            updateControls();
            updatePlayback();
        });
        pauseButton.setOnClickListener(view -> togglePause());
        updateControls();
    }

    @Override
    protected void onStart() {
        super.onStart();
        visible = true;
        applyImmersiveMode();
        if (savedPlayerName != null) {
            openRanking();
        } else if (online) {
            if (matchEndTitle != 0) {
                showMatchEnd();
            } else if (matchClient != null) {
                matchClient.attachToMatch(this);
            } else {
                endMatch(R.string.match_interrupted, getString(R.string.match_connection_lost));
            }
        } else if (finalScore != null) {
            showResult();
        } else {
            startCountdownIfReady();
            updatePlayback();
        }
    }

    @Override
    public void onWindowFocusChanged(boolean hasFocus) {
        super.onWindowFocusChanged(hasFocus);
        if (hasFocus && visible) {
            applyImmersiveMode();
            startCountdownIfReady();
        } else if (countdownEnd != 0) {
            stopCountdown();
        }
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

    private void togglePause() {
        if (!gameStarted || finalScore != null) return;
        paused = !paused;
        updateControls();
        updatePlayback();
    }

    private void updateControls() {
        audioButton.setImageResource(audioEnabled
                ? R.drawable.ic_game_volume_on : R.drawable.ic_game_volume_off);
        audioButton.setContentDescription(getString(audioEnabled
                ? R.string.game_mute : R.string.game_unmute));
        pauseButton.setImageResource(paused ? R.drawable.ic_game_play : R.drawable.ic_game_pause);
        pauseButton.setContentDescription(getString(paused ? R.string.game_resume : R.string.game_pause));
        pauseButton.setEnabled(gameStarted && finalScore == null);
        pausePanel.setVisibility(paused && finalScore == null ? View.VISIBLE : View.GONE);
    }

    // 页面可交互后才能倒计时，联机还需要等待服务端发来开局消息。
    private void startCountdownIfReady() {
        if (!visible || !hasWindowFocus() || isFinishing() || gameStarted || countdownEnd != 0
                || finalScore != null || matchEndTitle != 0 || (online && opponentName == null)) return;
        countdownEnd = SystemClock.uptimeMillis() + COUNTDOWN_SECONDS * SECOND_MS;
        countdownView.setVisibility(View.VISIBLE);
        showCountdownTick();
    }

    private void showCountdownTick() {
        if (isFinishing()) {
            stopCountdown();
            return;
        }
        // 按单调时钟计算剩余时间，主线程延迟后仍能显示正确秒数。
        long remaining = countdownEnd - SystemClock.uptimeMillis();
        if (remaining <= 0) {
            stopCountdown();
            gameStarted = true;
            updateControls();
            updatePlayback();
            return;
        }

        long seconds = (remaining + SECOND_MS - 1) / SECOND_MS;
        countdownView.setText(Long.toString(seconds));
        mainHandler.postDelayed(countdownTick, remaining - (seconds - 1) * SECOND_MS);
    }

    private void stopCountdown() {
        mainHandler.removeCallbacks(countdownTick);
        countdownEnd = 0;
        countdownView.setVisibility(View.GONE);
    }

    private boolean canPlayGame() {
        return visible && gameStarted && !paused && finalScore == null
                && (!online || opponentName != null && matchEndTitle == 0);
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
        stopCountdown();
        if (matchClient != null && matchEndTitle != 0) {
            closeMatch();
            dismissMatchDialog();
        } else if (matchClient != null && !isFinishing()) {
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
        if (!online) return;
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
            if (!online) {
                showResult();
            } else if (matchClient != null) {
                // 阵亡后保持 WebSocket 连接，继续接收对手比分和服务端结算。
                matchClient.sendDeath(score);
                if (matchClient != null) {
                    if (audioEnabled && effects != null) effects.playGameOver();
                    showWaitingForOpponent(score);
                }
            }
        });
    }

    @Override
    public void onMatchStarted(String name, Difficulty selected) {
        if (isFinishing()) return;
        if (matchEndTitle != 0) {
            // 用原连接重建游戏页，重置本局的计分、游戏对象、音效和倒计时。
            getIntent().putExtra(EXTRA_MATCH_TOKEN, matchClient.prepareHandoff());
            matchClient = null;
            dismissMatchDialog();
            recreate();
            return;
        }
        opponentName = name;
        dismissMatchDialog();
        onOpponentScore(0, false);
        applyImmersiveMode();
        startCountdownIfReady();
        updatePlayback();
    }

    @Override
    public void onOpponentScore(int score, boolean opponentDead) {
        opponentScoreView.setText(getString(R.string.match_opponent_score, score));
        int status = opponentDead ? R.string.match_opponent_dead : R.string.match_opponent_alive;
        if (!getString(status).contentEquals(opponentStatusView.getText())) {
            opponentStatusView.setText(status);
            opponentStatusView.setTextColor(getColor(opponentDead
                    ? R.color.match_negative_text : R.color.match_positive_text));
        }
        opponentHud.setVisibility(View.VISIBLE);
    }

    @Override
    public void onMatchResult(int score, int opponentScore, MatchClient.Outcome outcome) {
        finalScore = score;
        onOpponentScore(opponentScore, true);
        int title;
        switch (outcome) {
            case WIN: title = R.string.match_win; break;
            case LOSS: title = R.string.match_loss; break;
            default: title = R.string.match_draw; break;
        }
        endMatch(title, getString(R.string.match_result_scores, score, opponentScore));
    }

    @Override
    public void onMatchDisconnected(boolean opponentLeft) {
        int message = opponentLeft ? R.string.match_opponent_left : opponentName == null
                ? R.string.match_connection_failed : R.string.match_connection_lost;
        if (matchEndTitle != 0) {
            // 结算后收到取消或断线通知，保留已结算的比分。
            matchClient = null;
            dismissMatchDialog();
            matchEndMessage += "\n" + getString(message);
            showMatchEnd();
            return;
        }
        endMatch(R.string.match_interrupted, getString(message));
    }

    private void showWaitingForOpponent(int score) {
        dismissMatchDialog();
        matchDialog = GameDialog.forMessage(this, getString(R.string.game_over_score, score));
        matchDialog.setOnCancelListener(dialog -> finish());
        matchDialog.show();
        if (matchDialog.getWindow() != null) {
            matchDialog.getWindow().setDimAmount(.25f);
        }
    }

    private void endMatch(int title, String message) {
        stopCountdown();
        if (!friends || title == R.string.match_interrupted) closeMatch();
        dismissMatchDialog();
        matchEndTitle = title;
        matchEndMessage = message;
        applyImmersiveMode();
        updatePlayback();
        showMatchEnd();
    }

    private void showMatchEnd() {
        if (!visible || isFinishing() || matchDialog != null) return;
        boolean settled = matchEndTitle != R.string.match_interrupted;
        boolean lobbyOnly = friends && settled && matchClient == null;
        int action = !friends ? R.string.match_retry
                : settled ? R.string.room_rematch : R.string.return_to_menu;
        matchDialog = lobbyOnly
                ? GameDialog.forStatus(this, matchEndTitle, R.string.lobby_return)
                : new GameDialog(this, matchEndTitle, R.string.lobby_return, action);
        if (matchEndTitle == R.string.match_win) {
            matchDialog.setHeadingColor(R.color.match_positive_text);
        } else if (matchEndTitle == R.string.match_loss) {
            matchDialog.setHeadingColor(R.color.match_negative_text);
        }
        matchDialog.setMessage(matchEndMessage);
        matchDialog.secondary.setOnClickListener(view -> returnToLobby());
        if (lobbyOnly) {
            matchDialog.primary.setOnClickListener(view -> returnToLobby());
        } else if (friends && settled) {
            matchDialog.primary.setOnClickListener(view -> {
                // 按钮已改为状态提示，禁止重复点击时仍保持文字清晰。
                matchDialog.primary.setTextColor(matchDialog.primary.getCurrentTextColor());
                matchDialog.primary.setText(R.string.room_rematch_waiting);
                matchDialog.primary.setEnabled(false);
                matchClient.requestRematch();
            });
        } else if (friends) {
            matchDialog.primary.setOnClickListener(view -> returnToMenu());
        } else {
            matchDialog.primary.setOnClickListener(view -> {
                setResult(RESULT_REMATCH, new Intent().putExtra(Difficulty.EXTRA, difficulty.key));
                finish();
            });
        }
        if (settled && !lobbyOnly) {
            matchDialog.showCloudUpload(view -> {
                if (friends) {
                    closeMatch();
                    // 即使上传失败，也只能重试上传或返回大厅。
                    matchDialog.primary.setVisibility(View.GONE);
                }
                uploadScore(matchDialog);
            });
        }
        matchDialog.setOnCancelListener(dialog -> {
            closeMatch();
            finish();
        });
        matchDialog.show();
    }

    private void returnToLobby() {
        closeMatch();
        setResult(RESULT_RETURN_LOBBY);
        finish();
    }

    private void closeMatch() {
        if (matchClient == null) return;
        if (friends && matchEndTitle != 0) matchClient.cancelRematch();
        else matchClient.close();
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
        resultDialog.secondary.setOnClickListener(view -> returnToMenu());
        resultDialog.primary.setOnClickListener(view -> saveScore());
        resultDialog.showCloudUpload(view -> uploadScore(resultDialog));
        resultDialog.setCancelable(false);
        resultDialog.show();
    }

    private void returnToMenu() {
        startActivity(new Intent(this, MainActivity.class)
                .addFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP | Intent.FLAG_ACTIVITY_SINGLE_TOP));
        finish();
    }

    private void saveScore() {
        if (playerName.isEmpty()) {
            Toast.makeText(this, R.string.player_name_required, Toast.LENGTH_SHORT).show();
            return;
        }
        Rank record = new Rank(rankId, playerName, finalScore, finishedAt, difficulty);
        RankDao dao = RankStore.get(this);
        resultDialog.setResultActionsEnabled(false);

        RankStore.execute(() -> {
            try {
                boolean newBest = dao.saveBest(record);
                runOnUiThread(() -> onScoreSaved(false, newBest));
            } catch (RuntimeException error) {
                runOnUiThread(() -> {
                    if (isFinishing() || isDestroyed()) return;
                    resultDialog.setResultActionsEnabled(true);
                    Toast.makeText(this, R.string.rank_save_failed, Toast.LENGTH_SHORT).show();
                });
            }
        });
    }

    private void uploadScore(GameDialog dialog) {
        if (playerName.isEmpty()) {
            Toast.makeText(this, R.string.player_name_required, Toast.LENGTH_SHORT).show();
            return;
        }
        if (finalScore == null) return;
        // 上传期间锁定结算操作。失败时恢复按钮，允许重试。
        dialog.setResultActionsEnabled(false);
        CloudRankClient.saveBest(difficulty, playerName, finalScore, newBest -> onScoreSaved(true, newBest), () -> {
            if (isFinishing() || isDestroyed()) return;
            dialog.setResultActionsEnabled(true);
            if (visible) Toast.makeText(this, R.string.rank_cloud_save_failed, Toast.LENGTH_SHORT).show();
        });
    }

    private void onScoreSaved(boolean cloud, boolean newBest) {
        if (isFinishing() || isDestroyed()) return;
        savedPlayerName = playerName;
        savedToCloud = cloud;
        if (visible) {
            if (!newBest) Toast.makeText(this, R.string.rank_best_unchanged, Toast.LENGTH_SHORT).show();
            openRanking();
        }
    }

    private void openRanking() {
        startActivity(new Intent(this, MainActivity.class)
                .addFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP | Intent.FLAG_ACTIVITY_SINGLE_TOP)
                .putExtra(MainActivity.EXTRA_SHOW_RANK, true)
                .putExtra(MainActivity.EXTRA_RANK_CLOUD, savedToCloud)
                .putExtra(Difficulty.EXTRA, difficulty.key)
                .putExtra(MainActivity.EXTRA_RANK_PLAYER_NAME, savedPlayerName));
        finish();
    }
}
