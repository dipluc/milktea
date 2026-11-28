package vhu.edu.vn.dao;

import android.content.ContentValues;
import android.content.Context;
import android.database.Cursor;
import android.database.sqlite.SQLiteDatabase;

import java.util.ArrayList;
import java.util.List;

import vhu.edu.vn.database.DatabaseHelper;
import vhu.edu.vn.models.CartItem;
import vhu.edu.vn.models.Order;
import vhu.edu.vn.models.OrderItem;

public class OrderDAO {
    private final DatabaseHelper dbHelper;

    public OrderDAO(Context context) {
        this.dbHelper = DatabaseHelper.getInstance(context);
    }

    public long createOrder(Order order, List<CartItem> cartItems) {
        SQLiteDatabase db = dbHelper.getWritableDatabase();
        db.beginTransaction();
        long orderId = -1;
        try {
            ContentValues cvOrder = new ContentValues();
            cvOrder.put("user_id", order.getUserId());
            cvOrder.put("created_at", order.getCreatedAt());
            cvOrder.put("pickup_time", order.getPickupTime());
            cvOrder.put("receiver_name", order.getReceiverName());
            cvOrder.put("phone", order.getPhone());
            cvOrder.put("address", order.getAddress());
            cvOrder.put("payment_method", order.getPaymentMethod());
            cvOrder.put("status", Order.STATUS_PENDING);
            cvOrder.put("total_amount", order.getTotalAmount());

            orderId = db.insert("Orders", null, cvOrder);
            if (orderId == -1) {
                return -1;
            }

            for (CartItem ci : cartItems) {
                ContentValues cvItem = new ContentValues();
                cvItem.put("order_id", orderId);
                cvItem.put("drink_id", ci.getDrinkId());
                cvItem.put("drink_name", ci.getDrink() != null ? ci.getDrink().getName() : "Đồ uống");
                cvItem.put("size", ci.getSize());
                cvItem.put("sugar", ci.getSugar());
                cvItem.put("ice", ci.getIce());
                cvItem.put("topping_summary", ci.getToppingSummary() != null ? ci.getToppingSummary() : "");
                cvItem.put("unit_price", ci.getUnitPrice());
                cvItem.put("quantity", ci.getQuantity());

                db.insert("OrderItems", null, cvItem);
            }

            // Xóa toàn bộ giỏ hàng của user sau khi đặt thành công
            db.delete("CartItems", "user_id = ?", new String[]{String.valueOf(order.getUserId())});

            db.setTransactionSuccessful();
            return orderId;
        } finally {
            db.endTransaction();
        }
    }

    private Order mapCursorToOrder(Cursor cursor) {
        return new Order(
                cursor.getLong(cursor.getColumnIndexOrThrow("id")),
                cursor.getLong(cursor.getColumnIndexOrThrow("user_id")),
                cursor.getString(cursor.getColumnIndexOrThrow("created_at")),
                cursor.getString(cursor.getColumnIndexOrThrow("pickup_time")),
                cursor.getString(cursor.getColumnIndexOrThrow("receiver_name")),
                cursor.getString(cursor.getColumnIndexOrThrow("phone")),
                cursor.getString(cursor.getColumnIndexOrThrow("address")),
                cursor.getString(cursor.getColumnIndexOrThrow("payment_method")),
                cursor.getInt(cursor.getColumnIndexOrThrow("status")),
                cursor.getInt(cursor.getColumnIndexOrThrow("total_amount"))
        );
    }

    public List<Order> getOrdersByUser(long userId, int statusFilter) {
        List<Order> list = new ArrayList<>();
        SQLiteDatabase db = dbHelper.getReadableDatabase();

        String sql;
        String[] args;
        if (statusFilter >= 0) {
            sql = "SELECT * FROM Orders WHERE user_id = ? AND status = ? ORDER BY id DESC";
            args = new String[]{String.valueOf(userId), String.valueOf(statusFilter)};
        } else {
            sql = "SELECT * FROM Orders WHERE user_id = ? ORDER BY id DESC";
            args = new String[]{String.valueOf(userId)};
        }

        Cursor cursor = db.rawQuery(sql, args);
        if (cursor.moveToFirst()) {
            do {
                Order order = mapCursorToOrder(cursor);
                order.setOrderItems(getOrderItems(order.getId()));
                list.add(order);
            } while (cursor.moveToNext());
        }
        cursor.close();
        return list;
    }

