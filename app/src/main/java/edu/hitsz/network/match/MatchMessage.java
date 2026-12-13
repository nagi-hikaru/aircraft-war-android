package edu.hitsz.network.match;

import org.json.JSONException;
import org.json.JSONObject;

/** 联机协议的消息名称与 JSON 编解码入口。 */
final class MatchMessage {
    static final String JOIN = "JOIN";
    static final String CREATE_ROOM = "CREATE_ROOM";
    static final String JOIN_ROOM = "JOIN_ROOM";
    static final String ROOM_CREATED = "ROOM_CREATED";
    static final String ROOM_UPDATE = "ROOM_UPDATE";
    static final String ROOM_CLOSED = "ROOM_CLOSED";
    static final String START_ROOM = "START_ROOM";
    static final String LEAVE_ROOM = "LEAVE_ROOM";
    static final String ROOM_AWAY = "ROOM_AWAY";
    static final String ROOM_BACK = "ROOM_BACK";
    static final String WAITING = "WAITING";
    static final String START = "START";
    static final String SCORE = "SCORE";
    static final String DEAD = "DEAD";
    static final String RESULT = "RESULT";
    static final String REMATCH = "REMATCH";
    static final String CANCEL_REMATCH = "CANCEL_REMATCH";
    static final String MATCH_ABORTED = "MATCH_ABORTED";
    static final String ERROR = "ERROR";

    final String type;
    final JSONObject fields;

    MatchMessage(String text) throws JSONException {
        fields = new JSONObject(text);
        type = fields.getString("type");
    }

    static String request(String type, String name, String difficulty, String roomCode) throws JSONException {
        return new JSONObject().put("type", type).put("name", name)
                .put("difficulty", difficulty).put("roomCode", roomCode).toString();
    }

    static String inMatch(String type, String matchId, Integer score) throws JSONException {
        return new JSONObject().put("type", type).put("matchId", matchId)
                .put("score", score).toString();
    }
}
