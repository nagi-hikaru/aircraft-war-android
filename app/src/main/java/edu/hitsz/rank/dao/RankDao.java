package edu.hitsz.rank.dao;

import java.util.List;

import edu.hitsz.game.Difficulty;
import edu.hitsz.rank.Rank;

/** 本地成绩按难度和用户名唯一，读写操作由 RankStore 在后台串行执行。 */
public interface RankDao {
    /** 按分数降序排列，同分时先取得该成绩的玩家在前。 */
    List<Rank> list(Difficulty difficulty);

    /** 仅在首次记录或刷新该难度的最高分时返回 true。 */
    boolean saveBest(Rank rank);

    boolean delete(String id);
}
