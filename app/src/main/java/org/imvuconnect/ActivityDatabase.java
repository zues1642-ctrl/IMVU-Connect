package org.imvuconnect;

import android.content.Context;
import android.database.sqlite.SQLiteDatabase;
import android.database.sqlite.SQLiteOpenHelper;

public class ActivityDatabase extends SQLiteOpenHelper {

    public ActivityDatabase(Context context) {
        super(context, "imvu_activity.db", null, 1);
    }

    @Override
    public void onCreate(SQLiteDatabase db) {

        db.execSQL("CREATE TABLE rooms (" +
            "id INTEGER PRIMARY KEY AUTOINCREMENT," +
            "name TEXT NOT NULL," +
            "visibility TEXT," +
            "visited_at INTEGER," +
            "outfit TEXT)");

        db.execSQL("CREATE TABLE outfits (" +
            "id INTEGER PRIMARY KEY AUTOINCREMENT," +
            "name TEXT NOT NULL," +
            "items TEXT," +
            "worn_at INTEGER," +
            "preview TEXT)");

        db.execSQL("CREATE TABLE wardrobe (" +
            "id INTEGER PRIMARY KEY AUTOINCREMENT," +
            "name TEXT NOT NULL," +
            "category TEXT," +
            "product_id TEXT," +
            "preview TEXT)");

        db.execSQL("CREATE TABLE favorites (" +
            "id INTEGER PRIMARY KEY AUTOINCREMENT," +
            "name TEXT NOT NULL," +
            "type TEXT," +
            "reference TEXT)");
    }

    @Override
    public void onUpgrade(SQLiteDatabase db,
        int oldVersion, int newVersion) {
    }
}
