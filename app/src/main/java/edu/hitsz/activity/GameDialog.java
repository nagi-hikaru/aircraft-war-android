package edu.hitsz.activity;

import android.app.Activity;
import android.app.Dialog;
import android.graphics.Color;
import android.graphics.drawable.ColorDrawable;
import android.view.View;
import android.view.Window;
import android.view.WindowManager;
import android.widget.Button;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.TextView;

import edu.hitsz.R;

/** 游戏内共用的弹窗容器，由调用页面绑定结算、匹配或确认操作。 */
final class GameDialog extends Dialog {
    final Button secondary;
    final Button primary;
    private final Button cloudUpload;
    private final TextView message;
    private final EditText playerName;
    private final boolean messageOnly;

    GameDialog(Activity activity, int title, int secondaryLabel, int primaryLabel) {
        this(activity, title, secondaryLabel, primaryLabel, false);
    }

    static GameDialog forResult(Activity activity, View.OnClickListener restart) {
        GameDialog dialog = new GameDialog(activity, R.string.game_over_title,
                R.string.return_to_menu, R.string.rank_save_result, true);
        dialog.findViewById(R.id.dialog_restart).setOnClickListener(restart);
        return dialog;
    }

    static GameDialog forStatus(Activity activity, int title, int actionLabel) {
        GameDialog dialog = new GameDialog(activity, title, R.string.dialog_cancel, actionLabel);
        dialog.secondary.setVisibility(View.GONE);
        LinearLayout.LayoutParams params = (LinearLayout.LayoutParams) dialog.primary.getLayoutParams();
        params.setMarginStart(0);
        params.width = LinearLayout.LayoutParams.WRAP_CONTENT;
        params.weight = 0;
        dialog.primary.setLayoutParams(params);
        return dialog;
    }

    static GameDialog forMessage(Activity activity, CharSequence text) {
        GameDialog dialog = new GameDialog(activity, 0, 0, 0);
        dialog.setMessage(text);
        return dialog;
    }

    private GameDialog(Activity activity, int title, int secondaryLabel, int primaryLabel,
                       boolean resultActions) {
        super(activity);
        messageOnly = primaryLabel == 0;
        requestWindowFeature(Window.FEATURE_NO_TITLE);
        setContentView(R.layout.dialog_game);
        float density = getContext().getResources().getDisplayMetrics().density;
        findViewById(R.id.dialog_panel).setBackground(new GameDialogPanel(density, messageOnly ? 84 : 160));
        TextView heading = findViewById(R.id.dialog_title);
        message = findViewById(R.id.dialog_message);
        if (title == 0) {
            heading.setVisibility(View.GONE);
            LinearLayout.LayoutParams params = (LinearLayout.LayoutParams) message.getLayoutParams();
            params.topMargin = 0;
            message.setLayoutParams(params);
        } else {
            heading.setText(title);
            heading.setAccessibilityHeading(true);
        }
        playerName = findViewById(R.id.dialog_player_name);
        findViewById(R.id.dialog_actions).setVisibility(resultActions || messageOnly ? View.GONE : View.VISIBLE);
        findViewById(R.id.dialog_result_actions).setVisibility(resultActions ? View.VISIBLE : View.GONE);
        secondary = findViewById(resultActions ? R.id.dialog_result_menu : R.id.dialog_secondary);
        primary = findViewById(resultActions ? R.id.dialog_result_save : R.id.dialog_primary);
        cloudUpload = findViewById(resultActions ? R.id.dialog_result_upload : R.id.dialog_match_upload);
        if (!messageOnly) {
            secondary.setText(secondaryLabel);
            secondary.setOnClickListener(view -> dismiss());
            primary.setText(primaryLabel);
        }
        setCanceledOnTouchOutside(false);
    }

    void setHeadingColor(int colorResource) {
        TextView heading = findViewById(R.id.dialog_title);
        heading.setTextColor(getContext().getColor(colorResource));
    }

    void showCloudUpload(View.OnClickListener upload) {
        cloudUpload.setVisibility(View.VISIBLE);
        cloudUpload.setOnClickListener(upload);
    }

    void setResultActionsEnabled(boolean enabled) {
        primary.setEnabled(enabled);
        secondary.setEnabled(enabled);
        cloudUpload.setEnabled(enabled);
        findViewById(R.id.dialog_restart).setEnabled(enabled);
    }

    void setMessage(CharSequence text) {
        message.setText(text);
        message.setVisibility(View.VISIBLE);
    }

    void addLobbyDetails() {
        LinearLayout content = (LinearLayout) message.getParent();
        View details = getLayoutInflater().inflate(R.layout.dialog_lobby, content, false);
        content.addView(details, content.indexOfChild(message) + 1);
    }

    EditText showPlayerNameInput() {
        playerName.setVisibility(View.VISIBLE);
        playerName.requestFocus();
        return playerName;
    }

    @Override
    protected void onStart() {
        super.onStart();
        Window window = getWindow();
        if (window == null) return;
        float density = getContext().getResources().getDisplayMetrics().density;
        int screenWidthDp = getContext().getResources().getConfiguration().screenWidthDp;
        window.setBackgroundDrawable(new ColorDrawable(Color.TRANSPARENT));
        int maxWidthDp = messageOnly ? 240 : 320;
        window.setLayout(Math.round(Math.min(screenWidthDp - 32, maxWidthDp) * density),
                WindowManager.LayoutParams.WRAP_CONTENT);
        window.addFlags(WindowManager.LayoutParams.FLAG_DIM_BEHIND);
        window.setDimAmount(.64f);
        window.setSoftInputMode(WindowManager.LayoutParams.SOFT_INPUT_ADJUST_RESIZE
                | WindowManager.LayoutParams.SOFT_INPUT_STATE_ALWAYS_HIDDEN);
    }
}
