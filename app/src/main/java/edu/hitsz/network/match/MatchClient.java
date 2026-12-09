package edu.hitsz.network.match;

import android.os.Handler;
import android.os.Looper;

import org.json.JSONException;
import org.json.JSONObject;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.TimeUnit;

import okhttp3.OkHttpClient;
import okhttp3.Request;
import okhttp3.Response;
import okhttp3.WebSocket;
import okhttp3.WebSocketListener;

/** Main-thread session state around OkHttp's asynchronous WebSocket. */
public final class MatchClient implements AutoCloseable {
    public enum Outcome { WIN, LOSS, DRAW }

    public interface Listener {
        default void onWaiting() {}
        void onMatchStarted(String opponentName);
        default void onOpponentScore(int score, boolean opponentDead) {}
        default void onMatchResult(int score, int opponentScore, Outcome outcome) {}
        void onMatchDisconnected(boolean opponentLeft);
    }

    private static final OkHttpClient HTTP = new OkHttpClient.Builder()
            .pingInterval(20, TimeUnit.SECONDS)
            .build();
    private static final Map<String, MatchClient> PENDING_HANDOFFS = new HashMap<>();
    private static final long HANDOFF_TIMEOUT_MS = 10_000L;

    private final Handler mainHandler = new Handler(Looper.getMainLooper());
    private Listener listener;
    private WebSocket socket;
    private boolean connected;
    private boolean closed;
    private boolean dead;
    private String matchId;
    private String playerId;
    private String opponentId;
    private String opponentName;
    private int opponentScore;
    private boolean opponentDead;
    private boolean opponentLeft;

    public MatchClient(Listener listener) {
        this.listener = listener;
    }

    // Keep the same socket while Android starts the game activity.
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

    public void attachToMatch(Listener listener) {
        this.listener = listener;
        listener.onMatchStarted(opponentName);
        if (closed) listener.onMatchDisconnected(opponentLeft);
        else listener.onOpponentScore(opponentScore, opponentDead);
    }

    public static boolean isValidUrl(String url) {
        if (!url.startsWith("ws://") && !url.startsWith("wss://")) return false;
        try {
            new Request.Builder().url(url).build();
            return true;
        } catch (IllegalArgumentException invalidUrl) {
            return false;
        }
    }

    public void join(String url, String name, String difficulty) {
        if (socket != null || closed) return;
        socket = HTTP.newWebSocket(new Request.Builder().url(url).build(), new WebSocketListener() {
            @Override
            public void onOpen(WebSocket webSocket, Response response) {
                mainHandler.post(() -> {
                    if (closed) return;
                    connected = true;
                    try {
                        send(MatchMessage.join(name, difficulty));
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
        try {
            send(MatchMessage.score(type, matchId, score));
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
                case MatchMessage.START:
                    if (matchId != null) break;
                    JSONObject opponent = fields.getJSONObject("opponent");
                    matchId = fields.getString("matchId");
                    playerId = fields.getString("playerId");
                    opponentId = opponent.getString("id");
                    opponentName = opponent.getString("name");
                    if (listener != null) listener.onMatchStarted(opponentName);
                    break;
                case MatchMessage.SCORE:
                case MatchMessage.DEAD:
                    if (matches(fields) && opponentId.equals(fields.getString("playerId"))) {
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
                    Listener receiver = listener;
                    close();
                    if (receiver != null) receiver.onMatchResult(score, opponentScore, outcome);
                    break;
                case MatchMessage.MATCH_ABORTED:
                    if (matches(fields)) disconnect(true);
                    break;
                case MatchMessage.ERROR:
                    disconnect(false);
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
