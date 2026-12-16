package edu.hitsz.music;

import android.content.Context;
import android.media.MediaPlayer;
import android.util.Log;

import edu.hitsz.R;
import edu.hitsz.game.Difficulty;

/** 在本局音频线程管理一局游戏的普通关卡与 Boss 循环音乐。 */
public final class MyMediaPlayer {
    private final MediaPlayer normalPlayer;
    private final MediaPlayer bossPlayer;
    private final String normalTrackName;
    private boolean bossActive;
    private boolean resumed;
    private MediaPlayer playing;

    public MyMediaPlayer(Context context, Difficulty difficulty) {
        int normalTrack = backgroundForDifficulty(difficulty);
        normalTrackName = context.getResources().getResourceEntryName(normalTrack);
        float volume = GameAudioSettings.playbackVolume(context, GameAudioSettings.Volume.MUSIC);
        normalPlayer = createLoop(context, normalTrack, volume);
        bossPlayer = createLoop(context, R.raw.bgm_boss, volume);
    }

    private static int backgroundForDifficulty(Difficulty difficulty) {
        switch (difficulty) {
            case MEDIUM:
                return R.raw.bgm_medium;
            case HELL:
                return R.raw.bgm_hell;
            default:
                return R.raw.bgm_easy;
        }
    }

    public void setBossActive(boolean active) {
        bossActive = active;
        updatePlayback();
    }

    public void resume() {
        resumed = true;
        updatePlayback();
    }

    public void pause() {
        resumed = false;
        updatePlayback();
    }

    public void release() {
        if (normalPlayer != null) normalPlayer.release();
        if (bossPlayer != null) bossPlayer.release();
    }

    private void updatePlayback() {
        MediaPlayer selected = resumed ? (bossActive ? bossPlayer : normalPlayer) : null;
        if (playing == selected) return;

        if (playing != null) playing.pause();
        playing = null;
        if (selected != null) {
            selected.start();
            playing = selected;
            Log.d("AircraftWar", "BGM: " + (bossActive ? "bgm_boss" : normalTrackName));
        }
    }

    private static MediaPlayer createLoop(Context context, int resource, float volume) {
        MediaPlayer player = MediaPlayer.create(context, resource);
        if (player != null) {
            player.setLooping(true);
            player.setVolume(volume, volume);
        }
        return player;
    }
}
