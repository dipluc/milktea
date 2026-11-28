package vhu.edu.vn.dao;

import android.content.ContentValues;
import android.content.Context;
import android.database.Cursor;
import android.database.sqlite.SQLiteDatabase;

import java.util.ArrayList;
import java.util.List;

import vhu.edu.vn.database.DatabaseHelper;
import vhu.edu.vn.models.Drink;

public class DrinkDAO {
    private final DatabaseHelper dbHelper;
    private final FavoriteDAO favoriteDAO;

    public DrinkDAO(Context context) {
        this.dbHelper = DatabaseHelper.getInstance(context);
        this.favoriteDAO = new FavoriteDAO(context);
    }

    private Drink mapCursorToDrink(Cursor cursor, long userId) {
        Drink drink = new Drink(
                cursor.getLong(cursor.getColumnIndexOrThrow("id")),
                cursor.getLong(cursor.getColumnIndexOrThrow("category_id")),
                cursor.getString(cursor.getColumnIndexOrThrow("name")),
                cursor.getString(cursor.getColumnIndexOrThrow("description")),
                cursor.getInt(cursor.getColumnIndexOrThrow("base_price")),
                cursor.getString(cursor.getColumnIndexOrThrow("image_uri")),
                cursor.getInt(cursor.getColumnIndexOrThrow("is_available"))
        );
        if (userId > 0) {
            drink.setFavorite(favoriteDAO.isFavorite(userId, drink.getId()));
        }
        return drink;
    }

    public List<Drink> getAllDrinks(long userId, boolean onlyAvailable) {
        List<Drink> list = new ArrayList<>();
        SQLiteDatabase db = dbHelper.getReadableDatabase();
        String sql = "SELECT * FROM Drinks" + (onlyAvailable ? " WHERE is_available = 1" : "") + " ORDER BY id ASC";
        Cursor cursor = db.rawQuery(sql, null);
        if (cursor.moveToFirst()) {
            do {
                list.add(mapCursorToDrink(cursor, userId));
            } while (cursor.moveToNext());
        }
        cursor.close();
        return list;
    }

    public List<Drink> getDrinksByCategory(long categoryId, long userId) {
        List<Drink> list = new ArrayList<>();
        SQLiteDatabase db = dbHelper.getReadableDatabase();
        Cursor cursor = db.rawQuery(
                "SELECT * FROM Drinks WHERE category_id = ? AND is_available = 1 ORDER BY id ASC",
                new String[]{String.valueOf(categoryId)}
        );
        if (cursor.moveToFirst()) {
            do {
                list.add(mapCursorToDrink(cursor, userId));
            } while (cursor.moveToNext());
        }
        cursor.close();
        return list;
    }

    public List<Drink> searchDrinks(String query, long categoryId, long userId, boolean onlyFavorites) {
        List<Drink> list = new ArrayList<>();
        SQLiteDatabase db = dbHelper.getReadableDatabase();

        StringBuilder sql = new StringBuilder("SELECT d.* FROM Drinks d ");
        if (onlyFavorites && userId > 0) {
            sql.append("INNER JOIN Favorites f ON d.id = f.drink_id AND f.user_id = ").append(userId).append(" ");
        }
        sql.append("WHERE d.is_available = 1 ");

        List<String> args = new ArrayList<>();
        if (categoryId > 0) {
            sql.append("AND d.category_id = ? ");
            args.add(String.valueOf(categoryId));
        }

        if (query != null && !query.trim().isEmpty()) {
            sql.append("AND (d.name LIKE ? OR d.description LIKE ?) ");
            String pattern = "%" + query.trim() + "%";
            args.add(pattern);
            args.add(pattern);
        }

        sql.append("ORDER BY d.id ASC");

        Cursor cursor = db.rawQuery(sql.toString(), args.toArray(new String[0]));
        if (cursor.moveToFirst()) {
            do {
                list.add(mapCursorToDrink(cursor, userId));
            } while (cursor.moveToNext());
        }
        cursor.close();
        return list;
    }

