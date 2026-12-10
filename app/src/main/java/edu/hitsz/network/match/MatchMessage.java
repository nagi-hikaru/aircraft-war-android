package edu.hitsz.network.match;

import org.json.JSONException;
import org.json.JSONObject;

/** 联机协议的消息名称与 JSON 编解码入口。 */
final class MatchMessage {
    static final String JOIN = "JOIN";
    static final String WAITING = "WAITING";
    static final String START = "START";
    static final String SCORE = "SCORE";
    static final String DEAD = "DEAD";
    static final String RESULT = "RESULT";
    static final String MATCH_ABORTED = "MATCH_ABORTED";
    static final String ERROR = "ERROR";

    final String type;
    final JSONObject fields;

    MatchMessage(String text) throws JSONException {
        fields = new JSONObject(text);
        type = fields.getString("type");
    }

    static String join(String name, String difficulty) throws JSONException {
        return new JSONObject().put("type", JOIN).put("name", name)
                .put("difficulty", difficulty).toString();
    }

    static String score(String type, String matchId, int score) throws JSONException {
        return new JSONObject().put("type", type).put("matchId", matchId)
                .put("score", score).toString();
    }
}
