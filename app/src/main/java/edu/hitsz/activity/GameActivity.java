package edu.hitsz.activity;

import android.app.Activity;
import android.app.AlertDialog;
import android.content.Intent;
import android.graphics.Insets;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.text.InputType;
import android.view.WindowInsets;
import android.widget.Button;
import android.widget.EditText;
import android.widget.FrameLayout;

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
    private boolean visible;
    private Integer finalScore;
    private AlertDialog resultDialog;
    private AlertDialog saveDialog;
    private long finishedAt;
    private boolean scoreSaved;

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
        if (scoreSaved) {
            openRanking();
        } else if (finalScore != null) {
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
            finishedAt = System.currentTimeMillis();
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