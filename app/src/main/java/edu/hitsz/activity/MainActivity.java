package edu.hitsz.activity;

import android.app.Activity;
import android.content.Intent;
import android.graphics.Insets;
import android.os.Bundle;
import android.view.View;
import android.view.WindowInsets;
import android.widget.Switch;

import edu.hitsz.R;

public class MainActivity extends Activity {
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

        findViewById(R.id.button_easy).setOnClickListener(view -> startGame("easy"));
        findViewById(R.id.button_medium).setOnClickListener(view -> startGame("medium"));
        findViewById(R.id.button_hell).setOnClickListener(view -> startGame("hell"));
        findViewById(R.id.button_rank).setOnClickListener(view ->
                startActivity(new Intent(this, RankActivity.class)));
    }

    private void startGame(String mode) {
        Switch audioSwitch = findViewById(R.id.switch_audio);
        Intent intent = new Intent(this, GameActivity.class);
        intent.putExtra("difficulty", mode);
        intent.putExtra("audio_enabled", audioSwitch.isChecked());
        startActivity(intent);
    }
}
