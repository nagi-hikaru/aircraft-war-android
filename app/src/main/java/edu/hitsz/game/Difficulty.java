package edu.hitsz.game;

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
