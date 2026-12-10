package edu.hitsz.rank.dao;

import android.content.Context;
import android.content.ContentValues;
import android.database.Cursor;
import android.database.DatabaseUtils;
import android.database.sqlite.SQLiteDatabase;

import java.util.ArrayList;
import java.util.List;

import edu.hitsz.game.Difficulty;
import edu.hitsz.rank.Rank;

final class SqliteRankDao implements RankDao {
    private static final String[] COLUMNS = {"id", "name", "score", "created_at"};
    private static final String ORDER = "score DESC, created_at ASC, id ASC";
    private static final String PLAYER = "difficulty = ? AND name = ?";
    private final RankDbHelper helper;

    SqliteRankDao(Context context) {
        helper = new RankDbHelper(context);
    }

    @Override
    public List<Rank> list(Difficulty difficulty) {
        List<Rank> ranks = new ArrayList<>();
        try (Cursor cursor = helper.getReadableDatabase().query(
                RankDbHelper.TABLE, COLUMNS, "difficulty = ?", new String[]{difficulty.key},
                null, null, ORDER)) {
            while (cursor.moveToNext()) {
                ranks.add(new Rank(cursor.getString(0), cursor.getString(1),
                        cursor.getLong(2), cursor.getLong(3), difficulty));
            }
        }
        return ranks;
    }

    @Override
    public boolean saveBest(Rank rank) {
        SQLiteDatabase db = helper.getWritableDatabase();
        ContentValues values = RankDbHelper.valuesFor(rank);
        String difficulty = rank.difficulty.key;
        // 在同一事务内更新最高分或补录首次成绩，保持每个用户名和难度组合唯一。
        db.beginTransaction();
        try {
            boolean saved = db.update(RankDbHelper.TABLE, values, PLAYER + " AND score < ?",
                    new String[]{difficulty, rank.name, String.valueOf(rank.score)}) > 0;
            if (!saved && DatabaseUtils.queryNumEntries(db, RankDbHelper.TABLE, PLAYER,
                    new String[]{difficulty, rank.name}) == 0) {
                db.insertOrThrow(RankDbHelper.TABLE, null, values);
                saved = true;
            }
            db.setTransactionSuccessful();
            return saved;
        } finally {
            db.endTransaction();
        }
    }

    @Override
    public boolean delete(String id) {
        return helper.getWritableDatabase().delete(
                RankDbHelper.TABLE, "id = ?", new String[]{id}) > 0;
    }
}
