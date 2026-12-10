package edu.hitsz.game;

/** 难度标识用于读取游戏参数、页面跳转及客户端与服务器之间的通信。 */
public enum Difficulty {
    EASY("easy"),
    MEDIUM("medium"),
    HELL("hell");

    public static final String EXTRA = "difficulty";
    public final String key;

    Difficulty(String key) {
        this.key = key;
    }

    public static Difficulty fromKey(String key) {
        for (Difficulty difficulty : values()) {
            if (difficulty.key.equals(key)) return difficulty;
        }
        return EASY;
    }
}
