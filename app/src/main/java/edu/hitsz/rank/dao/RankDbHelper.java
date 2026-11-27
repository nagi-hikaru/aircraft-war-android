package edu.hitsz.rank.dao;

import android.content.ContentValues;
import android.content.Context;
import android.database.sqlite.SQLiteDatabase;
import android.database.sqlite.SQLiteOpenHelper;

import edu.hitsz.rank.Rank;

final class RankDbHelper extends SQLiteOpenHelper {
    static final String TABLE = "rank";

    RankDbHelper(Context context) {
        super(context.getApplicationContext(), "rank.db", null, 1);
    }

    @Override
    public void onCreate(SQLiteDatabase db) {
        db.execSQL("CREATE TABLE " + TABLE + " ("
                + "id TEXT PRIMARY KEY NOT NULL, "
                + "name TEXT NOT NULL, "
                + "score INTEGER NOT NULL, "
                + "created_at INTEGER NOT NULL)");
    }

    @Override
    public void onUpgrade(SQLiteDatabase db, int oldVersion, int newVersion) {
        throw new IllegalStateException(
                "Missing rank database migration from " + oldVersion + " to " + newVersion);
    }

    static ContentValues valuesFor(Rank rank) {
        ContentValues values = new ContentValues();
        values.put("id", rank.id);
        values.put("name", rank.name);
        values.put("score", rank.score);
        values.put("created_at", rank.createdAt);
        return values;
    }
}
