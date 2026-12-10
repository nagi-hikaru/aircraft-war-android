package edu.hitsz.activity;

import android.app.Activity;
import android.content.Intent;
import android.util.Log;

import java.util.function.Consumer;

import edu.hitsz.BuildConfig;
import edu.hitsz.R;
import edu.hitsz.game.Difficulty;
import edu.hitsz.network.match.MatchClient;

/** 管理匹配弹窗与等待阶段的连接，匹配成功后把会话交给游戏页。 */
final class MenuMatch {
    private final Activity activity;
    private final Consumer<Intent> launchGame;
    private GameDialog matchDialog;
    private MatchClient waitingMatch;

    MenuMatch(Activity activity, Consumer<Intent> launchGame) {
        this.activity = activity;
        this.launchGame = launchGame;
    }

    void start(Difficulty difficulty, String name) {
        if (matchDialog != null) return;

        String url = BuildConfig.MATCH_SERVER_URL.trim();
        if (!MatchClient.isValidUrl(url) || (!BuildConfig.DEBUG && !url.startsWith("wss://"))) {
            Log.e("MenuMatch", "Invalid match server URL for this build");
            showError(difficulty, name);
            return;
        }

        GameDialog dialog = GameDialog.forStatus(activity, 0, R.string.match_cancel);
        matchDialog = dialog;
        dialog.setMessage(activity.getString(R.string.match_connecting));
        dialog.primary.setOnClickListener(view -> cancel());
        dialog.setOnCancelListener(ignored -> cancel());
        dialog.show();
        if (dialog.getWindow() != null) dialog.getWindow().setDimAmount(.36f);

        waitingMatch = new MatchClient(new MatchClient.Listener() {
            @Override
            public void onWaiting() {
                dialog.setMessage(activity.getString(R.string.match_waiting));
            }

            @Override
            public void onMatchStarted(String opponentName) {
                String token = waitingMatch.prepareHandoff();
                waitingMatch = null;
                dismissDialog();
                launchGame.accept(new Intent(activity, GameActivity.class)
                        .putExtra(Difficulty.EXTRA, difficulty.key)
                        .putExtra(GameActivity.EXTRA_MATCH_TOKEN, token));
            }

            @Override
            public void onMatchDisconnected(boolean opponentLeft) {
                cancel();
                showError(difficulty, name);
            }
        });
        waitingMatch.join(url, name, difficulty.key);
    }

    private void showError(Difficulty difficulty, String name) {
        GameDialog dialog = new GameDialog(activity, 0,
                R.string.dialog_cancel, R.string.match_retry);
        matchDialog = dialog;
        dialog.setMessage(activity.getString(R.string.match_connection_failed));
        dialog.setOnDismissListener(ignored -> {
            if (matchDialog == dialog) matchDialog = null;
        });
        dialog.primary.setOnClickListener(view -> {
            dismissDialog();
            start(difficulty, name);
        });
        dialog.show();
    }

    void cancel() {
        if (waitingMatch != null) {
            waitingMatch.close();
            waitingMatch = null;
        }
        dismissDialog();
    }

    private void dismissDialog() {
        if (matchDialog == null) return;
        matchDialog.dismiss();
        matchDialog = null;
    }
}
