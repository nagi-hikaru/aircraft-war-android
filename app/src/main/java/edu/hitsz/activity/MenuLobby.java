package edu.hitsz.activity;

import android.app.Activity;
import android.content.ClipData;
import android.content.ClipboardManager;
import android.content.Intent;
import android.os.Build;
import android.text.InputFilter;
import android.text.InputType;
import android.view.Gravity;
import android.view.inputmethod.EditorInfo;
import android.widget.EditText;
import android.widget.TextView;
import android.widget.Toast;

import java.util.function.Consumer;

import edu.hitsz.R;
import edu.hitsz.game.Difficulty;
import edu.hitsz.network.match.LobbyInfo;
import edu.hitsz.network.match.MatchClient;
import edu.hitsz.utils.PlayerSettings;

/** 管理好友房间，直到服务端确认开局并把连接交给游戏页。 */
final class MenuLobby implements MatchClient.Listener {
    private final Activity activity;
    private final Consumer<Intent> launchGame;
    private GameDialog dialog;
    private MatchClient client;
    private LobbyInfo room;
    private boolean host;
    private boolean background;

    MenuLobby(Activity activity, Consumer<Intent> launchGame) {
        this.activity = activity;
        this.launchGame = launchGame;
    }

    void promptCode() {
        GameDialog entry = new GameDialog(activity, R.string.lobby_join,
                R.string.dialog_cancel, R.string.lobby_join);
        EditText input = entry.showPlayerNameInput();
        input.setInputType(InputType.TYPE_CLASS_NUMBER);
        input.setFilters(new InputFilter[]{new InputFilter.LengthFilter(6)});
        input.setHint(R.string.room_hint);
        input.setGravity(Gravity.CENTER);
        input.setImeOptions(EditorInfo.IME_ACTION_DONE);
        input.setOnEditorActionListener((v, action, event) -> {
            if (action != EditorInfo.IME_ACTION_DONE) return false;
            entry.primary.performClick();
            return true;
        });
        entry.primary.setOnClickListener(view -> {
            String code = input.getText().toString();
            if (!code.matches("[0-9]{6}")) {
                input.setError(activity.getString(R.string.room_hint));
                return;
            }
            connect(false);
            client.joinRoom(PlayerSettings.getName(activity), code);
        });
        show(entry);
    }

    void create(Difficulty difficulty, String name) {
        connect(true);
        client.createRoom(name, difficulty);
    }

    private void connect(boolean hosting) {
        host = hosting;
        client = new MatchClient(this);
        GameDialog pending = GameDialog.forStatus(activity, 0, R.string.dialog_cancel);
        pending.setMessage(activity.getString(R.string.match_connecting));
        pending.primary.setOnClickListener(view -> close());
        show(pending);
    }

    @Override
    public void onRoomUpdated(LobbyInfo info) {
        boolean first = room == null;
        boolean left = !first && !room.guest.isEmpty() && info.guest.isEmpty();
        room = info;
        if (first) {
            GameDialog details = host
                    ? new GameDialog(activity, R.string.room_title, R.string.room_disband, R.string.room_start)
                    : GameDialog.forStatus(activity, R.string.room_title, R.string.room_leave);
            details.addLobbyDetails();
            TextView code = details.findViewById(R.id.room_code);
            code.setText(info.roomCode);
            details.findViewById(R.id.room_copy).setOnClickListener(v -> copyCode(info.roomCode));
            details.secondary.setOnClickListener(v -> close());
            details.primary.setOnClickListener(v -> {
                if (!host) {
                    close();
                    return;
                }
                details.primary.setEnabled(false);
                client.startRoom();
            });
            show(details);
        }

        TextView difficulty = dialog.findViewById(R.id.room_difficulty);
        difficulty.setText(info.difficulty == Difficulty.HELL ? R.string.difficulty_hell
                : info.difficulty == Difficulty.MEDIUM ? R.string.difficulty_medium : R.string.difficulty_easy);
        TextView owner = dialog.findViewById(R.id.room_host);
        TextView guest = dialog.findViewById(R.id.room_guest);
        TextView status = dialog.findViewById(R.id.room_status);
        owner.setText(info.host);
        guest.setText(info.guest.isEmpty() ? activity.getString(R.string.room_open) : info.guest);
        status.setText(!host ? R.string.room_waiting : info.guestAway
                ? R.string.room_away : R.string.room_lifetime);
        if (host) {
            boolean ready = !info.guest.isEmpty() && !info.guestAway;
            dialog.primary.setEnabled(ready);
            dialog.primary.setAlpha(ready ? 1f : .45f);
            if (left) Toast.makeText(activity, R.string.room_guest_left, Toast.LENGTH_SHORT).show();
        } else if (first && background) {
            client.setGuestAway(true);
        }
    }

    private void copyCode(String code) {
        ClipboardManager clipboard = activity.getSystemService(ClipboardManager.class);
        clipboard.setPrimaryClip(ClipData.newPlainText(activity.getString(R.string.room_code), code));
        if (Build.VERSION.SDK_INT < 33) {
            Toast.makeText(activity, R.string.room_copied, Toast.LENGTH_SHORT).show();
        }
    }

    // 房主可切到聊天应用分享房间码。队员暂离时让服务端阻止开局。
    void setBackground(boolean value) {
        if (background == value) return;
        background = value;
        if (!host && room != null) client.setGuestAway(value);
    }

    @Override
    public void onMatchStarted(String opponentName, Difficulty difficulty) {
        if (background) {
            fail(R.string.match_left_in_background);
            return;
        }
        String token = client.prepareHandoff();
        client = null;
        close();
        launchGame.accept(new Intent(activity, GameActivity.class)
                .putExtra(Difficulty.EXTRA, difficulty.key)
                .putExtra(GameActivity.EXTRA_FRIEND_MATCH, true)
                .putExtra(GameActivity.EXTRA_MATCH_TOKEN, token));
    }

    @Override
    public void onMatchDisconnected(boolean opponentLeft) {
        fail(room == null ? R.string.match_connection_failed : R.string.match_connection_lost);
    }

    @Override
    public void onRoomError(String reason) {
        switch (reason) {
            case "guest_not_ready":
                Toast.makeText(activity, R.string.room_not_ready, Toast.LENGTH_SHORT).show();
                break;
            case "room_not_found": fail(R.string.room_not_found); break;
            case "room_full": fail(R.string.room_full); break;
            case "room_expired": fail(R.string.room_expired); break;
            case "host_left": fail(R.string.room_closed); break;
            case "not_host": fail(R.string.room_not_host); break;
            case "room_unavailable": fail(R.string.room_unavailable); break;
            default: fail(R.string.room_error);
        }
    }

    private void fail(int message) {
        close();
        if (activity.isFinishing() || activity.isDestroyed()) return;
        GameDialog error = GameDialog.forStatus(activity, 0, R.string.room_ok);
        error.setMessage(activity.getString(message));
        error.primary.setOnClickListener(v -> close());
        show(error);
    }

    private void show(GameDialog next) {
        if (dialog != null) dialog.dismiss();
        dialog = next;
        next.setOnCancelListener(ignored -> {
            if (dialog == next) close();
        });
        next.show();
        if (next.getWindow() != null) next.getWindow().setDimAmount(.42f);
    }

    void close() {
        if (client != null) client.leaveRoom();
        client = null;
        room = null;
        if (dialog != null) dialog.dismiss();
        dialog = null;
    }
}
