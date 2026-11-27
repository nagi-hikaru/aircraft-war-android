package edu.hitsz.activity;

import android.app.Activity;
import android.content.Intent;
import android.graphics.Insets;
import android.os.Bundle;
import android.view.View;
import android.view.WindowInsets;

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

        findViewById(R.id.button_start).setOnClickListener(view ->
                startActivity(new Intent(this, DifficultyActivity.class)));
        findViewById(R.id.button_rank).setOnClickListener(view ->
                startActivity(new Intent(this, RankActivity.class)));
        findViewById(R.id.button_quit).setOnClickListener(view -> finish());
    }
}