    public List<Order> getAllOrders(int statusFilter) {
        List<Order> list = new ArrayList<>();
        SQLiteDatabase db = dbHelper.getReadableDatabase();

        String sql;
        String[] args;
        if (statusFilter >= 0) {
            sql = "SELECT * FROM Orders WHERE status = ? ORDER BY id DESC";
            args = new String[]{String.valueOf(statusFilter)};
        } else {
            sql = "SELECT * FROM Orders ORDER BY id DESC";
            args = null;
        }

        Cursor cursor = db.rawQuery(sql, args);
        if (cursor.moveToFirst()) {
            do {
                Order order = mapCursorToOrder(cursor);
                order.setOrderItems(getOrderItems(order.getId()));
                list.add(order);
            } while (cursor.moveToNext());
        }
        cursor.close();
        return list;
    }

    public Order getOrderById(long orderId) {
        SQLiteDatabase db = dbHelper.getReadableDatabase();
        Cursor cursor = db.rawQuery("SELECT * FROM Orders WHERE id = ?", new String[]{String.valueOf(orderId)});
        Order order = null;
        if (cursor.moveToFirst()) {
            order = mapCursorToOrder(cursor);
            order.setOrderItems(getOrderItems(orderId));
        }
        cursor.close();
        return order;
    }

    public List<OrderItem> getOrderItems(long orderId) {
        List<OrderItem> list = new ArrayList<>();
        SQLiteDatabase db = dbHelper.getReadableDatabase();
        Cursor cursor = db.rawQuery("SELECT * FROM OrderItems WHERE order_id = ? ORDER BY id ASC",
                new String[]{String.valueOf(orderId)});
        if (cursor.moveToFirst()) {
            do {
                list.add(new OrderItem(
                        cursor.getLong(cursor.getColumnIndexOrThrow("id")),
                        cursor.getLong(cursor.getColumnIndexOrThrow("order_id")),
                        cursor.getLong(cursor.getColumnIndexOrThrow("drink_id")),
                        cursor.getString(cursor.getColumnIndexOrThrow("drink_name")),
                        cursor.getString(cursor.getColumnIndexOrThrow("size")),
                        cursor.getInt(cursor.getColumnIndexOrThrow("sugar")),
                        cursor.getInt(cursor.getColumnIndexOrThrow("ice")),
                        cursor.getString(cursor.getColumnIndexOrThrow("topping_summary")),
                        cursor.getInt(cursor.getColumnIndexOrThrow("unit_price")),
                        cursor.getInt(cursor.getColumnIndexOrThrow("quantity"))
                ));
            } while (cursor.moveToNext());
        }
        cursor.close();
        return list;
    }

    public boolean updateOrderStatus(long orderId, int newStatus) {
        SQLiteDatabase db = dbHelper.getWritableDatabase();
        ContentValues cv = new ContentValues();
        cv.put("status", newStatus);
        return db.update("Orders", cv, "id = ?", new String[]{String.valueOf(orderId)}) > 0;
    }

    public boolean cancelOrder(long orderId, long userId) {
        SQLiteDatabase db = dbHelper.getWritableDatabase();
        // Chỉ cho phép hủy khi đang Chờ xác nhận (STATUS_PENDING = 0)
        Cursor cursor = db.rawQuery("SELECT status FROM Orders WHERE id = ? AND user_id = ?",
                new String[]{String.valueOf(orderId), String.valueOf(userId)});
        if (cursor.moveToFirst()) {
            int currentStatus = cursor.getInt(0);
            cursor.close();
            if (currentStatus == Order.STATUS_PENDING) {
                ContentValues cv = new ContentValues();
                cv.put("status", Order.STATUS_CANCELLED);
                return db.update("Orders", cv, "id = ?", new String[]{String.valueOf(orderId)}) > 0;
            }
        } else {
            cursor.close();
        }
        return false;
    }

    public int getTotalSpent(long userId) {
        SQLiteDatabase db = dbHelper.getReadableDatabase();
        Cursor cursor = db.rawQuery(
                "SELECT COALESCE(SUM(total_amount), 0) FROM Orders WHERE user_id = ? AND status != ?",
                new String[]{String.valueOf(userId), String.valueOf(Order.STATUS_CANCELLED)}
        );
        int total = 0;
        if (cursor.moveToFirst()) {
            total = cursor.getInt(0);
        }
        cursor.close();
        return total;
    }

    public int getTotalRevenue() {
        SQLiteDatabase db = dbHelper.getReadableDatabase();
        Cursor cursor = db.rawQuery(
                "SELECT COALESCE(SUM(total_amount), 0) FROM Orders WHERE status != ?",
                new String[]{String.valueOf(Order.STATUS_CANCELLED)}
        );
        int total = 0;
        if (cursor.moveToFirst()) {
            total = cursor.getInt(0);
        }
        cursor.close();
        return total;
    }
}
