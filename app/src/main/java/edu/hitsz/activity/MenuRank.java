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
import edu.hitsz.network.rank.CloudRankClient;
import edu.hitsz.rank.Rank;
import edu.hitsz.rank.RankAdapter;
import edu.hitsz.rank.dao.RankDao;
import edu.hitsz.rank.dao.RankStore;
import edu.hitsz.utils.PlayerSettings;
import okhttp3.Call;

/** 协调本地和云端榜单，主线程统一更新列表、难度标签和个人排名。 */
final class MenuRank {
    private final Activity activity;
    private final RankAdapter adapter;
    private final RankDao dao;
    private final ListView list;
    private final RadioGroup tabs;
    private final RadioGroup sourceTabs;
    private final View statusView;
    private final View retryButton;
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
    private boolean cloud;
    private boolean displayedCloud;
    private Call pendingList;
    private int rankRequest;

    MenuRank(Activity activity, View root) {
        this.activity = activity;
        MenuArtwork.bindRankPanel(root.findViewById(R.id.rank_panel_art));
        list = root.findViewById(R.id.lv_rank);
        statusView = root.findViewById(R.id.rank_status);
        emptyView = root.findViewById(R.id.rank_empty);
        retryButton = root.findViewById(R.id.rank_retry);
        retryButton.setOnClickListener(view -> refresh());
        personalPosition = root.findViewById(R.id.rank_personal_position);
        personalName = root.findViewById(R.id.rank_personal_name);
        personalScore = root.findViewById(R.id.rank_personal_score);
        dao = RankStore.get(activity);
        adapter = new RankAdapter(activity);
        list.setAdapter(adapter);
        list.setOnItemLongClickListener((parent, row, position, id) -> {
            // 新榜单加载时可能仍显示上一份结果，长按前校验记录来源。
            if (displayedDifficulty == selectedDifficulty && displayedCloud == cloud) {
                confirmDelete(adapter.getItem(position));
            }
            return true;
        });

        sourceTabs = root.findViewById(R.id.rank_source_tabs);
        sourceTabs.setOnCheckedChangeListener((group, checkedId) -> {
            boolean selectedCloud = checkedId == R.id.rank_tab_cloud;
            if (cloud == selectedCloud) return;
            cloud = selectedCloud;
            clearRows();
            refresh();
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

    void open(Difficulty difficulty, String name, boolean cloud) {
        active = true;
        String incomingName = name == null ? PlayerSettings.getName(activity) : name;
        if (!Objects.equals(incomingName, playerName) || displayedDifficulty != difficulty
                || displayedCloud != cloud) {
            clearRows();
        }
        playerName = incomingName;
        this.cloud = cloud;
        selectedDifficulty = difficulty;
        sourceTabs.check(cloud ? R.id.rank_tab_cloud : R.id.rank_tab_local);
        checkDifficultyTab(difficulty);
        refresh();
    }

    void hide() {
        active = false;
        rankRequest++;
        cancelList();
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

    boolean isCloud() {
        return cloud;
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
        boolean fromCloud = displayedCloud;
        GameDialog dialog = new GameDialog(activity, R.string.rank_delete_title,
                R.string.dialog_cancel, R.string.rank_delete);
        deleteDialog = dialog;
        dialog.setMessage(activity.getString(R.string.rank_delete_message, record.name, record.score));
        dialog.setOnDismissListener(ignored -> {
            if (deleteDialog == dialog) deleteDialog = null;
        });
        dialog.primary.setOnClickListener(view -> {
            dialog.dismiss();
            deleteRank(record, fromCloud);
        });
        dialog.show();
    }

    private void deleteRank(Rank record, boolean fromCloud) {
        Runnable refreshCurrent = () -> {
            if (isActive() && cloud == fromCloud && selectedDifficulty == record.difficulty) refresh();
        };
        Runnable showError = () -> {
            if (isActive() && cloud == fromCloud && selectedDifficulty == record.difficulty) {
                Toast.makeText(activity, R.string.rank_delete_failed, Toast.LENGTH_SHORT).show();
            }
        };
        if (fromCloud) {
            CloudRankClient.delete(record.difficulty, record.name, refreshCurrent, showError);
            return;
        }
        RankStore.execute(() -> {
            try {
                dao.delete(record.id);
            } catch (RuntimeException error) {
                activity.runOnUiThread(showError);
                return;
            }
            activity.runOnUiThread(refreshCurrent);
        });
    }

    void refresh() {
        if (!isActive()) return;
        Difficulty requestedDifficulty = selectedDifficulty;
        // 每次刷新生成新编号，让取消请求或切换标签后迟到的回调失效。
        int request = ++rankRequest;
        cancelList();
        if (retryButton.getVisibility() == View.VISIBLE) statusView.setVisibility(View.GONE);
        if (cloud) {
            pendingList = CloudRankClient.list(requestedDifficulty,
                    records -> displayRows(request, requestedDifficulty, records),
                    () -> showReadError(request));
            return;
        }
        RankStore.execute(() -> {
            try {
                List<Rank> records = dao.list(requestedDifficulty);
                activity.runOnUiThread(() -> displayRows(request, requestedDifficulty, records));
            } catch (RuntimeException error) {
                activity.runOnUiThread(() -> showReadError(request));
            }
        });
    }

    private void displayRows(int request, Difficulty difficulty, List<Rank> records) {
        if (!isActive() || request != rankRequest) return;
        pendingList = null;
        emptyView.setText(R.string.rank_empty);
        retryButton.setVisibility(View.GONE);
        statusView.setVisibility(records.isEmpty() ? View.VISIBLE : View.GONE);
        adapter.replaceRows(records);
        refreshPersonalRank(records);
        if (displayedDifficulty != difficulty || displayedCloud != cloud) list.setSelection(0);
        displayedDifficulty = difficulty;
        displayedCloud = cloud;
    }

    private void showReadError(int request) {
        if (!isActive() || request != rankRequest) return;
        pendingList = null;
        clearRows();
        emptyView.setText(cloud ? R.string.rank_cloud_read_failed : R.string.rank_read_failed);
        retryButton.setVisibility(View.VISIBLE);
        statusView.setVisibility(View.VISIBLE);
    }

    private void clearRows() {
        adapter.replaceRows(Collections.emptyList());
        statusView.setVisibility(View.GONE);
        retryButton.setVisibility(View.GONE);
        showPersonalRank(null, 0);
        displayedDifficulty = null;
    }

    private void cancelList() {
        if (pendingList == null) return;
        pendingList.cancel();
        pendingList = null;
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
