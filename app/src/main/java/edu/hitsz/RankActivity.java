package edu.hitsz;

import android.app.Activity;
import android.content.res.Configuration;
import android.graphics.Insets;
import android.os.Bundle;
import android.view.View;
import android.view.WindowInsets;
import android.view.WindowInsetsController;
import android.widget.ListView;

import java.util.Arrays;

import edu.hitsz.rank.Rank;
import edu.hitsz.rank.RankAdapter;

public class RankActivity extends Activity {
    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        getWindow().setDecorFitsSystemWindows(false);
        setContentView(R.layout.activity_rank);

        View root = findViewById(R.id.rank_root);
        root.setOnApplyWindowInsetsListener((view, insets) -> {
            Insets bars = insets.getInsets(
                    WindowInsets.Type.systemBars() | WindowInsets.Type.displayCutout());
            view.setPadding(bars.left, bars.top, bars.right, bars.bottom);
            WindowInsetsController controller = view.getWindowInsetsController();
            if (controller != null) {
                int nightMode = getResources().getConfiguration().uiMode & Configuration.UI_MODE_NIGHT_MASK;
                int mask = WindowInsetsController.APPEARANCE_LIGHT_STATUS_BARS;
                controller.setSystemBarsAppearance(nightMode == Configuration.UI_MODE_NIGHT_YES ? 0 : mask, mask);
            }
            return WindowInsets.CONSUMED;
        });
        findViewById(R.id.button_rank_back).setOnClickListener(view -> finish());

        ListView list = findViewById(R.id.lv_rank);
        list.setEmptyView(findViewById(R.id.rank_empty));
        RankAdapter adapter = new RankAdapter(this);
        list.setAdapter(adapter);
        adapter.replaceRows(Arrays.asList(
                new Rank("sample-1", getString(R.string.rank_sample_player_one), 980, 0L),
                new Rank("sample-2", getString(R.string.rank_sample_player_two), 865, 0L),
                new Rank("sample-3", getString(R.string.rank_sample_player_three), 742, 0L)));
    }
}
