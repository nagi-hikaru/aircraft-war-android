package edu.hitsz.rank;

import edu.hitsz.game.Difficulty;

public final class Rank {
    public final String id;
    public final String name;
    public final long score;
    public final long createdAt;
    public final Difficulty difficulty;

    public Rank(String id, String name, long score, long createdAt, Difficulty difficulty) {
        this.id = id;
        this.name = name;
        this.score = score;
        this.createdAt = createdAt;
        this.difficulty = difficulty;
    }
}
