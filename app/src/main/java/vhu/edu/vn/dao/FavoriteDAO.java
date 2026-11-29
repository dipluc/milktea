package vhu.edu.vn.dao;

import android.content.ContentValues;
import android.content.Context;
import android.database.Cursor;
import android.database.sqlite.SQLiteDatabase;

import java.util.ArrayList;
import java.util.List;

import vhu.edu.vn.database.DatabaseHelper;

public class FavoriteDAO {
    private final DatabaseHelper dbHelper;

    public FavoriteDAO(Context context) { this(DatabaseHelper.getInstance(context)); }
    public FavoriteDAO(DatabaseHelper helper) {
        this.dbHelper = helper;
    }

    public boolean isFavorite(long userId, long drinkId) {
        SQLiteDatabase db = dbHelper.getReadableDatabase();
        Cursor cursor = db.rawQuery(
                "SELECT 1 FROM Favorites WHERE user_id = ? AND drink_id = ?",
                new String[]{String.valueOf(userId), String.valueOf(drinkId)}
        );
        boolean fav = cursor.moveToFirst();
        cursor.close();
        return fav;
    }

    public boolean toggleFavorite(long userId, long drinkId) {
        SQLiteDatabase db = dbHelper.getWritableDatabase();
        if (isFavorite(userId, drinkId)) {
            db.delete("Favorites", "user_id = ? AND drink_id = ?",
                    new String[]{String.valueOf(userId), String.valueOf(drinkId)});
            return false;
        } else {
            ContentValues cv = new ContentValues();
            cv.put("user_id", userId);
            cv.put("drink_id", drinkId);
            db.insert("Favorites", null, cv);
            return true;
        }
    }

    public List<Long> getFavoriteDrinkIds(long userId) {
        List<Long> ids = new ArrayList<>();
        SQLiteDatabase db = dbHelper.getReadableDatabase();
        Cursor cursor = db.rawQuery("SELECT drink_id FROM Favorites WHERE user_id = ?",
                new String[]{String.valueOf(userId)});
        if (cursor.moveToFirst()) {
            do {
                ids.add(cursor.getLong(0));
            } while (cursor.moveToNext());
        }
        cursor.close();
        return ids;
    }
}
