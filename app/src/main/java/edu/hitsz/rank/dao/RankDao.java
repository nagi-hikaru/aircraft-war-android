package edu.hitsz.rank.dao;

import java.util.List;

import edu.hitsz.game.Difficulty;
import edu.hitsz.rank.Rank;

public interface RankDao {
    List<Rank> list(Difficulty difficulty);
    boolean saveBest(Rank rank);
    boolean delete(String id);
}
