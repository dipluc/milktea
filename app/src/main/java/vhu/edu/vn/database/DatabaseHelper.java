package vhu.edu.vn.database;

import android.content.ContentValues;
import android.content.Context;
import android.database.sqlite.SQLiteDatabase;
import android.database.sqlite.SQLiteOpenHelper;

import vhu.edu.vn.utils.PasswordHasher;

public class DatabaseHelper extends SQLiteOpenHelper {

    private static final String DATABASE_NAME = "MilkTeaDB.db";
    private static final int DATABASE_VERSION = 8;

    private static DatabaseHelper instance;
    private final boolean seed;

    public static synchronized DatabaseHelper getInstance(Context context) {
        if (instance == null) {
            instance = new DatabaseHelper(context.getApplicationContext());
        }
        return instance;
    }

    public DatabaseHelper(Context context) {
        this(context, DATABASE_NAME, true);
    }

    /** A null name creates an isolated in-memory database for integration tests. */
    public DatabaseHelper(Context context, String name, boolean seed) {
        super(context, name, null, DATABASE_VERSION);
        this.seed = seed;
    }

    @Override
    public void onConfigure(SQLiteDatabase db) {
        super.onConfigure(db);
        db.setForeignKeyConstraintsEnabled(true);
    }

    @Override
    public void onCreate(SQLiteDatabase db) {
        // 1. Users
        db.execSQL("CREATE TABLE Users (" +
                "id INTEGER PRIMARY KEY AUTOINCREMENT, " +
                "username TEXT UNIQUE NOT NULL, " +
                "password_hash TEXT NOT NULL, " +
                "salt TEXT NOT NULL, " +
                "full_name TEXT NOT NULL, " +
                "phone TEXT NOT NULL, " +
                "address TEXT, " +
                "email TEXT, " +
                "role INTEGER NOT NULL DEFAULT 0, " +
                "is_active INTEGER NOT NULL DEFAULT 1)");

        // 2. Categories
        db.execSQL("CREATE TABLE Categories (" +
                "id INTEGER PRIMARY KEY AUTOINCREMENT, " +
                "name TEXT NOT NULL, " +
                "icon TEXT)");

        // 3. Drinks
        db.execSQL("CREATE TABLE Drinks (" +
                "id INTEGER PRIMARY KEY AUTOINCREMENT, " +
                "category_id INTEGER NOT NULL, " +
                "name TEXT NOT NULL, " +
                "description TEXT, " +
                "base_price INTEGER NOT NULL, " +
                "discount_percent INTEGER NOT NULL DEFAULT 0, " +
                "image_uri TEXT, " +
                "is_available INTEGER NOT NULL DEFAULT 1, " +
                "FOREIGN KEY(category_id) REFERENCES Categories(id) ON DELETE RESTRICT)");

        // 4. Toppings
        db.execSQL("CREATE TABLE Toppings (" +
                "id INTEGER PRIMARY KEY AUTOINCREMENT, " +
                "name TEXT NOT NULL, " +
                "price INTEGER NOT NULL)");

        // 5. Favorites
        db.execSQL("CREATE TABLE Favorites (" +
                "user_id INTEGER NOT NULL, " +
                "drink_id INTEGER NOT NULL, " +
                "PRIMARY KEY(user_id, drink_id), " +
                "FOREIGN KEY(user_id) REFERENCES Users(id) ON DELETE CASCADE, " +
                "FOREIGN KEY(drink_id) REFERENCES Drinks(id) ON DELETE CASCADE)");

        // 6. CartItems
        db.execSQL("CREATE TABLE CartItems (" +
                "id INTEGER PRIMARY KEY AUTOINCREMENT, " +
                "user_id INTEGER NOT NULL, " +
                "drink_id INTEGER NOT NULL, " +
                "size TEXT NOT NULL, " +
                "sugar INTEGER NOT NULL, " +
                "ice INTEGER NOT NULL, " +
                "topping_ids TEXT, " +
                "quantity INTEGER NOT NULL, " +
                "note TEXT, " +
                "FOREIGN KEY(user_id) REFERENCES Users(id) ON DELETE CASCADE, " +
                "FOREIGN KEY(drink_id) REFERENCES Drinks(id) ON DELETE CASCADE)");

        // 7. Orders
        db.execSQL("CREATE TABLE Orders (" +
                "id INTEGER PRIMARY KEY AUTOINCREMENT, " +
                "user_id INTEGER NOT NULL, " +
                "created_at TEXT NOT NULL, " +
                "pickup_time TEXT, " +
                "receiver_name TEXT NOT NULL, " +
                "phone TEXT NOT NULL, " +
                "address TEXT NOT NULL, " +
                "payment_method TEXT NOT NULL, " +
                "status INTEGER NOT NULL DEFAULT 0, " +
                "total_amount INTEGER NOT NULL, " +
                "FOREIGN KEY(user_id) REFERENCES Users(id) ON DELETE CASCADE)");

        // 8. OrderItems
        db.execSQL("CREATE TABLE OrderItems (" +
                "id INTEGER PRIMARY KEY AUTOINCREMENT, " +
                "order_id INTEGER NOT NULL, " +
                "drink_id INTEGER NOT NULL, " +
                "drink_name TEXT NOT NULL, " +
                "size TEXT NOT NULL, " +
                "sugar INTEGER NOT NULL, " +
                "ice INTEGER NOT NULL, " +
                "topping_summary TEXT, " +
                "unit_price INTEGER NOT NULL, " +
                "quantity INTEGER NOT NULL, " +
                "FOREIGN KEY(order_id) REFERENCES Orders(id) ON DELETE CASCADE, " +
                "FOREIGN KEY(drink_id) REFERENCES Drinks(id))");

        migrateToV5(db);
        migrateToV7(db);
        migrateToV8(db);
        if (seed) seedData(db);
    }

