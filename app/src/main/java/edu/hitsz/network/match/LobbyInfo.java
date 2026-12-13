package edu.hitsz.network.match;

import org.json.JSONException;
import org.json.JSONObject;

import edu.hitsz.game.Difficulty;

/** 服务端下发的好友房间快照。房间码保留前导零。 */
public final class LobbyInfo {
    public final String roomCode;
    public final Difficulty difficulty;
    public final String host;
    public final String guest;
    public final boolean guestAway;

    LobbyInfo(JSONObject fields) throws JSONException {
        roomCode = fields.getString("roomCode");
        difficulty = Difficulty.fromKey(fields.getString("difficulty"));
        host = fields.getString("host");
        guest = fields.optString("guest");
        guestAway = fields.optBoolean("guestAway");
    }
}
