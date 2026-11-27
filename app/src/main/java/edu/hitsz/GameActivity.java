package edu.hitsz;

import android.app.Activity;
import android.app.AlertDialog;
import android.graphics.Insets;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.view.WindowInsets;
import android.widget.FrameLayout;

import edu.hitsz.music.MyMediaPlayer;
import edu.hitsz.music.MySoundPool;
import edu.hitsz.state.game.AircraftGame;

public class GameActivity extends Activity implements AircraftGame.GameEvents {
    private final Handler mainHandler = new Handler(Looper.getMainLooper());
    private MyMediaPlayer music;
    private MySoundPool effects;
    private boolean visible;
    private Integer finalScore;
    private AlertDialog resultDialog;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        getWindow().setDecorFitsSystemWindows(false);
        FrameLayout root = new FrameLayout(this);
        String mode = getIntent().getStringExtra("difficulty");
        if (!"medium".equals(mode) && !"hell".equals(mode)) {
            mode = "easy";
        }
        if (getIntent().getBooleanExtra("audio_enabled", true)) {
            music = new MyMediaPlayer(this);
            effects = new MySoundPool(this);
        }
        AircraftGame view = new AircraftGame(this, mode, this);
        root.addView(view, new FrameLayout.LayoutParams(
                FrameLayout.LayoutParams.MATCH_PARENT,
                FrameLayout.LayoutParams.MATCH_PARENT));
        root.setOnApplyWindowInsetsListener((v, insets) -> {
            Insets bars = insets.getInsets(
                    WindowInsets.Type.systemBars() | WindowInsets.Type.displayCutout());
            v.setPadding(bars.left, bars.top, bars.right, bars.bottom);
            return WindowInsets.CONSUMED;
        });
        setContentView(root);
    }

    @Override
    protected void onStart() {
        super.onStart();
        visible = true;
        if (finalScore != null) {
            showResult();
        } else if (music != null) {
            music.resume();
        }
    }

    @Override
    protected void onStop() {
        visible = false;
        if (music != null) music.pause();
        if (effects != null) effects.pause();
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
            if (visible && finalScore == null && effects != null) effects.playHit();
        });
    }

    @Override
    public void onSupplyCollected(boolean bomb) {
        mainHandler.post(() -> {
            if (visible && finalScore == null && effects != null) effects.playSupply(bomb);
        });
    }

    @Override
    public void onGameOver(int score) {
        mainHandler.post(() -> {
            if (isFinishing() || isDestroyed() || finalScore != null) return;
            finalScore = score;
            if (music != null) music.pause();
            showResult();
        });
    }

    private void showResult() {
        if (!visible || isFinishing() || resultDialog != null) return;
        if (effects != null) effects.playGameOver();
        resultDialog = new AlertDialog.Builder(this)
                .setTitle(R.string.game_over_title)
                .setMessage(getString(R.string.game_over_score, finalScore))
                .setPositiveButton(R.string.return_to_menu, (dialog, which) -> finish())
                .setCancelable(false)
                .show();
    }
}