    private void seedData(SQLiteDatabase db) {
        // Seed Users: 1 Admin and 1 Customer
        String adminSalt = PasswordHasher.generateSalt();
        String adminHash = PasswordHasher.hashPassword("admin123", adminSalt);
        ContentValues adminCv = new ContentValues();
        adminCv.put("username", "admin");
        adminCv.put("password_hash", adminHash);
        adminCv.put("salt", adminSalt);
        adminCv.put("full_name", "Quản Trị Viên");
        adminCv.put("phone", "0901234567");
        adminCv.put("address", "Cửa hàng Trà Chưa - Nguyễn Trãi, Q.5");
        adminCv.put("email", "admin@trachua.vn");
        adminCv.put("role", 1); // 1 = Admin
        db.insert("Users", null, adminCv);

        String userSalt = PasswordHasher.generateSalt();
        String userHash = PasswordHasher.hashPassword("123456", userSalt);

        // Seed Customer 1: linhnguyen (matching mockup screens)
        ContentValues userCv1 = new ContentValues();
        userCv1.put("username", "linhnguyen");
        userCv1.put("password_hash", userHash);
        userCv1.put("salt", userSalt);
        userCv1.put("full_name", "Nguyễn Khánh Linh");
        userCv1.put("phone", "0912345678");
        userCv1.put("address", "24 Nguyễn Trãi, P. Bến Thành, TP.HCM");
        userCv1.put("email", "linhnguyen@gmail.com");
        userCv1.put("role", 0); // 0 = Customer
        long userId = db.insert("Users", null, userCv1);

        // Seed Customer 2: linh
        ContentValues userCv2 = new ContentValues();
        userCv2.put("username", "linh");
        userCv2.put("password_hash", userHash);
        userCv2.put("salt", userSalt);
        userCv2.put("full_name", "Khánh Linh");
        userCv2.put("phone", "0912345678");
        userCv2.put("address", "123 Nguyễn Trãi, Phường 2, Quận 5, TP.HCM");
        userCv2.put("email", "linh@gmail.com");
        userCv2.put("role", 0); // 0 = Customer
        db.insert("Users", null, userCv2);

        // Seed Categories
        String[][] categories = {
                {"Trà sữa", "ic_cup_soda"},
                {"Trà trái cây", "ic_citrus"},
                {"Cà phê", "ic_coffee"},
                {"Đá xay", "ic_snowflake"},
                {"Topping & Ăn vặt", "ic_cookie"}
        };
        for (String[] cat : categories) {
            ContentValues cv = new ContentValues();
            cv.put("name", cat[0]);
            cv.put("icon", cat[1]);
            db.insert("Categories", null, cv);
        }

        // Seed Toppings
        Object[][] toppings = {
                {"Trân châu đen", 5000},
                {"Trân châu trắng", 6000},
                {"Thạch trái cây", 5000},
                {"Pudding trứng", 7000},
                {"Kem cheese", 10000},
                {"Thạch nha đam", 6000}
        };
        for (Object[] top : toppings) {
            ContentValues cv = new ContentValues();
            cv.put("name", (String) top[0]);
            cv.put("price", (Integer) top[1]);
            db.insert("Toppings", null, cv);
        }

        // Seed 25 rich items across 5 categories
        Object[][] drinks = {
                // Trà sữa (Cat 1)
                {1, "Trà sữa trân châu", "Trà đen thơm • sữa béo dịu • trân châu đường đen dẻo", 35000, "img_tra_sua_tran_chau", 1},
                {1, "Trà sữa truyền thống", "Trà đen ủ đậm đà kết hợp sữa tươi béo ngậy thơm ngon", 32000, "img_tra_sua_truyen_thong", 1},
                {1, "Trà sữa nướng trân châu", "Vị trà nướng thơm lừng quyện cùng trân châu dẻo quánh", 38000, "img_tra_sua_nuong_tran_chau", 1},
                {1, "Trà sữa khoai môn", "Vị khoai môn ngọt bùi thơm béo quyến rũ ngây ngất", 40000, "img_tra_sua_khoai_mon", 1},
                {1, "Trà sữa Macchiato", "Lớp kem phô mai Macchiato béo ngậy phủ trên nền trà thơm", 42000, "img_tra_sua_thach_macchiato", 1},
                {1, "Trà sữa Socola đậm vị", "Socola nguyên chất kết hợp trà sữa béo thanh đậm đà", 39000, "img_tra_sua_socola", 1},
                {1, "Trà sữa Thái xanh", "Trà Thái xanh thơm mát thanh khiết mát lạnh ngất ngây", 35000, "img_tra_sua_thai_xanh", 1},
                {1, "Trà sữa Hoàng Gia Earl Grey", "Trà Earl Grey cao cấp ủ chuẩn phong cách Hoàng Gia Anh", 45000, "img_tra_sua_hieu_hoang_gia", 1},
                {1, "Trà sữa Hokkaido Caramel", "Sốt Caramel Nhật Bản ngọt ngào quyến rũ béo bùi", 44000, "img_tra_sua_susu", 1},
                {1, "Matcha sữa kem béo", "Matcha Uji Nhật Bản • sữa tươi béo thơm • kem cheese mặn", 42000, "img_matcha_sua", 1},
                {1, "Trà sữa Oolong nướng", "Oolong rang khói thơm đậm đà kết hợp sữa tươi thanh mát", 38000, "img_welcome_drink", 1},

                // Trà trái cây (Cat 2)
                {2, "Trà đào cam sả", "Trà đen hảo hạng ướp hương đào thơm mát • sả tươi • cam sành", 39000, "img_tra_dao_cam_sa", 1},
                {2, "Trà sen vàng", "Hạt sen tươi bùi béo kết hợp củ năng giòn và trà ô long thanh dịu", 45000, "img_banner_drink", 1},
                {2, "Trà chanh dây Kiwi nhiệt đới", "Vị chanh dây tươi mát hòa quyện mứt Kiwi mọng nước", 39000, "img_tra_chanh_day_kiwi", 1},
                {2, "Trà bưởi hồng vải thiều", "Trà nhài thanh nhẹ kết hợp tép bưởi hồng & vải thiều tươi", 42000, "img_tra_buoi_hong_vai", 1},

                // Cà phê (Cat 3)
                {3, "Cà phê muối", "Phin cà phê đậm đà hòa quyện lớp kem sữa muối biển béo ngậy", 29000, "img_welcome_drink", 1},
                {3, "Cà phê muối trân châu", "Cà phê phin đậm đà phủ kem muối mặn béo & trân châu dẻo", 35000, "img_ca_phe_muoi_tran_chau", 1},
                {3, "Bạc xỉu ba tầng", "Sữa tươi béo ngọt, sữa đặc và lớp cà phê nguyên chất nồng nàn", 32000, "img_tra_sua_tran_chau", 1},

                // Đá xay (Cat 4)
                {4, "Matcha đá xay", "Matcha tuyết nhuyễn mịn mát lạnh phủ kem bông vani thơm lừng", 45000, "img_matcha_sua", 1},

                // Topping & Bánh ngọt / Ăn vặt (Cat 5)
                {5, "Bánh Macaron Pastel (Set 3 cái)", "Bánh Macaron Pháp giòn xốp nhân kem tươi ngọt dịu mát", 35000, "img_banh_macaron_pastel", 1},
                {5, "Bánh Souffle Pancake Nhật Bản", "Bánh Pancake bông xốp phủ bơ chảy & mật ong thơm ngọt", 45000, "img_banh_pancake_souffle", 1},
                {5, "Bánh Croissant Bơ Pháp", "Bánh sừng bò ngàn lớp thơm lừng hương bơ nhập khẩu", 29000, "img_banh_croissant_bo", 1},
                {5, "Bánh Tart trứng Bồ Đào Nha", "Vỏ bánh giòn rụm nhân kem trứng béo ngậy nướng xém vàng", 25000, "img_banh_tart_trung_bo_dao", 1},
                {5, "Combo Bánh ngọt & Tart trứng", "Khay bánh nướng tổng hợp giòn thơm thưởng thức cùng trà", 55000, "img_combo_snack_ngon", 1},
                {5, "Bánh tráng phơi sương", "Bánh tráng dẻo Trảng Bàng cuốn bơ béo, hành phi và muối tôm", 25000, "img_welcome_drink", 1}
        };

        long firstDrinkId = 1;
        for (Object[] d : drinks) {
            ContentValues cv = new ContentValues();
            cv.put("category_id", (Integer) d[0]);
            cv.put("name", (String) d[1]);
            cv.put("description", (String) d[2]);
            cv.put("base_price", (Integer) d[3]);
            cv.put("image_uri", (String) d[4]);
            cv.put("is_available", (Integer) d[5]);
            long dId = db.insert("Drinks", null, cv);
            if (firstDrinkId == 1) firstDrinkId = dId;
        }

        // Seed 1 Favorite for sample customer
        ContentValues favCv = new ContentValues();
        favCv.put("user_id", userId);
        favCv.put("drink_id", 1);
        db.insert("Favorites", null, favCv);

        // Seed 1 Sample Order for history demonstration
        ContentValues orderCv = new ContentValues();
        orderCv.put("user_id", userId);
        orderCv.put("created_at", "08/11/2026 09:30");
        orderCv.put("pickup_time", "08/11/2026 10:15");
        orderCv.put("receiver_name", "Khánh Linh");
        orderCv.put("phone", "0912345678");
        orderCv.put("address", "123 Nguyễn Trãi, Phường 2, Quận 5, TP.HCM");
        orderCv.put("payment_method", "CASH");
        orderCv.put("delivery_method", "DELIVERY");
        orderCv.put("status", 0); // 0 = Chờ xác nhận
        orderCv.put("total_amount", 115000);
        long orderId = db.insert("Orders", null, orderCv);

        ContentValues eventCv = new ContentValues();
        eventCv.put("order_id", orderId);
        eventCv.put("status", 0);
        eventCv.put("payment_status", "UNPAID");
        eventCv.put("happened_at", System.currentTimeMillis());
        db.insert("OrderEvents", null, eventCv);

        // Seed OrderItems
        ContentValues oiCv1 = new ContentValues();
        oiCv1.put("order_id", orderId);
        oiCv1.put("drink_id", 1);
        oiCv1.put("drink_name", "Trà sữa trân châu");
        oiCv1.put("image_uri", "img_tra_sua_tran_chau");
        oiCv1.put("size", "L");
        oiCv1.put("sugar", 70);
        oiCv1.put("ice", 50);
        oiCv1.put("topping_summary", "Trân châu đen (+5.000 ₫), Kem cheese (+10.000 ₫)");
        oiCv1.put("unit_price", 60000); // 35000 + 10000 (size L) + 5000 + 10000
        oiCv1.put("quantity", 1);
        db.insert("OrderItems", null, oiCv1);

        ContentValues oiCv2 = new ContentValues();
        oiCv2.put("order_id", orderId);
        oiCv2.put("drink_id", 10);
        oiCv2.put("drink_name", "Matcha sữa kem béo");
        oiCv2.put("image_uri", "img_matcha_sua");
        oiCv2.put("size", "M");
        oiCv2.put("sugar", 50);
        oiCv2.put("ice", 70);
        oiCv2.put("topping_summary", "Pudding trứng (+7.000 ₫)");
        oiCv2.put("unit_price", 55000); // 42000 + 6000 + 7000
        oiCv2.put("quantity", 1);
        db.insert("OrderItems", null, oiCv2);

        // Seed 3 sample Vouchers
        Object[][] vouchers = {
                {"TRACHUA10", "Giảm 10.000 ₫", "Áp dụng cho đơn hàng từ 50.000 ₫", "FIXED", 10000, 0, 50000, 100, 0, 1},
                {"MOIBAN15", "Giảm 15% tối đa 20.000 ₫", "Ưu đãi dành cho đơn từ 60.000 ₫", "PERCENT", 15, 20000, 60000, 50, 0, 1},
                {"NGOTNGAO5K", "Giảm 5.000 ₫ mọi đơn từ 30.000 ₫", "Thưởng thức vị trà êm dịu mỗi ngày", "FIXED", 5000, 0, 30000, 0, 0, 1}
        };
        for (Object[] v : vouchers) {
            ContentValues vCv = new ContentValues();
            vCv.put("code", (String) v[0]);
            vCv.put("title", (String) v[1]);
            vCv.put("description", (String) v[2]);
            vCv.put("discount_type", (String) v[3]);
            vCv.put("discount_value", (Integer) v[4]);
            vCv.put("max_discount", (Integer) v[5]);
            vCv.put("min_order_amount", (Integer) v[6]);
            vCv.put("usage_limit", (Integer) v[7]);
            vCv.put("used_count", (Integer) v[8]);
            vCv.put("is_active", (Integer) v[9]);
            db.insert("Vouchers", null, vCv);
        }
    }

