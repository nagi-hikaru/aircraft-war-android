package edu.hitsz.rank.dao;

import android.content.ContentValues;
import android.content.Context;
import android.database.sqlite.SQLiteDatabase;
import android.database.sqlite.SQLiteOpenHelper;

import edu.hitsz.rank.Rank;

final class RankDbHelper extends SQLiteOpenHelper {
    static final String TABLE = "rank";
    private static final int VERSION = 3;

    RankDbHelper(Context context) {
        super(context.getApplicationContext(), "rank.db", null, VERSION);
    }

    @Override
    public void onCreate(SQLiteDatabase db) {
        db.execSQL("CREATE TABLE " + TABLE + " ("
                + "id TEXT PRIMARY KEY NOT NULL, "
                + "name TEXT NOT NULL, "
                + "score INTEGER NOT NULL, "
                + "created_at INTEGER NOT NULL, "
                + "difficulty TEXT NOT NULL CHECK(difficulty IN ('easy', 'medium', 'hell')))");
        db.execSQL("CREATE INDEX rank_difficulty_order ON " + TABLE
                + " (difficulty, score DESC, created_at ASC, id ASC)");
        db.execSQL("CREATE UNIQUE INDEX rank_difficulty_name ON " + TABLE
                + " (difficulty, name)");
    }

    @Override
    public void onUpgrade(SQLiteDatabase db, int oldVersion, int newVersion) {
        if ((oldVersion == 1 || oldVersion == 2) && newVersion == 3) {
            // Rebuild the development leaderboard with one entry per player and difficulty.
            db.execSQL("DROP TABLE " + TABLE);
            onCreate(db);
            return;
        }
        throw new IllegalStateException(
                "Missing rank database migration from " + oldVersion + " to " + newVersion);
    }

    static ContentValues valuesFor(Rank rank) {
        ContentValues values = new ContentValues();
        values.put("id", rank.id);
        values.put("name", rank.name);
        values.put("score", rank.score);
        values.put("created_at", rank.createdAt);
        values.put("difficulty", rank.difficulty.key);
        return values;
    }
}
