package vhu.edu.vn.dao;

import android.content.ContentValues;
import android.content.Context;
import android.database.Cursor;
import android.database.sqlite.SQLiteDatabase;
import java.util.ArrayList;
import java.util.List;
import vhu.edu.vn.database.DatabaseHelper;
import vhu.edu.vn.domain.CartRules;
import vhu.edu.vn.domain.OrderRules;
import vhu.edu.vn.models.CartItem;
import vhu.edu.vn.models.Order;
import vhu.edu.vn.models.OrderItem;

public class OrderDAO {
    private final DatabaseHelper dbHelper;
    public OrderDAO(Context context) { this(DatabaseHelper.getInstance(context)); }
    public OrderDAO(DatabaseHelper helper) { dbHelper = helper; }

    public long createOrder(Order order, List<CartItem> reviewed) {
        if (order.getRequestKey() == null) order.setRequestKey(java.util.UUID.randomUUID().toString());
        SQLiteDatabase db = dbHelper.getWritableDatabase();
        db.beginTransaction();
        try {
            try (Cursor prior = db.rawQuery("SELECT id FROM Orders WHERE user_id = ? AND request_key = ?",
                    new String[]{String.valueOf(order.getUserId()), order.getRequestKey()})) {
                if (prior.moveToFirst()) return prior.getLong(0);
            }
            List<CartItem> actual = new CartDAO(dbHelper).getCartItems(order.getUserId());
            if (actual.isEmpty()) throw new IllegalStateException("Giỏ hàng đang trống");
            if (!fingerprint(actual).equals(fingerprint(reviewed)))
                throw new IllegalStateException("Giỏ hàng hoặc giá món đã thay đổi. Vui lòng kiểm tra lại");
            int subtotal = 0;
            for (CartItem item : actual) {
                CartRules.validate(item);
                if (item.getDrink() == null || !item.getDrink().isAvailable())
                    throw new IllegalStateException("Có món đã hết hoặc ngừng bán. Vui lòng sửa giỏ hàng");
                subtotal = Math.addExact(subtotal, item.getLineTotal());
            }
            String voucherCode = vhu.edu.vn.domain.VoucherRules.normalizeCode(order.getVoucherCode());
            int discount = 0;
            if (!voucherCode.isEmpty()) {
                vhu.edu.vn.models.Voucher voucher = new VoucherDAO(dbHelper).getVoucherByCode(voucherCode);
                String reason = vhu.edu.vn.domain.VoucherRules.ineligibleReason(voucher, subtotal);
                if (reason != null) {
                    throw new IllegalStateException(reason);
                }
                discount = vhu.edu.vn.domain.VoucherRules.calculateDiscount(voucher, subtotal);
                try (android.database.sqlite.SQLiteStatement stmt = db.compileStatement(
                        "UPDATE Vouchers SET used_count = used_count + 1 WHERE id = ? AND (usage_limit <= 0 OR used_count < usage_limit)")) {
                    stmt.bindLong(1, voucher.getId());
                    if (stmt.executeUpdateDelete() != 1) {
                        throw new IllegalStateException("Voucher " + voucherCode + " đã hết lượt sử dụng");
                    }
                }
            }
            int finalTotal = Math.max(0, subtotal - discount);
            if (finalTotal != order.getTotalAmount()) throw new IllegalStateException("Tổng tiền đã thay đổi. Vui lòng xem lại");
            if (!Order.CASH.equals(order.getPaymentMethod()) && !Order.TRANSFER.equals(order.getPaymentMethod()))
                throw new IllegalArgumentException("Phương thức thanh toán không hợp lệ");
            ContentValues values = new ContentValues();
            values.put("user_id",order.getUserId());
            values.put("created_at",order.getCreatedAt());
            values.put("pickup_time",order.getPickupTime());
            values.put("receiver_name",order.getReceiverName());
            values.put("phone",order.getPhone());
            values.put("address",order.getAddress());
            values.put("payment_method",order.getPaymentMethod());
            values.put("delivery_method",order.getDeliveryMethod());
            values.put("payment_status",Order.UNPAID);
            values.put("request_key",order.getRequestKey());
            values.put("voucher_code", voucherCode);
            values.put("discount_amount", discount);
            values.put("status",Order.STATUS_PENDING);
            values.put("total_amount",finalTotal);
            long id = db.insertOrThrow("Orders",null,values);
            for (CartItem item : actual) {
                ContentValues line = new ContentValues();
                line.put("order_id",id);
                line.put("drink_id",item.getDrinkId());
                line.put("drink_name",item.getDrink().getName());
                line.put("image_uri",item.getDrink().getImageUri());
                line.put("size",item.getSize());
                line.put("sugar",item.getSugar());
                line.put("ice",item.getIce());
                line.put("topping_summary",item.getToppingSummary());
                line.put("unit_price",item.getUnitPrice());
                line.put("quantity",item.getQuantity());
                line.put("note",item.getNote());
                db.insertOrThrow("OrderItems",null,line);
            }
            event(db,id,Order.STATUS_PENDING,Order.UNPAID);
            db.delete("CartItems","user_id = ?",new String[]{String.valueOf(order.getUserId())});
            db.setTransactionSuccessful();
            return id;
        } finally { db.endTransaction(); }
    }
    private String fingerprint(List<CartItem> items) {
        StringBuilder result = new StringBuilder();
        for (CartItem i : items) result.append(i.getId()).append(':').append(i.getDrinkId())
            .append(':').append(i.getSize()).append(':').append(i.getSugar()).append(':').append(i.getIce())
            .append(':').append(CartRules.normalizeToppings(i.getToppingIds()))
            .append(':').append(i.getQuantity()).append(':').append(i.getUnitPrice())
            .append(':').append(CartRules.note(i.getNote()).length()).append(':').append(CartRules.note(i.getNote())).append(';');
        return result.toString();
    }
    private Order map(Cursor c) {
        Order order = new Order(c.getLong(c.getColumnIndexOrThrow("id")),c.getLong(c.getColumnIndexOrThrow("user_id")),
            c.getString(c.getColumnIndexOrThrow("created_at")),c.getString(c.getColumnIndexOrThrow("pickup_time")),
            c.getString(c.getColumnIndexOrThrow("receiver_name")),c.getString(c.getColumnIndexOrThrow("phone")),
            c.getString(c.getColumnIndexOrThrow("address")),c.getString(c.getColumnIndexOrThrow("payment_method")),
            c.getInt(c.getColumnIndexOrThrow("status")),c.getInt(c.getColumnIndexOrThrow("total_amount")));
        order.setDeliveryMethod(c.getString(c.getColumnIndexOrThrow("delivery_method")));
        order.setPaymentStatus(c.getString(c.getColumnIndexOrThrow("payment_status")));
        order.setRequestKey(c.getString(c.getColumnIndexOrThrow("request_key")));
        int voucherIdx = c.getColumnIndex("voucher_code");
        if (voucherIdx >= 0) order.setVoucherCode(c.getString(voucherIdx));
        int discountIdx = c.getColumnIndex("discount_amount");
        if (discountIdx >= 0) order.setDiscountAmount(c.getInt(discountIdx));
        return order;
    }
    public List<Order> getOrdersByUser(long userId,int status) {
        return list("user_id = ?"+(status>=0?" AND status = ?":""),status>=0?new String[]{""+userId,""+status}:new String[]{""+userId});
    }
    public List<Order> getAllOrders(int status) {
        return list(status>=0?"status = ?":"1",status>=0?new String[]{""+status}:null);
    }
    private List<Order> list(String selection,String[] args) {
        List<Order> result = new ArrayList<>();
        try (Cursor c = dbHelper.getReadableDatabase().rawQuery("SELECT * FROM Orders WHERE "+selection+" ORDER BY id DESC",args)) {
            while(c.moveToNext()) {
                Order o=map(c);
                o.setOrderItems(getOrderItems(o.getId()));
                result.add(o);
            }
        }
        return result;
    }
    public Order getOrderById(long id) {
        try(Cursor c=dbHelper.getReadableDatabase().rawQuery("SELECT * FROM Orders WHERE id = ?",new String[]{""+id})) {
            if(!c.moveToFirst()) return null;
            Order o=map(c);
            o.setOrderItems(getOrderItems(id));
            try(Cursor events=dbHelper.getReadableDatabase().rawQuery("SELECT status, MIN(happened_at) FROM OrderEvents WHERE order_id = ? GROUP BY status ORDER BY MIN(happened_at)",new String[]{""+id})) {
                while(events.moveToNext()) o.getStatusTimes().put(events.getInt(0),events.getLong(1));
            }
            return o;
        }
    }
    public List<OrderItem> getOrderItems(long id) {
        List<OrderItem> result=new ArrayList<>();
        try(Cursor c=dbHelper.getReadableDatabase().rawQuery("SELECT * FROM OrderItems WHERE order_id = ? ORDER BY id",new String[]{""+id})) {
            while(c.moveToNext()) {
                OrderItem item=new OrderItem(c.getLong(c.getColumnIndexOrThrow("id")),id,c.getLong(c.getColumnIndexOrThrow("drink_id")),
                    c.getString(c.getColumnIndexOrThrow("drink_name")),c.getString(c.getColumnIndexOrThrow("size")),
                    c.getInt(c.getColumnIndexOrThrow("sugar")),c.getInt(c.getColumnIndexOrThrow("ice")),
                    c.getString(c.getColumnIndexOrThrow("topping_summary")),c.getInt(c.getColumnIndexOrThrow("unit_price")),
                    c.getInt(c.getColumnIndexOrThrow("quantity")));
                item.setNote(c.getString(c.getColumnIndexOrThrow("note")));
                item.setImageUri(c.getString(c.getColumnIndexOrThrow("image_uri")));
                result.add(item);
            }
        }
        return result;
    }
    private boolean isAdmin(long actor) {
        try(Cursor c=dbHelper.getReadableDatabase().rawQuery("SELECT role FROM Users WHERE id = ?",new String[]{""+actor})) {
            return c.moveToFirst() && c.getInt(0)==1;
        }
    }
    public boolean updateOrderStatus(long id,int next,long actor) {
        SQLiteDatabase db=dbHelper.getWritableDatabase();
        db.beginTransaction();
        try {
            Order o=getOrderById(id);
            boolean admin=isAdmin(actor);
            if(o==null || (!admin && o.getUserId()!=actor) || !OrderRules.canTransition(o.getStatus(),next,admin)) return false;
            String payment=o.getPaymentStatus();
            if(next==Order.STATUS_COMPLETED) {
                if(Order.TRANSFER.equals(o.getPaymentMethod()) && !Order.PAID.equals(payment))
                    throw new IllegalStateException("Cần xác nhận chuyển khoản trước khi hoàn thành đơn");
                payment=Order.PAID;
            }
            if(next==Order.STATUS_CANCELLED && Order.PAID.equals(payment)) payment=Order.REFUNDED;
            ContentValues values=new ContentValues();
            values.put("status",next);
            values.put("payment_status",payment);
            int updated=db.update("Orders",values,"id = ? AND status = ?",new String[]{""+id,""+o.getStatus()});
            if(updated!=1) return false;
            if (next == Order.STATUS_CANCELLED && o.getVoucherCode() != null && !o.getVoucherCode().isEmpty()) {
                db.execSQL("UPDATE Vouchers SET used_count = MAX(0, used_count - 1) WHERE code = ?",
                        new Object[]{o.getVoucherCode()});
            }
            event(db,id,next,payment);
            db.setTransactionSuccessful();
            return true;
        } finally { db.endTransaction(); }
    }
    public boolean cancelOrder(long id,long userId) { return updateOrderStatus(id,Order.STATUS_CANCELLED,userId); }
    public boolean updatePayment(long id,long actor,boolean confirm) {
        SQLiteDatabase db=dbHelper.getWritableDatabase();
        db.beginTransaction();
        try {
            Order o=getOrderById(id);
            if(o==null || !Order.TRANSFER.equals(o.getPaymentMethod()) || o.getStatus()==Order.STATUS_CANCELLED || o.getStatus()==Order.STATUS_COMPLETED) return false;
            if(confirm ? !isAdmin(actor) || !Order.REPORTED.equals(o.getPaymentStatus())
                       : o.getUserId()!=actor || !Order.UNPAID.equals(o.getPaymentStatus())) return false;
            String next=confirm?Order.PAID:Order.REPORTED;
            ContentValues values=new ContentValues();
            values.put("payment_status",next);
            if(db.update("Orders",values,"id = ? AND payment_status = ?",new String[]{""+id,o.getPaymentStatus()})!=1) return false;
            event(db,id,o.getStatus(),next);
            db.setTransactionSuccessful();
            return true;
        } finally { db.endTransaction(); }
    }
    private void event(SQLiteDatabase db,long id,int status,String payment) {
        ContentValues values=new ContentValues();
        values.put("order_id",id); values.put("status",status); values.put("payment_status",payment);
        values.put("happened_at",System.currentTimeMillis());
        db.insertOrThrow("OrderEvents",null,values);
    }
    public int getTotalSpent(long userId) { return revenue(" AND user_id = ?",new String[]{""+userId}); }
    public int getTotalRevenue() { return revenue("",null); }
    private int revenue(String extra,String[] args) {
        try(Cursor c=dbHelper.getReadableDatabase().rawQuery("SELECT COALESCE(SUM(total_amount),0) FROM Orders WHERE status = 3 AND payment_status = 'PAID'"+extra,args)) {
            return c.moveToFirst()?Math.toIntExact(c.getLong(0)):0;
        }
    }
}