    public List<Drink> getBestSellingDrinks(long userId, int limit) {
        List<Drink> list = new ArrayList<>();
        SQLiteDatabase db = dbHelper.getReadableDatabase();
        String sql = "SELECT d.*, COALESCE(SUM(oi.quantity), 0) AS total_sold " +
                "FROM Drinks d " +
                "LEFT JOIN OrderItems oi ON d.id = oi.drink_id " +
                "WHERE d.is_available = 1 " +
                "GROUP BY d.id " +
                "ORDER BY total_sold DESC, d.id ASC " +
                "LIMIT " + limit;
        Cursor cursor = db.rawQuery(sql, null);
        if (cursor.moveToFirst()) {
            do {
                list.add(mapCursorToDrink(cursor, userId));
            } while (cursor.moveToNext());
        }
        cursor.close();
        return list;
    }

    public List<Drink> getFavoriteDrinks(long userId) {
        List<Drink> list = new ArrayList<>();
        SQLiteDatabase db = dbHelper.getReadableDatabase();
        String sql = "SELECT d.* FROM Drinks d INNER JOIN Favorites f ON d.id = f.drink_id WHERE f.user_id = ? AND d.is_available = 1";
        Cursor cursor = db.rawQuery(sql, new String[]{String.valueOf(userId)});
        if (cursor.moveToFirst()) {
            do {
                list.add(mapCursorToDrink(cursor, userId));
            } while (cursor.moveToNext());
        }
        cursor.close();
        return list;
    }

    public Drink getDrinkById(long id, long userId) {
        SQLiteDatabase db = dbHelper.getReadableDatabase();
        Cursor cursor = db.rawQuery("SELECT * FROM Drinks WHERE id = ?", new String[]{String.valueOf(id)});
        Drink drink = null;
        if (cursor.moveToFirst()) {
            drink = mapCursorToDrink(cursor, userId);
        }
        cursor.close();
        return drink;
    }

    public long insertDrink(Drink drink) {
        SQLiteDatabase db = dbHelper.getWritableDatabase();
        ContentValues cv = new ContentValues();
        cv.put("category_id", drink.getCategoryId());
        cv.put("name", drink.getName());
        cv.put("description", drink.getDescription());
        cv.put("base_price", drink.getBasePrice());
        cv.put("image_uri", drink.getImageUri());
        cv.put("is_available", drink.getIsAvailable());
        return db.insert("Drinks", null, cv);
    }

    public boolean updateDrink(Drink drink) {
        SQLiteDatabase db = dbHelper.getWritableDatabase();
        ContentValues cv = new ContentValues();
        cv.put("category_id", drink.getCategoryId());
        cv.put("name", drink.getName());
        cv.put("description", drink.getDescription());
        cv.put("base_price", drink.getBasePrice());
        cv.put("image_uri", drink.getImageUri());
        cv.put("is_available", drink.getIsAvailable());
        int rows = db.update("Drinks", cv, "id = ?", new String[]{String.valueOf(drink.getId())});
        return rows > 0;
    }

    public boolean deleteDrink(long id) {
        SQLiteDatabase db = dbHelper.getWritableDatabase();
        // Kiểm tra xem món này đã từng xuất hiện trong OrderItems chưa
        Cursor cursor = db.rawQuery("SELECT 1 FROM OrderItems WHERE drink_id = ?", new String[]{String.valueOf(id)});
        boolean hasOrdered = cursor.moveToFirst();
        cursor.close();

        if (hasOrdered) {
            // Xóa mềm: Chuyển is_available = 0
            ContentValues cv = new ContentValues();
            cv.put("is_available", 0);
            return db.update("Drinks", cv, "id = ?", new String[]{String.valueOf(id)}) > 0;
        } else {
            // Xóa hẳn
            return db.delete("Drinks", "id = ?", new String[]{String.valueOf(id)}) > 0;
        }
    }

    public boolean setAvailability(long id, boolean isAvailable) {
        SQLiteDatabase db = dbHelper.getWritableDatabase();
        ContentValues cv = new ContentValues();
        cv.put("is_available", isAvailable ? 1 : 0);
        return db.update("Drinks", cv, "id = ?", new String[]{String.valueOf(id)}) > 0;
    }
}
