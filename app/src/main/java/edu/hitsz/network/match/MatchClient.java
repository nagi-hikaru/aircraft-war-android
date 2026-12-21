package edu.hitsz.network.match;

import android.os.Handler;
import android.os.Looper;

import org.json.JSONException;
import org.json.JSONObject;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

import edu.hitsz.BuildConfig;
import edu.hitsz.game.Difficulty;
import edu.hitsz.network.NetworkClient;
import okhttp3.Request;
import okhttp3.Response;
import okhttp3.WebSocket;
import okhttp3.WebSocketListener;

/** 将 OkHttp 的异步 WebSocket 回调转入主线程，统一维护连接和对局状态。 */
public final class MatchClient implements AutoCloseable {
    public enum Outcome { WIN, LOSS, DRAW }

    public interface Listener {
        default void onWaiting() {}
        default void onRoomUpdated(LobbyInfo info) {}
        default void onRoomError(String reason) { onMatchDisconnected(false); }
        void onMatchStarted(String opponentName, Difficulty difficulty);
        default void onOpponentScore(int score, boolean opponentDead) {}
        default void onMatchResult(int score, int opponentScore, Outcome outcome) {}
        void onMatchDisconnected(boolean opponentLeft);
    }

    private static final Map<String, MatchClient> PENDING_HANDOFFS = new HashMap<>();
    private static final long HANDOFF_TIMEOUT_MS = 10_000L;

    private final Handler mainHandler = new Handler(Looper.getMainLooper());
    private Listener listener;
    private WebSocket socket;
    private boolean connected;
    private boolean closed;
    private boolean dead;
    private boolean rematchRequested;
    private String matchId;
    private Difficulty difficulty;
    private String playerId;
    private String opponentId;
    private String opponentName;
    private int opponentScore;
    private boolean opponentDead;
    private boolean opponentLeft;

    public MatchClient(Listener listener) {
        this.listener = listener;
    }

    /** 用一次性令牌将连接交给游戏页，超时未接收时关闭连接。 */
    public String prepareHandoff() {
        String token = UUID.randomUUID().toString();
        listener = null;
        PENDING_HANDOFFS.put(token, this);
        mainHandler.postDelayed(() -> {
            MatchClient pending = PENDING_HANDOFFS.remove(token);
            if (pending != null) pending.close();
        }, HANDOFF_TIMEOUT_MS);
        return token;
    }

    public static MatchClient takeHandoff(String token) {
        return PENDING_HANDOFFS.remove(token);
    }

    /** 接回会话监听器，并补发页面交接期间记录的对手或断线状态。 */
    public void attachToMatch(Listener listener) {
        this.listener = listener;
        listener.onMatchStarted(opponentName, difficulty);
        if (closed) listener.onMatchDisconnected(opponentLeft);
        else listener.onOpponentScore(opponentScore, opponentDead);
    }

    private static boolean isValidUrl(String url) {
        if (!url.startsWith("wss://") && !(BuildConfig.DEBUG && url.startsWith("ws://"))) return false;
        try {
            new Request.Builder().url(url).build();
            return true;
        } catch (IllegalArgumentException invalidUrl) {
            return false;
        }
    }

    public void join(String name, Difficulty selected) {
        difficulty = selected;
        connect(MatchMessage.JOIN, name, selected.key, null);
    }

    public void createRoom(String name, Difficulty selected) {
        connect(MatchMessage.CREATE_ROOM, name, selected.key, null);
    }

    public void joinRoom(String name, String roomCode) {
        connect(MatchMessage.JOIN_ROOM, name, null, roomCode);
    }

    public void startRoom() {
        roomAction(MatchMessage.START_ROOM);
    }

    public void setGuestAway(boolean away) {
        roomAction(away ? MatchMessage.ROOM_AWAY : MatchMessage.ROOM_BACK);
    }

    public void leaveRoom() {
        listener = null;
        roomAction(MatchMessage.LEAVE_ROOM);
        close();
    }

    private void roomAction(String type) {
        if (!connected || closed || matchId != null) return;
        try {
            send(MatchMessage.request(type, null, null, null));
        } catch (JSONException invalidMessage) {
            disconnect(false);
        }
    }

    private void connect(String type, String name, String difficultyKey, String roomCode) {
        if (socket != null || closed) return;
        String url = BuildConfig.MATCH_SERVER_URL.trim();
        if (!isValidUrl(url)) {
            disconnect(false);
            return;
        }
        socket = NetworkClient.HTTP.newWebSocket(new Request.Builder().url(url).build(), new WebSocketListener() {
            @Override
            public void onOpen(WebSocket webSocket, Response response) {
                mainHandler.post(() -> {
                    if (closed) return;
                    connected = true;
                    try {
                        send(MatchMessage.request(type, name, difficultyKey, roomCode));
                    } catch (JSONException invalidMessage) {
                        disconnect(false);
                    }
                });
            }

            @Override
            public void onMessage(WebSocket webSocket, String text) {
                mainHandler.post(() -> receive(text));
            }

            @Override
            public void onClosing(WebSocket webSocket, int code, String reason) {
                webSocket.close(1000, null);
                mainHandler.post(() -> disconnect(false));
            }

            @Override
            public void onFailure(WebSocket webSocket, Throwable error, Response response) {
                mainHandler.post(() -> disconnect(false));
            }
        });
    }

