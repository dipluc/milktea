package vhu.edu.vn.dao;

import android.content.Context;
import android.database.Cursor;
import android.database.sqlite.SQLiteDatabase;

import java.util.ArrayList;
import java.util.List;

import vhu.edu.vn.database.DatabaseHelper;
import vhu.edu.vn.models.Category;

public class CategoryDAO {
    private final DatabaseHelper dbHelper;

    public CategoryDAO(Context context) { this(DatabaseHelper.getInstance(context)); }
    public CategoryDAO(DatabaseHelper helper) {
        this.dbHelper = helper;
    }

    public List<Category> getAllCategories() {
        List<Category> list = new ArrayList<>();
        SQLiteDatabase db = dbHelper.getReadableDatabase();
        Cursor cursor = db.rawQuery("SELECT id, name, icon FROM Categories ORDER BY id ASC", null);
        if (cursor.moveToFirst()) {
            do {
                list.add(new Category(
                        cursor.getLong(0),
                        cursor.getString(1),
                        cursor.getString(2)
                ));
            } while (cursor.moveToNext());
        }
        cursor.close();
        return list;
    }

    public Category getCategoryById(long id) {
        SQLiteDatabase db = dbHelper.getReadableDatabase();
        Cursor cursor = db.rawQuery("SELECT id, name, icon FROM Categories WHERE id = ?", new String[]{String.valueOf(id)});
        Category cat = null;
        if (cursor.moveToFirst()) {
            cat = new Category(cursor.getLong(0), cursor.getString(1), cursor.getString(2));
        }
        cursor.close();
        return cat;
    }
}
