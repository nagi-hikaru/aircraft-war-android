package edu.hitsz.rank.dao;

import android.content.Context;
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
                        cursor.getInt(2), cursor.getLong(3), difficulty));
            }
        }
        return ranks;
    }

    @Override
    public void insert(Rank rank) {
        SQLiteDatabase db = helper.getWritableDatabase();
        long inserted = db.insertWithOnConflict(RankDbHelper.TABLE, null,
                RankDbHelper.valuesFor(rank), SQLiteDatabase.CONFLICT_IGNORE);
        if (inserted == -1 && DatabaseUtils.queryNumEntries(db,
                RankDbHelper.TABLE, "id = ?", new String[]{rank.id}) == 0) {
            throw new IllegalStateException("Cannot save rank " + rank.id);
        }
    }

    @Override
    public boolean delete(String id) {
        return helper.getWritableDatabase().delete(
                RankDbHelper.TABLE, "id = ?", new String[]{id}) > 0;
    }
}