    public void sendScore(int score) {
        sendScoreMessage(MatchMessage.SCORE, score);
    }

    public void sendDeath(int score) {
        sendScoreMessage(MatchMessage.DEAD, score);
        dead = true;
    }

    private void sendScoreMessage(String type, int score) {
        if (closed || matchId == null || dead) return;
        sendInMatch(type, score);
    }

    public void requestRematch() {
        if (closed || !dead || rematchRequested) return;
        rematchRequested = true;
        sendInMatch(MatchMessage.REMATCH, null);
    }

    public void cancelRematch() {
        listener = null;
        if (!closed) sendInMatch(MatchMessage.CANCEL_REMATCH, null);
        close();
    }

    private void sendInMatch(String type, Integer score) {
        try {
            send(MatchMessage.inMatch(type, matchId, score));
        } catch (JSONException invalidMessage) {
            disconnect(false);
        }
    }

    private void send(String message) {
        if (!socket.send(message)) disconnect(false);
    }

    private void receive(String text) {
        if (closed) return;
        try {
            MatchMessage message = new MatchMessage(text);
            JSONObject fields = message.fields;
            switch (message.type) {
                case MatchMessage.WAITING:
                    if (matchId == null && listener != null) listener.onWaiting();
                    break;
                case MatchMessage.ROOM_CREATED:
                case MatchMessage.ROOM_UPDATE:
                    if (matchId == null && listener != null) listener.onRoomUpdated(new LobbyInfo(fields));
                    break;
                case MatchMessage.ROOM_CLOSED:
                    if (listener != null) listener.onRoomError(fields.getString("reason"));
                    close();
                    break;
                case MatchMessage.START:
                    String nextId = fields.getString("matchId");
                    if (matchId != null && (!rematchRequested || matchId.equals(nextId))) break;
                    JSONObject opponent = fields.getJSONObject("opponent");
                    matchId = nextId;
                    rematchRequested = false;
                    dead = false;
                    opponentScore = 0;
                    opponentDead = false;
                    playerId = fields.getString("playerId");
                    opponentId = opponent.getString("id");
                    opponentName = opponent.getString("name");
                    // 旧版随机匹配服务没有 difficulty 字段，好友房间始终以服务端难度为准。
                    if (fields.has("difficulty")) difficulty = Difficulty.fromKey(fields.getString("difficulty"));
                    if (difficulty == null) throw new JSONException("Missing match difficulty");
                    if (listener != null) listener.onMatchStarted(opponentName, difficulty);
                    break;
                case MatchMessage.SCORE:
                case MatchMessage.DEAD:
                    if (matches(fields) && opponentId.equals(fields.getString("playerId"))) {
                        // SCORE 和 DEAD 都携带累计分数，重复收到相同分数时直接覆盖。
                        opponentScore = fields.getInt("score");
                        opponentDead |= MatchMessage.DEAD.equals(message.type);
                        if (listener != null) listener.onOpponentScore(opponentScore, opponentDead);
                    }
                    break;
                case MatchMessage.RESULT:
                    if (!matches(fields)) break;
                    JSONObject scores = fields.getJSONObject("scores");
                    Outcome outcome = fields.isNull("winnerId") ? Outcome.DRAW
                            : playerId.equals(fields.getString("winnerId")) ? Outcome.WIN : Outcome.LOSS;
                    int score = scores.getInt(playerId);
                    opponentScore = scores.getInt(opponentId);
                    // 游戏页决定是否为好友再战保留这条连接。
                    if (listener != null) listener.onMatchResult(score, opponentScore, outcome);
                    break;
                case MatchMessage.CANCEL_REMATCH:
                case MatchMessage.MATCH_ABORTED:
                    if (matches(fields)) disconnect(true);
                    break;
                case MatchMessage.ERROR:
                    if (matchId != null || listener == null) disconnect(false);
                    else listener.onRoomError(fields.getString("code"));
                    break;
            }
        } catch (JSONException invalidMessage) {
            disconnect(false);
        }
    }

    private boolean matches(JSONObject fields) {
        return matchId != null && matchId.equals(fields.optString("matchId"));
    }

    private void disconnect(boolean opponentLeft) {
        if (closed) return;
        this.opponentLeft = opponentLeft;
        Listener receiver = listener;
        close();
        if (receiver != null) receiver.onMatchDisconnected(opponentLeft);
    }

    @Override
    public void close() {
        listener = null;
        if (closed) return;
        closed = true;
        if (socket == null) return;
        if (connected) socket.close(1000, null);
        else socket.cancel();
        socket = null;
    }
}
