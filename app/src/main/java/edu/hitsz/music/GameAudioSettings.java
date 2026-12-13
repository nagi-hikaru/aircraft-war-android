package edu.hitsz.music;

import android.content.Context;
import android.content.SharedPreferences;

/** 静音开关独立于三路音量，重新开启声音时沿用玩家的音量设置。 */
public final class GameAudioSettings {
    private static final String KEY = "enabled";

    public enum Volume {
        MASTER("master_volume"), MUSIC("music_volume"), EFFECTS("effects_volume");

        private final String key;

        Volume(String key) {
            this.key = key;
        }
    }

    private GameAudioSettings() {}

    public static boolean isEnabled(Context context) {
        return preferences(context).getBoolean(KEY, true);
    }

    public static void setEnabled(Context context, boolean enabled) {
        preferences(context).edit().putBoolean(KEY, enabled).apply();
    }

    public static int getVolume(Context context, Volume channel) {
        return preferences(context).getInt(channel.key, 100);
    }

    public static void setVolume(Context context, Volume channel, int percent) {
        int volume = Math.max(0, Math.min(100, percent));
        preferences(context).edit().putInt(channel.key, volume).apply();
    }

    static float playbackVolume(Context context, Volume channel) {
        return getVolume(context, Volume.MASTER) / 100f * (getVolume(context, channel) / 100f);
    }

    private static SharedPreferences preferences(Context context) {
        return context.getSharedPreferences("game_audio", Context.MODE_PRIVATE);
    }
}
