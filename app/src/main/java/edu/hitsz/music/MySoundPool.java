package edu.hitsz.music;

import android.content.Context;
import android.media.AudioAttributes;
import android.media.SoundPool;
import android.util.Log;

import java.util.HashSet;
import java.util.Set;

import edu.hitsz.R;

/** 在本局音频线程控制一局游戏的短音效播放。 */
public final class MySoundPool {
    private final SoundPool pool;
    private final float volume;
    private final Set<Integer> loaded = new HashSet<>();
    private final int hitId;
    private final int supplyId;
    private final int bombId;
    private final int gameOverId;

    public MySoundPool(Context context) {
        volume = GameAudioSettings.playbackVolume(context, GameAudioSettings.Volume.EFFECTS);
        AudioAttributes attributes = new AudioAttributes.Builder()
                .setUsage(AudioAttributes.USAGE_GAME)
                .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                .build();
        pool = new SoundPool.Builder()
                .setAudioAttributes(attributes)
                .setMaxStreams(4)
                .build();
        pool.setOnLoadCompleteListener((soundPool, sampleId, status) -> {
            if (status == 0) loaded.add(sampleId);
        });
        hitId = pool.load(context, R.raw.bullet_hit, 1);
        supplyId = pool.load(context, R.raw.get_supply, 1);
        bombId = pool.load(context, R.raw.bomb_explosion, 1);
        gameOverId = pool.load(context, R.raw.game_over, 1);
    }

    public void playHit() {
        play(hitId, "hit");
    }

    public void playSupply(boolean bomb) {
        play(bomb ? bombId : supplyId, bomb ? "bomb" : "supply");
    }

    public void playGameOver() {
        play(gameOverId, "game_over");
    }

    public void pause() {
        pool.autoPause();
    }

    public void release() {
        pool.setOnLoadCompleteListener(null);
        pool.release();
    }

    private void play(int sampleId, String effect) {
        if (volume > 0f && loaded.contains(sampleId) && pool.play(sampleId, volume, volume, 1, 0, 1f) != 0) {
            Log.d("AircraftWar", "SFX: " + effect);
        }
    }
}
