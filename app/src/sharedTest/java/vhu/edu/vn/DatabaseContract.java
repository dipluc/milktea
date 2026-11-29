package vhu.edu.vn;
import android.content.Context;
import android.database.Cursor;
import android.database.sqlite.SQLiteDatabase;
import org.junit.*;
import static org.junit.Assert.*;
import java.util.List;
import vhu.edu.vn.database.DatabaseHelper;
import vhu.edu.vn.dao.*;
import vhu.edu.vn.models.*;
public abstract class DatabaseContract {
    protected abstract Context context();
    private DatabaseHelper helper;
    private SQLiteDatabase db;
    private CartDAO cart;
    private OrderDAO orders;
    @Before public void prepare() {
        helper=new DatabaseHelper(context(),null,false); db=helper.getWritableDatabase();
        db.execSQL("INSERT INTO Users(id,username,password_hash,salt,full_name,phone,role) VALUES(1,'customer','hash','salt','Khách','0901234567',0),(2,'admin','hash','salt','Quán','0901234567',1),(3,'other','hash','salt','Khác','0901234567',0)");
        db.execSQL("INSERT INTO Categories(id,name) VALUES(1,'Trà sữa')");
        db.execSQL("INSERT INTO Drinks(id,category_id,name,base_price,is_available) VALUES(1,1,'Trà sữa',35000,1)");
        db.execSQL("INSERT INTO Toppings(id,name,price) VALUES(1,'Trân châu',5000),(2,'Kem',10000)");
        cart=new CartDAO(helper); orders=new OrderDAO(helper);
    }
    @After public void close() { helper.close(); }
    private CartItem item(String toppings,String note,int qty) { return new CartItem(0,1,1,"S",50,70,toppings,qty,note); }
    private Order order(String method) {
        Order o=new Order(0,1,"28/11/2026 10:00","28/11/2026 10:30","Khách","0901234567","Tại quầy",method,0,cart.getCartTotal(1));
        o.setRequestKey("request-1"); return o;
    }
    private long count(String table) {
        try(Cursor c=db.rawQuery("SELECT COUNT(*) FROM "+table,null)) { c.moveToFirst(); return c.getLong(0); }
    }
    @Test public void sameOptionsMergeButDifferentNotesDoNot() {
        cart.addToCart(item("2,1","ít ngọt",1)); cart.addToCart(item("1,2","ít ngọt",2));
        cart.addToCart(item("1,2","không ống hút",1));
        assertEquals(2,cart.getCartItems(1).size()); assertEquals(4,cart.getCartItemCount(1));
    }
    @Test public void editUpdatesExistingRowAndDoesNotAddAgain() {
        long id=cart.addToCart(item("1","",1));
        CartItem updated=item("2","ghi chú",3); updated.setId(id); cart.updateItem(updated);
        assertEquals(1,cart.getCartItems(1).size()); assertEquals(3,cart.getCartItem(id,1).getQuantity());
        assertEquals("ghi chú",cart.getCartItem(id,1).getNote());
    }
    @Test public void quantityOverflowKeepsOriginalCart() {
        cart.addToCart(item("","",20));
        try { cart.addToCart(item("","",1)); fail(); } catch(IllegalArgumentException expected) {}
        assertEquals(20,cart.getCartItemCount(1));
    }
    @Test public void cartWritesAreScopedToUser() {
        long id=cart.addToCart(item("","",1));
        assertFalse(cart.updateQuantity(id,3,5)); assertFalse(cart.deleteCartItem(id,3));
        assertNull(cart.getCartItem(id,3)); assertEquals(1,cart.getCartItemCount(1));
    }
    @Test public void orderSnapshotPreservesNotePriceAndIdempotency() {
        cart.addToCart(item("1","để riêng",2)); Order o=order(Order.CASH);
        List<CartItem> reviewed=cart.getCartItems(1);
        long id=orders.createOrder(o,reviewed);
        assertEquals(0,cart.getCartItemCount(1));
        assertEquals(id,orders.createOrder(o,reviewed)); assertEquals(1,count("Orders"));
        db.execSQL("UPDATE Drinks SET base_price=99000, name='Đổi tên' WHERE id=1");
        Order saved=orders.getOrderById(id);
        assertEquals(80000,saved.getTotalAmount());
        assertEquals("Trà sữa",saved.getOrderItems().get(0).getDrinkName());
        assertEquals("để riêng",saved.getOrderItems().get(0).getNote());
    }
    @Test public void lineInsertFailureRollsBackOrderAndKeepsCart() {
        cart.addToCart(item("","",1)); Order o=order(Order.CASH);
        db.execSQL("CREATE TRIGGER fail_line BEFORE INSERT ON OrderItems BEGIN SELECT RAISE(ABORT,'test'); END");
        try { orders.createOrder(o,cart.getCartItems(1)); fail(); } catch(android.database.sqlite.SQLiteException expected) {}
        assertEquals(0,count("Orders")); assertEquals(1,cart.getCartItemCount(1)); assertEquals(0,count("OrderEvents"));
    }
    @Test public void priceChangeRequiresReview() {
        cart.addToCart(item("","",1)); Order o=order(Order.CASH); List<CartItem> reviewed=cart.getCartItems(1);
        db.execSQL("UPDATE Drinks SET base_price=40000 WHERE id=1");
        try { orders.createOrder(o,reviewed); fail(); } catch(IllegalStateException expected) {}
        assertEquals(0,count("Orders")); assertEquals(1,cart.getCartItemCount(1));
    }
    @Test public void archivedOrUnavailableDrinkCannotBeOrdered() {
        cart.addToCart(item("","",1)); Order o=order(Order.CASH); List<CartItem> reviewed=cart.getCartItems(1);
        new DrinkDAO(helper).deleteDrink(1);
        try { orders.createOrder(o,reviewed); fail(); } catch(IllegalStateException expected) {}
        assertEquals(1,cart.getCartItemCount(1)); assertEquals(0,count("Orders"));
    }
    @Test public void transferRequiresReportAndAdminConfirmation() {
        cart.addToCart(item("","",1)); long id=orders.createOrder(order(Order.TRANSFER),cart.getCartItems(1));
        assertFalse(orders.updatePayment(id,1,true));
        assertFalse(orders.updatePayment(id,3,false));
        assertFalse(orders.updatePayment(id,2,true));
        assertTrue(orders.updatePayment(id,1,false)); assertTrue(orders.updatePayment(id,2,true));
        assertFalse(orders.updateOrderStatus(id,3,2));
        assertTrue(orders.updateOrderStatus(id,1,2)); assertTrue(orders.updateOrderStatus(id,2,2));
        assertTrue(orders.updateOrderStatus(id,3,2)); assertEquals(35000,orders.getTotalRevenue());
        assertFalse(orders.cancelOrder(id,1)); assertFalse(orders.updateOrderStatus(id,0,2));
    }
    @Test public void unpaidTransferCannotCompleteAndRefundIsSimulated() {
        cart.addToCart(item("","",1)); long id=orders.createOrder(order(Order.TRANSFER),cart.getCartItems(1));
        assertTrue(orders.updateOrderStatus(id,1,2)); assertTrue(orders.updateOrderStatus(id,2,2));
        try { orders.updateOrderStatus(id,3,2); fail(); } catch(IllegalStateException expected) {}
        assertEquals(0,orders.getTotalRevenue());
        assertTrue(orders.updatePayment(id,1,false)); assertTrue(orders.updatePayment(id,2,true));
        assertTrue(orders.updateOrderStatus(id,4,2)); assertEquals(Order.REFUNDED,orders.getOrderById(id).getPaymentStatus());
        assertEquals(0,orders.getTotalRevenue());
    }
    @Test public void legacyMigrationKeepsRowsWithoutInventingEvents() {
        try(SQLiteDatabase old=SQLiteDatabase.create(null)) {
            old.execSQL("CREATE TABLE Drinks(id INTEGER PRIMARY KEY, image_uri TEXT)");
            old.execSQL("CREATE TABLE OrderItems(id INTEGER PRIMARY KEY,order_id INTEGER,drink_id INTEGER,unit_price INTEGER,quantity INTEGER)");
            old.execSQL("CREATE TABLE Orders(id INTEGER PRIMARY KEY,user_id INTEGER,address TEXT,payment_method TEXT,status INTEGER,total_amount INTEGER)");
            old.execSQL("INSERT INTO Drinks VALUES(1,'img')");
            old.execSQL("INSERT INTO Orders VALUES(1,1,'Lấy tại quầy (quán)','Tiền mặt khi nhận hàng (COD)',3,0)");
            old.execSQL("INSERT INTO OrderItems VALUES(1,1,1,35000,2)");
            helper.onUpgrade(old,4,5);
            try(Cursor c=old.rawQuery("SELECT total_amount,delivery_method,payment_status FROM Orders",null)) {
                assertTrue(c.moveToFirst()); assertEquals(70000,c.getInt(0)); assertEquals(Order.PICKUP,c.getString(1)); assertEquals(Order.PAID,c.getString(2));
            }
            try(Cursor c=old.rawQuery("SELECT COUNT(*) FROM OrderEvents",null)) { c.moveToFirst(); assertEquals(0,c.getInt(0)); }
        }
    }
    @Test public void voucherDiscountAppliesTracksUsageAndRestoresOnCancel() {
        VoucherDAO voucherDAO = new VoucherDAO(helper);
        Voucher v = new Voucher(0, "test10", "Giảm 10k", "Đơn từ 30k", Voucher.TYPE_FIXED, 10000, 0, 30000, 1, 0, 1);
        long vId = voucherDAO.insertVoucher(v);
        assertTrue(vId > 0);

        cart.addToCart(item("", "", 1)); // 35,000
        Order o = new Order(0, 1, "29/11/2026 10:00", "29/11/2026 10:30", "Khách", "0901234567", "Tại quầy", Order.CASH, 0, 25000);
        o.setRequestKey("voucher-req-1");
        o.setVoucherCode("TEST10");
        o.setDiscountAmount(10000);

        long orderId = orders.createOrder(o, cart.getCartItems(1));
        Order saved = orders.getOrderById(orderId);
        assertEquals(25000, saved.getTotalAmount());
        assertEquals(10000, saved.getDiscountAmount());
        assertEquals("TEST10", saved.getVoucherCode());
        assertEquals(1, voucherDAO.getVoucherByCode("TEST10").getUsedCount());

        DrinkStats stats = new DrinkDAO(helper).getDrinkStats();
        assertEquals(1, stats.getTotalCupsSold());
        assertEquals("Trà sữa", stats.getTopDrinkName());

        assertTrue(orders.cancelOrder(orderId, 1));
        assertEquals(0, voucherDAO.getVoucherByCode("TEST10").getUsedCount());
    }

