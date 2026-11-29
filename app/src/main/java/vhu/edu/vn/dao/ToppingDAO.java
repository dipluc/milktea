package vhu.edu.vn.dao;

import android.content.Context;
import android.database.Cursor;
import android.database.sqlite.SQLiteDatabase;

import java.util.ArrayList;
import java.util.List;

import vhu.edu.vn.database.DatabaseHelper;
import vhu.edu.vn.models.Topping;
import vhu.edu.vn.utils.MoneyFormatter;

public class ToppingDAO {
    private final DatabaseHelper dbHelper;

    public ToppingDAO(Context context) { this(DatabaseHelper.getInstance(context)); }
    public ToppingDAO(DatabaseHelper helper) {
        this.dbHelper = helper;
    }

    public List<Topping> getAllToppings() {
        List<Topping> list = new ArrayList<>();
        SQLiteDatabase db = dbHelper.getReadableDatabase();
        Cursor cursor = db.rawQuery("SELECT id, name, price FROM Toppings ORDER BY id ASC", null);
        if (cursor.moveToFirst()) {
            do {
                list.add(new Topping(
                        cursor.getLong(0),
                        cursor.getString(1),
                        cursor.getInt(2)
                ));
            } while (cursor.moveToNext());
        }
        cursor.close();
        return list;
    }

    public String getToppingSummaryFromIds(String ids) {
        if (ids == null || ids.trim().isEmpty()) return "";
        String[] parts = vhu.edu.vn.domain.CartRules.normalizeToppings(ids).split(",");
        List<String> namesWithPrice = new ArrayList<>();
        SQLiteDatabase db = dbHelper.getReadableDatabase();

        for (String p : parts) {
            String trimmed = p.trim();
            if (trimmed.isEmpty()) continue;
            Cursor cursor = db.rawQuery("SELECT name, price FROM Toppings WHERE id = ?", new String[]{trimmed});
            if (cursor.moveToFirst()) {
                String name = cursor.getString(0);
                int price = cursor.getInt(1);
                namesWithPrice.add(name + " (+" + MoneyFormatter.format(price) + ")");
            }
            cursor.close();
        }

        return String.join(", ", namesWithPrice);
    }

    public int calculateToppingsTotal(String ids) {
        if (ids == null || ids.trim().isEmpty()) return 0;
        String[] parts = ids.split(",");
        int total = 0;
        SQLiteDatabase db = dbHelper.getReadableDatabase();

        for (String p : parts) {
            String trimmed = p.trim();
            if (trimmed.isEmpty()) continue;
            Cursor cursor = db.rawQuery("SELECT price FROM Toppings WHERE id = ?", new String[]{trimmed});
            if (cursor.moveToFirst()) {
                total = Math.addExact(total, cursor.getInt(0));
            }
            cursor.close();
        }
        return total;
    }
}
