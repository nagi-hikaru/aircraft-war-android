package edu.hitsz.rank;

public final class Rank {
    public final String id;
    public final String name;
    public final int score;
    public final long createdAt;

    public Rank(String id, String name, int score, long createdAt) {
        this.id = id;
        this.name = name;
        this.score = score;
        this.createdAt = createdAt;
    }
}