    @Test public void drinkDealHotDiscountPersistsAndAppliesInCartAndOrderIncluding100Percent() {
        DrinkDAO drinkDAO = new DrinkDAO(helper);
        Drink drink = drinkDAO.getDrinkById(1, 1);
        assertNotNull(drink);
        drink.setDiscountPercent(50);
        assertTrue(drinkDAO.updateDrink(drink));

        Drink reloaded = drinkDAO.getDrinkById(1, 1);
        assertEquals(50, reloaded.getDiscountPercent());
        assertTrue(reloaded.hasDiscount());
        assertEquals("DEAL HOT -50%", reloaded.getDealHotBadgeText());
        assertEquals(17500, reloaded.getDiscountedBasePrice());

        cart.addToCart(item("1", "", 2)); // (17500 + 0 + 5000) * 2 = 45000
        List<CartItem> items50 = cart.getCartItems(1);
        assertEquals(22500, items50.get(0).getUnitPrice());
        assertEquals(45000, cart.getCartTotal(1));

        // Changing discount to 100% requires price re-check before ordering
        reloaded.setDiscountPercent(100);
        assertTrue(drinkDAO.updateDrink(reloaded));
        Order staleOrder = order(Order.CASH);
        staleOrder.setTotalAmount(45000);
        try {
            orders.createOrder(staleOrder, items50);
            fail();
        } catch (IllegalStateException expected) {}

        // Refresh reviewed items at 100% discount (free base, +5000 topping each)
        List<CartItem> items100 = cart.getCartItems(1);
        assertEquals(5000, items100.get(0).getUnitPrice());
        Order freshOrder = new Order(0, 1, "29/11/2026 10:00", "29/11/2026 10:30", "Khách", "0901234567", "Tại quầy", Order.CASH, 0, 10000);
        freshOrder.setRequestKey("deal-100-req");
        long orderId = orders.createOrder(freshOrder, items100);
        Order saved = orders.getOrderById(orderId);
        assertEquals(10000, saved.getTotalAmount());
        assertEquals(5000, saved.getOrderItems().get(0).getUnitPrice());
    }
}
