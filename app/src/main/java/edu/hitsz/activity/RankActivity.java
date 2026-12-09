package edu.hitsz.activity;

import android.app.Activity;
import android.content.Intent;
import android.graphics.Insets;
import android.os.Bundle;
import android.view.View;
import android.view.WindowInsets;
import android.view.WindowInsetsController;
import android.widget.FrameLayout;
import android.widget.ListView;
import android.widget.RadioGroup;
import android.widget.TextView;
import android.widget.Toast;

import java.text.NumberFormat;
import java.util.List;

import edu.hitsz.R;
import edu.hitsz.game.Difficulty;
import edu.hitsz.rank.Rank;
import edu.hitsz.rank.RankAdapter;
import edu.hitsz.rank.dao.RankDao;
import edu.hitsz.rank.dao.RankStore;
import edu.hitsz.utils.PlayerSettings;

public class RankActivity extends Activity {
    static final String EXTRA_PLAYER_NAME = "rank_player_name";

    private RankAdapter adapter;
    private RankDao dao;
    private ListView list;
    private RadioGroup tabs;
    private TextView emptyView;
    private TextView personalPosition;
    private TextView personalName;
    private TextView personalScore;
    private String playerName;
    private Difficulty selectedDifficulty;
    private Difficulty displayedDifficulty;
    private int rankRequest;
    private final NumberFormat numberFormat = NumberFormat.getIntegerInstance();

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
                controller.setSystemBarsAppearance(0, WindowInsetsController.APPEARANCE_LIGHT_STATUS_BARS
                        | WindowInsetsController.APPEARANCE_LIGHT_NAVIGATION_BARS);
            }
            return WindowInsets.CONSUMED;
        });
        findViewById(R.id.button_rank_back).setOnClickListener(view ->
                navigateUpTo(new Intent(this, MainActivity.class)));

        list = findViewById(R.id.lv_rank);
        emptyView = findViewById(R.id.rank_empty);
        personalPosition = findViewById(R.id.rank_personal_position);
        personalName = findViewById(R.id.rank_personal_name);
        personalScore = findViewById(R.id.rank_personal_score);
        playerName = getIntent().getStringExtra(EXTRA_PLAYER_NAME);
        if (playerName == null) playerName = PlayerSettings.getName(this);
        dao = RankStore.get(this);
        adapter = new RankAdapter(this);
        list.setAdapter(adapter);
        list.setOnItemLongClickListener((parent, row, position, id) -> {
            if (displayedDifficulty == selectedDifficulty) {
                confirmDelete(adapter.getItem(position));
            }
            return true;
        });

        String initialDifficulty = savedInstanceState == null
                ? getIntent().getStringExtra(Difficulty.EXTRA)
                : savedInstanceState.getString(Difficulty.EXTRA);
        selectedDifficulty = Difficulty.fromKey(initialDifficulty);
        tabs = findViewById(R.id.rank_difficulty_tabs);
        checkDifficultyTab(selectedDifficulty);
        tabs.setOnCheckedChangeListener((group, checkedId) -> {
            Difficulty difficulty;
            if (checkedId == R.id.rank_tab_easy) {
                difficulty = Difficulty.EASY;
            } else if (checkedId == R.id.rank_tab_medium) {
                difficulty = Difficulty.MEDIUM;
            } else if (checkedId == R.id.rank_tab_hell) {
                difficulty = Difficulty.HELL;
            } else {
                return;
            }
            if (difficulty == selectedDifficulty) return;
            selectedDifficulty = difficulty;
            refreshRanks();
        });

        FrameLayout art = findViewById(R.id.rank_art_frame);
        art.addOnLayoutChangeListener((view, left, top, right, bottom, oldLeft, oldTop, oldRight, oldBottom) -> {
            float x = (right - left) / 941f;
            float y = (bottom - top) / 1672f;
            if (x <= 0 || y <= 0) return;
            // Coordinates match the open table and return button in rank_backdrop.png.
            place(R.id.rank_difficulty_tabs, x, y, 37, 350, 905, 447);
            place(R.id.rank_header, x, y, 37, 460, 905, 516);
            place(R.id.lv_rank, x, y, 39, 530, 903, 1195);
            place(R.id.rank_empty, x, y, 39, 530, 903, 1195);
            place(R.id.rank_personal, x, y, 38, 1209, 904, 1340);
            place(R.id.button_rank_back, x, y, 22, 1548, 222, 1636);
        });
    }

    private void checkDifficultyTab(Difficulty difficulty) {
        switch (difficulty) {
            case MEDIUM:
                tabs.check(R.id.rank_tab_medium);
                break;
            case HELL:
                tabs.check(R.id.rank_tab_hell);
                break;
            default:
                tabs.check(R.id.rank_tab_easy);
        }
    }

    private void place(int id, float scaleX, float scaleY, int left, int top, int right, int bottom) {
        View view = findViewById(id);
        FrameLayout.LayoutParams params = (FrameLayout.LayoutParams) view.getLayoutParams();
        int x = Math.round(left * scaleX);
        int y = Math.round(top * scaleY);
        int width = Math.round(right * scaleX) - x;
        int height = Math.round(bottom * scaleY) - y;
        if (params.leftMargin == x && params.topMargin == y
                && params.width == width && params.height == height) return;
        params.leftMargin = x;
        params.topMargin = y;
        params.width = width;
        params.height = height;
        view.setLayoutParams(params);
    }

    @Override
    protected void onResume() {
        super.onResume();
        refreshRanks();
    }

    @Override
    protected void onSaveInstanceState(Bundle outState) {
        super.onSaveInstanceState(outState);
        outState.putString(Difficulty.EXTRA, selectedDifficulty.key);
    }

    private void confirmDelete(Rank record) {
        GameDialog dialog = new GameDialog(this, R.string.rank_delete_title,
                R.string.dialog_cancel, R.string.rank_delete);
        dialog.setMessage(getString(R.string.rank_delete_message, record.name, record.score));
        dialog.primary.setOnClickListener(view -> {
            dialog.dismiss();
            deleteRank(record.id);
        });
        dialog.show();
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
            runOnUiThread(() -> {
                if (!isFinishing() && !isDestroyed()) refreshRanks();
            });
        });
    }

    private void refreshRanks() {
        Difficulty requestedDifficulty = selectedDifficulty;
        int request = ++rankRequest;
        RankStore.execute(() -> {
            try {
                List<Rank> records = dao.list(requestedDifficulty);
                runOnUiThread(() -> {
                    if (isFinishing() || isDestroyed() || request != rankRequest) return;
                    emptyView.setText(R.string.rank_empty);
                    emptyView.setVisibility(records.isEmpty() ? View.VISIBLE : View.GONE);
                    adapter.replaceRows(records);
                    refreshPersonalRank(records);
                    if (displayedDifficulty != requestedDifficulty) list.setSelection(0);
                    displayedDifficulty = requestedDifficulty;
                });
            } catch (RuntimeException error) {
                runOnUiThread(() -> {
                    if (isFinishing() || isDestroyed() || request != rankRequest) return;
                    if (displayedDifficulty == null) {
                        emptyView.setText(R.string.rank_read_failed);
                        emptyView.setVisibility(View.VISIBLE);
                    } else {
                        selectedDifficulty = displayedDifficulty;
                        checkDifficultyTab(displayedDifficulty);
                        Toast.makeText(this, R.string.rank_read_failed, Toast.LENGTH_SHORT).show();
                    }
                });
            }
        });
    }

    private void refreshPersonalRank(List<Rank> records) {
        int position = -1;
        for (int i = 0; i < records.size(); i++) {
            Rank record = records.get(i);
            if (playerName != null) {
                if (playerName.equals(record.name)) {
                    position = i;
                    break;
                }
            } else if (position == -1 || record.createdAt > records.get(position).createdAt) {
                position = i;
            }
        }
        showPersonalRank(position >= 0 ? records.get(position) : null, position + 1);
    }

    private void showPersonalRank(Rank record, int position) {
        personalPosition.setText(record == null ? "" : numberFormat.format(position));
        personalName.setText(record == null ? getString(R.string.rank_personal_empty) : record.name);
        personalScore.setText(record == null ? "" : numberFormat.format(record.score));
    }
}
