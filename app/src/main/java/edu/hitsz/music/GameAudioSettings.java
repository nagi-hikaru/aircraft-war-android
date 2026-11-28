package edu.hitsz.music;

import android.content.Context;
import android.content.SharedPreferences;

public final class GameAudioSettings {
    private static final String KEY = "enabled";

    private GameAudioSettings() {}

    public static boolean isEnabled(Context context) {
        return preferences(context).getBoolean(KEY, true);
    }

    public static void setEnabled(Context context, boolean enabled) {
        preferences(context).edit().putBoolean(KEY, enabled).apply();
    }

    private static SharedPreferences preferences(Context context) {
        return context.getSharedPreferences("game_audio", Context.MODE_PRIVATE);
    }
}
