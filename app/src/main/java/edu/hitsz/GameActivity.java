package edu.hitsz;

import android.app.Activity;
import android.graphics.Insets;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.view.WindowInsets;
import android.widget.FrameLayout;

import edu.hitsz.music.MyMediaPlayer;
import edu.hitsz.state.game.AircraftGame;

public class GameActivity extends Activity implements AircraftGame.GameEvents {
    private final Handler mainHandler = new Handler(Looper.getMainLooper());
    private MyMediaPlayer music;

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
        if (music != null) music.resume();
    }

    @Override
    protected void onStop() {
        if (music != null) music.pause();
        super.onStop();
    }

    @Override
    protected void onDestroy() {
        mainHandler.removeCallbacksAndMessages(null);
        if (music != null) {
            music.release();
            music = null;
        }
        super.onDestroy();
    }

    @Override
    public void onBossChanged(boolean active) {
        mainHandler.post(() -> {
            if (music != null) music.setBossActive(active);
        });
    }
}