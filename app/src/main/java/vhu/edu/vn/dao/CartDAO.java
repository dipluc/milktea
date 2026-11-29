package vhu.edu.vn.dao;

import android.content.ContentValues;
import android.content.Context;
import android.database.Cursor;
import android.database.sqlite.SQLiteDatabase;
import java.util.ArrayList;
import java.util.List;
import vhu.edu.vn.database.DatabaseHelper;
import vhu.edu.vn.domain.CartRules;
import vhu.edu.vn.domain.Pricing;
import vhu.edu.vn.models.CartItem;
import vhu.edu.vn.models.Drink;

public class CartDAO {
    private final DatabaseHelper dbHelper;
    private final DrinkDAO drinkDAO;
    private final ToppingDAO toppingDAO;
    public CartDAO(Context context) { this(DatabaseHelper.getInstance(context)); }
    public CartDAO(DatabaseHelper helper) {
        dbHelper = helper;
        drinkDAO = new DrinkDAO(helper);
        toppingDAO = new ToppingDAO(helper);
    }
    public static int getSizeExtraPrice(String size) { return Pricing.sizeExtra(size); }
    public long addToCart(CartItem item) { return save(item, false); }
    public long updateItem(CartItem item) { return save(item, true); }

    private long save(CartItem item, boolean editing) {
        CartRules.validate(item);
        SQLiteDatabase db = dbHelper.getWritableDatabase();
        db.beginTransaction();
        try {
            Drink drink = drinkDAO.getDrinkById(item.getDrinkId(), item.getUserId());
            if (drink == null || !drink.isAvailable()) throw new IllegalStateException("Món đã hết hoặc ngừng bán");
            validateToppings(item.getToppingIds());
            if (editing && getCartItem(item.getId(), item.getUserId()) == null)
                throw new IllegalStateException("Món trong giỏ không còn tồn tại");
            long matching = -1;
            int quantity = item.getQuantity();
            for (CartItem existing : getCartItems(item.getUserId())) {
                if (existing.getId() == item.getId() && editing) continue;
                if (existing.getDrinkId() == item.getDrinkId()
                        && existing.getSize().equals(item.getSize())
                        && existing.getSugar() == item.getSugar()
                        && existing.getIce() == item.getIce()
                        && CartRules.normalizeToppings(existing.getToppingIds()).equals(item.getToppingIds())
                        && CartRules.note(existing.getNote()).equals(item.getNote())) {
                    matching = existing.getId();
                    quantity += existing.getQuantity();
                    break;
                }
            }
            Pricing.requireQuantity(quantity);
            ContentValues values = new ContentValues();
            values.put("user_id", item.getUserId());
            values.put("drink_id", item.getDrinkId());
            values.put("size", item.getSize());
            values.put("sugar", item.getSugar());
            values.put("ice", item.getIce());
            values.put("topping_ids", item.getToppingIds());
            values.put("quantity", quantity);
            values.put("note", item.getNote());
            long result;
            if (matching > 0) {
                db.update("CartItems", values, "id = ? AND user_id = ?", args(matching, item.getUserId()));
                if (editing) db.delete("CartItems", "id = ? AND user_id = ?", args(item.getId(), item.getUserId()));
                result = matching;
            } else if (editing) {
                if (db.update("CartItems", values, "id = ? AND user_id = ?", args(item.getId(), item.getUserId())) != 1)
                    throw new IllegalStateException("Không thể cập nhật giỏ hàng");
                result = item.getId();
            } else result = db.insertOrThrow("CartItems", null, values);
            db.setTransactionSuccessful();
            return result;
        } finally { db.endTransaction(); }
    }
    private void validateToppings(String ids) {
        if (ids.isEmpty()) return;
        for (String id : ids.split(",")) {
            try (Cursor c = dbHelper.getReadableDatabase().rawQuery("SELECT 1 FROM Toppings WHERE id = ?", new String[]{id})) {
                if (!c.moveToFirst()) throw new IllegalArgumentException("Topping không còn tồn tại");
            }
        }
    }
    public boolean updateQuantity(long id, long userId, int quantity) {
        Pricing.requireQuantity(quantity);
        ContentValues values = new ContentValues();
        values.put("quantity", quantity);
        return dbHelper.getWritableDatabase().update("CartItems", values, "id = ? AND user_id = ?", args(id, userId)) == 1;
    }
    public boolean deleteCartItem(long id, long userId) {
        return dbHelper.getWritableDatabase().delete("CartItems", "id = ? AND user_id = ?", args(id, userId)) == 1;
    }
    public void clearCart(long userId) {
        dbHelper.getWritableDatabase().delete("CartItems", "user_id = ?", new String[]{String.valueOf(userId)});
    }
    public CartItem getCartItem(long id, long userId) {
        for (CartItem item : getCartItems(userId)) if (item.getId() == id) return item;
        return null;
    }
    public List<CartItem> getCartItems(long userId) {
        List<CartItem> items = new ArrayList<>();
        try (Cursor c = dbHelper.getReadableDatabase().rawQuery(
                "SELECT id,user_id,drink_id,size,sugar,ice,topping_ids,quantity,note FROM CartItems WHERE user_id = ? ORDER BY id DESC",
                new String[]{String.valueOf(userId)})) {
            while (c.moveToNext()) {
                CartItem item = new CartItem(c.getLong(0),c.getLong(1),c.getLong(2),c.getString(3),c.getInt(4),c.getInt(5),c.getString(6),c.getInt(7),c.getString(8));
                Drink drink = drinkDAO.getDrinkById(item.getDrinkId(), userId);
                item.setDrink(drink);
                item.setUnitPrice(drink == null ? 0 : Pricing.unitPrice(drink.getDiscountedBasePrice(), item.getSize(), toppingDAO.calculateToppingsTotal(item.getToppingIds())));
                item.setToppingSummary(toppingDAO.getToppingSummaryFromIds(item.getToppingIds()));
                items.add(item);
            }
        }
        return items;
    }
    public int getCartTotal(long userId) {
        int total = 0;
        for (CartItem item : getCartItems(userId)) total = Math.addExact(total, item.getLineTotal());
        return total;
    }
    public int getCartItemCount(long userId) {
        try (Cursor c = dbHelper.getReadableDatabase().rawQuery("SELECT COALESCE(SUM(quantity),0) FROM CartItems WHERE user_id = ?", new String[]{String.valueOf(userId)})) {
            return c.moveToFirst() ? c.getInt(0) : 0;
        }
    }
    private String[] args(long id, long userId) { return new String[]{String.valueOf(id),String.valueOf(userId)}; }
}
