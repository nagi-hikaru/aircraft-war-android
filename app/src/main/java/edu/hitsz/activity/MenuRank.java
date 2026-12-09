package edu.hitsz.activity;

import android.app.Activity;
import android.view.View;
import android.widget.ListView;
import android.widget.RadioGroup;
import android.widget.TextView;
import android.widget.Toast;

import java.text.NumberFormat;
import java.util.Collections;
import java.util.List;
import java.util.Objects;

import edu.hitsz.R;
import edu.hitsz.game.Difficulty;
import edu.hitsz.rank.Rank;
import edu.hitsz.rank.RankAdapter;
import edu.hitsz.rank.dao.RankDao;
import edu.hitsz.rank.dao.RankStore;
import edu.hitsz.utils.PlayerSettings;

final class MenuRank {
    private final Activity activity;
    private final RankAdapter adapter;
    private final RankDao dao;
    private final ListView list;
    private final RadioGroup tabs;
    private final TextView emptyView;
    private final TextView personalPosition;
    private final TextView personalName;
    private final TextView personalScore;
    private final NumberFormat numberFormat = NumberFormat.getIntegerInstance();
    private GameDialog deleteDialog;
    private boolean active;
    private String playerName;
    private Difficulty selectedDifficulty;
    private Difficulty displayedDifficulty;
    private int rankRequest;

    MenuRank(Activity activity, View root) {
        this.activity = activity;
        MenuArtwork.bindRankPanel(root.findViewById(R.id.rank_panel_art));
        list = root.findViewById(R.id.lv_rank);
        emptyView = root.findViewById(R.id.rank_empty);
        personalPosition = root.findViewById(R.id.rank_personal_position);
        personalName = root.findViewById(R.id.rank_personal_name);
        personalScore = root.findViewById(R.id.rank_personal_score);
        dao = RankStore.get(activity);
        adapter = new RankAdapter(activity);
        list.setAdapter(adapter);
        list.setOnItemLongClickListener((parent, row, position, id) -> {
            if (displayedDifficulty == selectedDifficulty) {
                confirmDelete(adapter.getItem(position));
            }
            return true;
        });

        tabs = root.findViewById(R.id.rank_difficulty_tabs);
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
            refresh();
        });
    }

    void open(Difficulty difficulty, String name) {
        active = true;
        String incomingName = name == null ? PlayerSettings.getName(activity) : name;
        if (!Objects.equals(incomingName, playerName) || displayedDifficulty != difficulty) {
            adapter.replaceRows(Collections.emptyList());
            emptyView.setVisibility(View.GONE);
            showPersonalRank(null, 0);
            displayedDifficulty = null;
        }
        playerName = incomingName;
        selectedDifficulty = difficulty;
        checkDifficultyTab(difficulty);
        refresh();
    }

    void hide() {
        active = false;
        rankRequest++;
        if (deleteDialog != null) {
            deleteDialog.dismiss();
            deleteDialog = null;
        }
    }

    Difficulty getDifficulty() {
        return selectedDifficulty;
    }

    String getPlayerName() {
        return playerName;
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

    private void confirmDelete(Rank record) {
        GameDialog dialog = new GameDialog(activity, R.string.rank_delete_title,
                R.string.dialog_cancel, R.string.rank_delete);
        deleteDialog = dialog;
        dialog.setMessage(activity.getString(R.string.rank_delete_message, record.name, record.score));
        dialog.setOnDismissListener(ignored -> {
            if (deleteDialog == dialog) deleteDialog = null;
        });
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
                activity.runOnUiThread(() -> {
                    if (isActive()) {
                        Toast.makeText(activity, R.string.rank_delete_failed, Toast.LENGTH_SHORT).show();
                    }
                });
                return;
            }
            activity.runOnUiThread(this::refresh);
        });
    }

    void refresh() {
        if (!isActive()) return;
        Difficulty requestedDifficulty = selectedDifficulty;
        int request = ++rankRequest;
        RankStore.execute(() -> {
            try {
                List<Rank> records = dao.list(requestedDifficulty);
                activity.runOnUiThread(() -> {
                    if (!isActive() || request != rankRequest) return;
                    emptyView.setText(R.string.rank_empty);
                    emptyView.setVisibility(records.isEmpty() ? View.VISIBLE : View.GONE);
                    adapter.replaceRows(records);
                    refreshPersonalRank(records);
                    if (displayedDifficulty != requestedDifficulty) list.setSelection(0);
                    displayedDifficulty = requestedDifficulty;
                });
            } catch (RuntimeException error) {
                activity.runOnUiThread(() -> {
                    if (!isActive() || request != rankRequest) return;
                    if (displayedDifficulty == null) {
                        emptyView.setText(R.string.rank_read_failed);
                        emptyView.setVisibility(View.VISIBLE);
                    } else {
                        selectedDifficulty = displayedDifficulty;
                        checkDifficultyTab(displayedDifficulty);
                        Toast.makeText(activity, R.string.rank_read_failed, Toast.LENGTH_SHORT).show();
                    }
                });
            }
        });
    }

    private boolean isActive() {
        return active && !activity.isFinishing() && !activity.isDestroyed();
    }

    private void refreshPersonalRank(List<Rank> records) {
        for (int i = 0; i < records.size(); i++) {
            Rank record = records.get(i);
            if (record.name.equals(playerName)) {
                showPersonalRank(record, i + 1);
                return;
            }
        }
        showPersonalRank(null, 0);
    }

    private void showPersonalRank(Rank record, int position) {
        personalPosition.setText(record == null ? "" : numberFormat.format(position));
        personalName.setText(record == null ? activity.getString(R.string.rank_personal_empty) : record.name);
        personalScore.setText(record == null ? "" : numberFormat.format(record.score));
    }
}
