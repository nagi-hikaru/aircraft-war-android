package edu.hitsz.utils;

import android.content.Context;
import android.content.SharedPreferences;

/** 使用应用私有设置保存本机的用户名。 */
public final class PlayerSettings {
    private static final String PLAYER_NAME = "player_name";

    private PlayerSettings() {}

    public static String getName(Context context) {
        return preferences(context).getString(PLAYER_NAME, "").trim();
    }

    public static void setName(Context context, String name) {
        preferences(context).edit().putString(PLAYER_NAME, name).apply();
    }

    private static SharedPreferences preferences(Context context) {
        return context.getSharedPreferences("player_settings", Context.MODE_PRIVATE);
    }
}
