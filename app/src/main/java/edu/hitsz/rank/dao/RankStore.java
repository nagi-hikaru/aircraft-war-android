package edu.hitsz.rank.dao;

import android.content.Context;

import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

/** 提供本地排行榜数据访问，并在单线程执行器上顺序处理数据库任务。 */
public final class RankStore {
    private static final ExecutorService IO = Executors.newSingleThreadExecutor();
    private static RankDao dao;

    private RankStore() {}

    public static synchronized RankDao get(Context context) {
        if (dao == null) dao = new SqliteRankDao(context);
        return dao;
    }

    public static void execute(Runnable task) {
        IO.execute(task);
    }
}