    @Override
    public void onUpgrade(SQLiteDatabase db, int oldVersion, int newVersion) {
        if (oldVersion < 4 && tableExists(db, "Users")) db.execSQL("ALTER TABLE Users ADD COLUMN email TEXT");
        if (oldVersion < 5) migrateToV5(db);
        if (oldVersion < 6 && tableExists(db, "Users")) db.execSQL("ALTER TABLE Users ADD COLUMN is_active INTEGER NOT NULL DEFAULT 1");
        if (oldVersion < 7) migrateToV7(db);
        if (oldVersion < 8) migrateToV8(db);
    }

    private boolean tableExists(SQLiteDatabase db, String tableName) {
        try (android.database.Cursor c = db.rawQuery(
                "SELECT 1 FROM sqlite_master WHERE type='table' AND name=?", new String[]{tableName})) {
            return c.moveToFirst();
        }
    }

    private boolean columnExists(SQLiteDatabase db, String tableName, String columnName) {
        try (android.database.Cursor c = db.rawQuery("PRAGMA table_info(" + tableName + ")", null)) {
            int nameIdx = c.getColumnIndex("name");
            while (c.moveToNext()) {
                if (nameIdx >= 0 && columnName.equalsIgnoreCase(c.getString(nameIdx))) {
                    return true;
                }
            }
            return false;
        }
    }

