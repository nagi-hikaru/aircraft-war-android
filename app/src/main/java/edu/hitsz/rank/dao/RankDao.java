package edu.hitsz.rank.dao;

import java.util.List;

import edu.hitsz.rank.Rank;

public interface RankDao {
    List<Rank> list();
    void insert(Rank rank);
    boolean delete(String id);
}
