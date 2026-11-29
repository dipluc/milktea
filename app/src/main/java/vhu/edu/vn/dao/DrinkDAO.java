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

    public DrinkDAO(Context context) { this(DatabaseHelper.getInstance(context)); }
    public DrinkDAO(DatabaseHelper helper) {
        this.dbHelper = helper;
        this.favoriteDAO = new FavoriteDAO(helper);
    }

    private Drink mapCursorToDrink(Cursor cursor, long userId) {
        int discountIdx = cursor.getColumnIndex("discount_percent");
        int discountPercent = discountIdx >= 0
                ? Math.max(0, Math.min(100, cursor.getInt(discountIdx)))
                : 0;
        Drink drink = new Drink(
                cursor.getLong(cursor.getColumnIndexOrThrow("id")),
                cursor.getLong(cursor.getColumnIndexOrThrow("category_id")),
                cursor.getString(cursor.getColumnIndexOrThrow("name")),
                cursor.getString(cursor.getColumnIndexOrThrow("description")),
                cursor.getInt(cursor.getColumnIndexOrThrow("base_price")),
                discountPercent,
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
        String sql = "SELECT * FROM Drinks WHERE is_archived = 0" + (onlyAvailable ? " AND is_available = 1" : "") + " ORDER BY id ASC";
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
                "SELECT * FROM Drinks WHERE category_id = ? AND is_archived = 0 ORDER BY id ASC",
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
        sql.append("WHERE d.is_archived = 0 ");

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

        sql.append("ORDER BY CASE WHEN d.discount_percent > 0 THEN 0 ELSE 1 END, d.discount_percent DESC, d.id ASC");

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
                "WHERE d.is_archived = 0 " +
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
        String sql = "SELECT d.* FROM Drinks d INNER JOIN Favorites f ON d.id = f.drink_id WHERE f.user_id = ? AND d.is_archived = 0";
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
        Cursor cursor = db.rawQuery("SELECT * FROM Drinks WHERE id = ? AND is_archived = 0", new String[]{String.valueOf(id)});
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
        cv.put("discount_percent", drink.getDiscountPercent());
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
        cv.put("discount_percent", drink.getDiscountPercent());
        cv.put("image_uri", drink.getImageUri());
        cv.put("is_available", drink.getIsAvailable());
        int rows = db.update("Drinks", cv, "id = ?", new String[]{String.valueOf(drink.getId())});
        return rows > 0;
    }

    public boolean deleteDrink(long id) {
        ContentValues values = new ContentValues();
        values.put("is_archived", 1);
        values.put("is_available", 0);
        return dbHelper.getWritableDatabase().update("Drinks", values, "id = ?", new String[]{String.valueOf(id)}) == 1;
    }

    public boolean setAvailability(long id, boolean isAvailable) {
        SQLiteDatabase db = dbHelper.getWritableDatabase();
        ContentValues cv = new ContentValues();
        cv.put("is_available", isAvailable ? 1 : 0);
        return db.update("Drinks", cv, "id = ?", new String[]{String.valueOf(id)}) > 0;
    }

    public vhu.edu.vn.models.DrinkStats getDrinkStats() {
        SQLiteDatabase db = dbHelper.getReadableDatabase();
        int totalDrinks = 0;
        int activeDrinks = 0;
        int outOfStockDrinks = 0;

        try (Cursor c = db.rawQuery(
                "SELECT COUNT(*), COALESCE(SUM(CASE WHEN is_available = 1 THEN 1 ELSE 0 END), 0) " +
                        "FROM Drinks WHERE is_archived = 0", null)) {
            if (c.moveToFirst()) {
                totalDrinks = c.getInt(0);
                activeDrinks = c.getInt(1);
                outOfStockDrinks = Math.max(0, totalDrinks - activeDrinks);
            }
        }

        int totalCupsSold = 0;
        int activeOrderValue = 0;
        java.util.Map<Long, Integer> soldMap = new java.util.HashMap<>();
        String topName = "";
        int topSold = 0;

        String soldSql = "SELECT d.id, d.name, COALESCE(SUM(oi.quantity), 0) AS qty, " +
                "COALESCE(SUM(oi.unit_price * oi.quantity), 0) AS line_total " +
                "FROM Drinks d " +
                "INNER JOIN OrderItems oi ON d.id = oi.drink_id " +
                "INNER JOIN Orders o ON oi.order_id = o.id " +
                "WHERE o.status != 4 " +
                "GROUP BY d.id, d.name " +
                "ORDER BY qty DESC, line_total DESC, d.id ASC";
        try (Cursor c = db.rawQuery(soldSql, null)) {
            while (c.moveToNext()) {
                long dId = c.getLong(0);
                String name = c.getString(1);
                int qty = c.getInt(2);
                int val = c.getInt(3);
                soldMap.put(dId, qty);
                totalCupsSold += qty;
                activeOrderValue += val;
                if (qty > topSold) {
                    topSold = qty;
                    topName = name;
                }
            }
        }

        int paidRevenue = 0;
        try (Cursor c = db.rawQuery(
                "SELECT COALESCE(SUM(total_amount), 0) FROM Orders WHERE status = 3 AND payment_status = 'PAID'",
                null)) {
            if (c.moveToFirst()) {
                paidRevenue = Math.toIntExact(c.getLong(0));
            }
        }

        return new vhu.edu.vn.models.DrinkStats(
                totalDrinks, activeDrinks, outOfStockDrinks,
                totalCupsSold, paidRevenue, activeOrderValue,
                topName, topSold, soldMap
        );
    }
}