    private void migrateToV5(SQLiteDatabase db) {
        db.execSQL("ALTER TABLE Drinks ADD COLUMN is_archived INTEGER NOT NULL DEFAULT 0");
        db.execSQL("ALTER TABLE OrderItems ADD COLUMN note TEXT NOT NULL DEFAULT ''");
        db.execSQL("ALTER TABLE OrderItems ADD COLUMN image_uri TEXT");
        db.execSQL("UPDATE OrderItems SET image_uri = (SELECT image_uri FROM Drinks WHERE id = OrderItems.drink_id)");
        db.execSQL("ALTER TABLE Orders ADD COLUMN delivery_method TEXT NOT NULL DEFAULT 'PICKUP'");
        db.execSQL("ALTER TABLE Orders ADD COLUMN payment_status TEXT NOT NULL DEFAULT 'UNPAID'");
        db.execSQL("ALTER TABLE Orders ADD COLUMN request_key TEXT");
        db.execSQL("CREATE UNIQUE INDEX order_request_key ON Orders(user_id, request_key)");
        db.execSQL("CREATE TABLE OrderEvents (id INTEGER PRIMARY KEY AUTOINCREMENT, order_id INTEGER NOT NULL, status INTEGER NOT NULL, payment_status TEXT NOT NULL, happened_at INTEGER NOT NULL, FOREIGN KEY(order_id) REFERENCES Orders(id) ON DELETE CASCADE)");
        db.execSQL("UPDATE Orders SET delivery_method = CASE WHEN address LIKE 'Lấy tại quầy%' THEN 'PICKUP' ELSE 'DELIVERY' END");
        db.execSQL("UPDATE Orders SET payment_method = CASE WHEN payment_method LIKE '%Chuyển khoản%' THEN 'TRANSFER' ELSE 'CASH' END");
        // Legacy orders do not have trustworthy payment timestamps; no fabricated events.
        db.execSQL("UPDATE Orders SET payment_status = 'PAID' WHERE status = 3");
        db.execSQL("UPDATE Orders SET total_amount = (SELECT SUM(unit_price * quantity) FROM OrderItems WHERE order_id = Orders.id) WHERE EXISTS (SELECT 1 FROM OrderItems WHERE order_id = Orders.id)");
    }

