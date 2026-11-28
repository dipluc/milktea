package vhu.edu.vn.dao;

import android.content.ContentValues;
import android.content.Context;
import android.database.Cursor;
import android.database.sqlite.SQLiteDatabase;

import java.util.ArrayList;
import java.util.List;

import vhu.edu.vn.database.DatabaseHelper;
import vhu.edu.vn.models.CartItem;
import vhu.edu.vn.models.Drink;

public class CartDAO {
    private final DatabaseHelper dbHelper;
    private final DrinkDAO drinkDAO;
    private final ToppingDAO toppingDAO;

    public CartDAO(Context context) {
        this.dbHelper = DatabaseHelper.getInstance(context);
        this.drinkDAO = new DrinkDAO(context);
        this.toppingDAO = new ToppingDAO(context);
    }

    public static int getSizeExtraPrice(String size) {
        if ("M".equalsIgnoreCase(size)) return 6000;
        if ("L".equalsIgnoreCase(size)) return 10000;
        return 0; // S
    }

    public long addToCart(CartItem item) {
        SQLiteDatabase db = dbHelper.getWritableDatabase();

        // Kiểm tra xem đã có món cùng tùy chọn chưa
        Cursor cursor = db.rawQuery(
                "SELECT id, quantity FROM CartItems WHERE user_id = ? AND drink_id = ? AND size = ? AND sugar = ? AND ice = ? AND COALESCE(topping_ids, '') = COALESCE(?, '')",
                new String[]{
                        String.valueOf(item.getUserId()),
                        String.valueOf(item.getDrinkId()),
                        item.getSize(),
                        String.valueOf(item.getSugar()),
                        String.valueOf(item.getIce()),
                        item.getToppingIds() != null ? item.getToppingIds() : ""
                }
        );

        if (cursor.moveToFirst()) {
            long existingId = cursor.getLong(0);
            int existingQty = cursor.getInt(1);
            int newQty = Math.min(20, existingQty + item.getQuantity());
            cursor.close();

            ContentValues cv = new ContentValues();
            cv.put("quantity", newQty);
            db.update("CartItems", cv, "id = ?", new String[]{String.valueOf(existingId)});
            return existingId;
        }
        cursor.close();

        ContentValues cv = new ContentValues();
        cv.put("user_id", item.getUserId());
        cv.put("drink_id", item.getDrinkId());
        cv.put("size", item.getSize());
        cv.put("sugar", item.getSugar());
        cv.put("ice", item.getIce());
        cv.put("topping_ids", item.getToppingIds() != null ? item.getToppingIds() : "");
        cv.put("quantity", item.getQuantity());
        cv.put("note", item.getNote() != null ? item.getNote() : "");

        return db.insert("CartItems", null, cv);
    }

    public boolean updateQuantity(long cartItemId, int quantity) {
        if (quantity <= 0) {
            return deleteCartItem(cartItemId);
        }
        SQLiteDatabase db = dbHelper.getWritableDatabase();
        ContentValues cv = new ContentValues();
        cv.put("quantity", Math.min(20, quantity));
        return db.update("CartItems", cv, "id = ?", new String[]{String.valueOf(cartItemId)}) > 0;
    }

    public boolean deleteCartItem(long cartItemId) {
        SQLiteDatabase db = dbHelper.getWritableDatabase();
        return db.delete("CartItems", "id = ?", new String[]{String.valueOf(cartItemId)}) > 0;
    }

    public void clearCart(long userId) {
        SQLiteDatabase db = dbHelper.getWritableDatabase();
        db.delete("CartItems", "user_id = ?", new String[]{String.valueOf(userId)});
    }

    public List<CartItem> getCartItems(long userId) {
        List<CartItem> list = new ArrayList<>();
        SQLiteDatabase db = dbHelper.getReadableDatabase();
        Cursor cursor = db.rawQuery(
                "SELECT id, user_id, drink_id, size, sugar, ice, topping_ids, quantity, note FROM CartItems WHERE user_id = ? ORDER BY id DESC",
                new String[]{String.valueOf(userId)}
        );

        if (cursor.moveToFirst()) {
            do {
                CartItem item = new CartItem(
                        cursor.getLong(0),
                        cursor.getLong(1),
                        cursor.getLong(2),
                        cursor.getString(3),
                        cursor.getInt(4),
                        cursor.getInt(5),
                        cursor.getString(6),
                        cursor.getInt(7),
                        cursor.getString(8)
                );

                Drink drink = drinkDAO.getDrinkById(item.getDrinkId(), userId);
                item.setDrink(drink);

                int sizeExtra = getSizeExtraPrice(item.getSize());
                int toppingTotal = toppingDAO.calculateToppingsTotal(item.getToppingIds());
                int basePrice = (drink != null) ? drink.getBasePrice() : 0;
                item.setUnitPrice(basePrice + sizeExtra + toppingTotal);

                item.setToppingSummary(toppingDAO.getToppingSummaryFromIds(item.getToppingIds()));

                list.add(item);
            } while (cursor.moveToNext());
        }
        cursor.close();
        return list;
    }

    public int getCartTotal(long userId) {
        List<CartItem> items = getCartItems(userId);
        int total = 0;
        for (CartItem item : items) {
            total += item.getLineTotal();
        }
        return total;
    }

    public int getCartItemCount(long userId) {
        SQLiteDatabase db = dbHelper.getReadableDatabase();
        Cursor cursor = db.rawQuery("SELECT COALESCE(SUM(quantity), 0) FROM CartItems WHERE user_id = ?",
                new String[]{String.valueOf(userId)});
        int count = 0;
        if (cursor.moveToFirst()) {
            count = cursor.getInt(0);
        }
        cursor.close();
        return count;
    }
}
