package edu.hitsz.music;

import android.content.Context;
import android.os.Handler;
import android.os.HandlerThread;
import android.util.Log;

import edu.hitsz.game.Difficulty;

/**
 * 一局游戏共用一个音频线程。主线程提交生命周期变化，逻辑线程提交游戏事件。
 * 播放器及其播放状态只在这个线程读写，调用方无需等待音频操作完成。
 */
public final class AudioManager {
    private final HandlerThread audioThread = new HandlerThread("aircraft-war-audio");
    private final Handler handler;
    // 只在持有本对象的锁时读写，确保关闭后不会再有任务排到释放操作之后。
    private boolean released;

    // 以下字段只由音频线程访问。
    private MyMediaPlayer music;
    private MySoundPool effects;
    private boolean enabled;
    private boolean playing;

    public AudioManager(Context context, Difficulty difficulty, boolean audioEnabled) {
        // 异步初始化只持有应用上下文，避免延长旧游戏页面的生命周期。
        Context app = context.getApplicationContext();
        audioThread.start();
        handler = new Handler(audioThread.getLooper());
        // 先排队初始化，后续的播放命令会在同一个 Looper 中按顺序执行。
        handler.post(() -> {
            enabled = audioEnabled;
            try {
                // 在音频线程注册样本加载回调，已加载集合也由该线程维护。
                effects = new MySoundPool(app);
            } catch (RuntimeException error) {
                Log.e("AircraftWar", "无法初始化游戏音效", error);
            }
            try {
                // 首次准备曲目可能耗时，放在倒计时期间完成。
                music = new MyMediaPlayer(app, difficulty);
            } catch (RuntimeException error) {
                Log.e("AircraftWar", "无法初始化背景音乐", error);
            }
        });
    }

    private synchronized void post(Runnable command) {
        if (!released) handler.post(command);
    }

    public void resume() {
        post(() -> {
            // 静音时也记住游戏正在进行，取消静音后即可恢复正确曲目。
            playing = true;
            updatePlayback();
        });
    }

    public void pause() {
        post(() -> {
            playing = false;
            updatePlayback();
        });
    }

    public void setEnabled(boolean enabled) {
        post(() -> {
            this.enabled = enabled;
            updatePlayback();
        });
    }

    private void updatePlayback() {
        if (enabled && playing) {
            if (music != null) music.resume();
        } else {
            if (music != null) music.pause();
            // 暂停时打断短音效，恢复游戏时不补播之前的命中声。
            if (effects != null) effects.pause();
        }
    }

    public void setBossActive(boolean active) {
        post(() -> {
            // 静音期间仍记录 Boss 是否在场，恢复时由播放器选曲。
            if (music != null) music.setBossActive(active);
        });
    }

    public void playHit() {
        post(() -> {
            if (enabled && playing && effects != null) effects.playHit();
        });
    }

    public void playSupply(boolean bomb) {
        post(() -> {
            if (enabled && playing && effects != null) effects.playSupply(bomb);
        });
    }

    public void playGameOver() {
        post(() -> {
            // 结算发生在游戏暂停之后，结束提示音只受全局声音开关控制。
            if (enabled && effects != null) effects.playGameOver();
        });
    }

    /** 停止接收事件，丢弃未播放的声音，等正在执行的操作返回后再释放资源。 */
    public synchronized void release() {
        if (released) return;
        released = true;
        handler.removeCallbacksAndMessages(null);
        handler.post(() -> {
            try {
                if (music != null) music.release();
            } finally {
                if (effects != null) effects.release();
            }
        });
        // 释放任务已经入队，安全退出会执行它，主线程无需 join。
        audioThread.quitSafely();
    }
}
