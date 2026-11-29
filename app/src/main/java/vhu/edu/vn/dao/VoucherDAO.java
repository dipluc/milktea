package vhu.edu.vn.dao;

import android.content.ContentValues;
import android.content.Context;
import android.database.Cursor;
import android.database.sqlite.SQLiteDatabase;

import java.util.ArrayList;
import java.util.List;

import vhu.edu.vn.database.DatabaseHelper;
import vhu.edu.vn.domain.VoucherRules;
import vhu.edu.vn.models.Voucher;

public class VoucherDAO {
    private final DatabaseHelper dbHelper;

    public VoucherDAO(Context context) {
        this(DatabaseHelper.getInstance(context));
    }

    public VoucherDAO(DatabaseHelper helper) {
        this.dbHelper = helper;
    }

    private Voucher mapCursor(Cursor c) {
        return new Voucher(
                c.getLong(c.getColumnIndexOrThrow("id")),
                c.getString(c.getColumnIndexOrThrow("code")),
                c.getString(c.getColumnIndexOrThrow("title")),
                c.getString(c.getColumnIndexOrThrow("description")),
                c.getString(c.getColumnIndexOrThrow("discount_type")),
                c.getInt(c.getColumnIndexOrThrow("discount_value")),
                c.getInt(c.getColumnIndexOrThrow("max_discount")),
                c.getInt(c.getColumnIndexOrThrow("min_order_amount")),
                c.getInt(c.getColumnIndexOrThrow("usage_limit")),
                c.getInt(c.getColumnIndexOrThrow("used_count")),
                c.getInt(c.getColumnIndexOrThrow("is_active"))
        );
    }

    public List<Voucher> getAllVouchers(boolean onlyActive) {
        List<Voucher> list = new ArrayList<>();
        String sql = "SELECT * FROM Vouchers" + (onlyActive ? " WHERE is_active = 1" : "") + " ORDER BY is_active DESC, id DESC";
        try (Cursor c = dbHelper.getReadableDatabase().rawQuery(sql, null)) {
            while (c.moveToNext()) {
                list.add(mapCursor(c));
            }
        }
        return list;
    }

    public Voucher getVoucherById(long id) {
        try (Cursor c = dbHelper.getReadableDatabase().rawQuery("SELECT * FROM Vouchers WHERE id = ?", new String[]{String.valueOf(id)})) {
            return c.moveToFirst() ? mapCursor(c) : null;
        }
    }

    public Voucher getVoucherByCode(String rawCode) {
        String code = VoucherRules.normalizeCode(rawCode);
        if (code.isEmpty()) return null;
        try (Cursor c = dbHelper.getReadableDatabase().rawQuery("SELECT * FROM Vouchers WHERE code = ?", new String[]{code})) {
            return c.moveToFirst() ? mapCursor(c) : null;
        }
    }

    public long insertVoucher(Voucher voucher) {
        VoucherRules.validateForSave(voucher);
        if (getVoucherByCode(voucher.getCode()) != null) {
            throw new IllegalArgumentException("Mã voucher " + voucher.getCode() + " đã tồn tại");
        }
        ContentValues cv = toContentValues(voucher);
        cv.put("used_count", Math.max(0, voucher.getUsedCount()));
        return dbHelper.getWritableDatabase().insertOrThrow("Vouchers", null, cv);
    }

    public boolean updateVoucher(Voucher voucher) {
        VoucherRules.validateForSave(voucher);
        Voucher existing = getVoucherByCode(voucher.getCode());
        if (existing != null && existing.getId() != voucher.getId()) {
            throw new IllegalArgumentException("Mã voucher " + voucher.getCode() + " đã thuộc về ưu đãi khác");
        }
        ContentValues cv = toContentValues(voucher);
        return dbHelper.getWritableDatabase().update("Vouchers", cv, "id = ?", new String[]{String.valueOf(voucher.getId())}) > 0;
    }

    public boolean setActive(long id, boolean active) {
        ContentValues cv = new ContentValues();
        cv.put("is_active", active ? 1 : 0);
        return dbHelper.getWritableDatabase().update("Vouchers", cv, "id = ?", new String[]{String.valueOf(id)}) > 0;
    }

    public boolean deleteVoucher(long id) {
        return dbHelper.getWritableDatabase().delete("Vouchers", "id = ?", new String[]{String.valueOf(id)}) > 0;
    }

    private ContentValues toContentValues(Voucher voucher) {
        ContentValues cv = new ContentValues();
        cv.put("code", voucher.getCode());
        cv.put("title", voucher.getTitle());
        cv.put("description", voucher.getDescription());
        cv.put("discount_type", voucher.getDiscountType());
        cv.put("discount_value", voucher.getDiscountValue());
        cv.put("max_discount", voucher.getMaxDiscount());
        cv.put("min_order_amount", voucher.getMinOrderAmount());
        cv.put("usage_limit", voucher.getUsageLimit());
        cv.put("is_active", voucher.getIsActive());
        return cv;
    }
}
