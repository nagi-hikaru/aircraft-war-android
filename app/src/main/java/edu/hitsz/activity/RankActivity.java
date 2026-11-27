package edu.hitsz.activity;

import android.app.Activity;
import android.app.AlertDialog;
import android.content.Intent;
import android.content.res.Configuration;
import android.graphics.Insets;
import android.os.Bundle;
import android.view.View;
import android.view.WindowInsets;
import android.view.WindowInsetsController;
import android.widget.ListView;
import android.widget.TextView;
import android.widget.Toast;

import java.util.List;

import edu.hitsz.R;
import edu.hitsz.rank.Rank;
import edu.hitsz.rank.RankAdapter;
import edu.hitsz.rank.dao.RankDao;
import edu.hitsz.rank.dao.RankStore;

public class RankActivity extends Activity {
    private RankAdapter adapter;
    private RankDao dao;
    private TextView emptyView;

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
        findViewById(R.id.button_rank_back).setOnClickListener(view ->
                navigateUpTo(new Intent(this, MainActivity.class)));

        ListView list = findViewById(R.id.lv_rank);
        emptyView = findViewById(R.id.rank_empty);
        list.setEmptyView(emptyView);
        dao = RankStore.get(this);
        adapter = new RankAdapter(this, this::confirmDelete);
        list.setAdapter(adapter);
    }

    @Override
    protected void onResume() {
        super.onResume();
        refreshRanks();
    }

    private void confirmDelete(Rank record) {
        new AlertDialog.Builder(this)
                .setTitle(R.string.rank_delete_title)
                .setMessage(getString(R.string.rank_delete_message, record.name, record.score))
                .setNegativeButton(android.R.string.cancel, null)
                .setPositiveButton(R.string.rank_delete, (dialog, which) -> deleteRank(record.id))
                .show();
    }

    private void deleteRank(String id) {
        RankStore.execute(() -> {
            try {
                dao.delete(id);
            } catch (RuntimeException error) {
                runOnUiThread(() -> {
                    if (!isFinishing() && !isDestroyed()) {
                        Toast.makeText(this, R.string.rank_delete_failed, Toast.LENGTH_SHORT).show();
                    }
                });
                return;
            }
            refreshRanks();
        });
    }

    private void refreshRanks() {
        RankStore.execute(() -> {
            try {
                List<Rank> records = dao.list();
                runOnUiThread(() -> {
                    if (isFinishing() || isDestroyed()) return;
                    emptyView.setText(R.string.rank_empty);
                    adapter.replaceRows(records);
                });
            } catch (RuntimeException error) {
                runOnUiThread(() -> {
                    if (isFinishing() || isDestroyed()) return;
                    emptyView.setText(R.string.rank_read_failed);
                    if (adapter.getCount() > 0) {
                        Toast.makeText(this, R.string.rank_read_failed, Toast.LENGTH_SHORT).show();
                    }
                });
            }
        });
    }
}