    private void migrateToV7(SQLiteDatabase db) {
        db.execSQL("CREATE TABLE IF NOT EXISTS Vouchers (" +
                "id INTEGER PRIMARY KEY AUTOINCREMENT, " +
                "code TEXT UNIQUE NOT NULL, " +
                "title TEXT NOT NULL, " +
                "description TEXT NOT NULL DEFAULT '', " +
                "discount_type TEXT NOT NULL, " +
                "discount_value INTEGER NOT NULL, " +
                "max_discount INTEGER NOT NULL DEFAULT 0, " +
                "min_order_amount INTEGER NOT NULL DEFAULT 0, " +
                "usage_limit INTEGER NOT NULL DEFAULT 0, " +
                "used_count INTEGER NOT NULL DEFAULT 0, " +
                "is_active INTEGER NOT NULL DEFAULT 1)");
        if (tableExists(db, "Orders")) {
            if (!columnExists(db, "Orders", "voucher_code")) {
                db.execSQL("ALTER TABLE Orders ADD COLUMN voucher_code TEXT NOT NULL DEFAULT ''");
            }
            if (!columnExists(db, "Orders", "discount_amount")) {
                db.execSQL("ALTER TABLE Orders ADD COLUMN discount_amount INTEGER NOT NULL DEFAULT 0");
            }
        }
    }

    private void migrateToV8(SQLiteDatabase db) {
        if (tableExists(db, "Drinks") && !columnExists(db, "Drinks", "discount_percent")) {
            db.execSQL("ALTER TABLE Drinks ADD COLUMN discount_percent INTEGER NOT NULL DEFAULT 0");
        }
    }
}
