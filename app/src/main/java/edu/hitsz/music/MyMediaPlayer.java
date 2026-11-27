package edu.hitsz.music;

import android.content.Context;
import android.media.MediaPlayer;
import android.util.Log;

import edu.hitsz.R;

/** Controls the two looping tracks for one game. Call on the main thread. */
public final class MyMediaPlayer {
    private final MediaPlayer normalPlayer;
    private final MediaPlayer bossPlayer;
    private boolean bossActive;
    private boolean resumed;
    private MediaPlayer playing;

    public MyMediaPlayer(Context context) {
        normalPlayer = createLoop(context, R.raw.bgm);
        bossPlayer = createLoop(context, R.raw.bgm_boss);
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
            Log.d("AircraftWar", bossActive ? "BGM: boss" : "BGM: normal");
        }
    }

    private static MediaPlayer createLoop(Context context, int resource) {
        MediaPlayer player = MediaPlayer.create(context, resource);
        if (player != null) player.setLooping(true);
        return player;
    }
}
