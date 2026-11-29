package vhu.edu.vn.dao;

import android.content.ContentValues;
import android.content.Context;
import android.database.Cursor;
import android.database.sqlite.SQLiteDatabase;

import vhu.edu.vn.database.DatabaseHelper;
import vhu.edu.vn.models.User;
import vhu.edu.vn.utils.PasswordHasher;

public class UserDAO {
    public boolean isEmailExists(String email,long excludingUserId) {
        try(Cursor c=dbHelper.getReadableDatabase().rawQuery("SELECT 1 FROM Users WHERE LOWER(email)=LOWER(?) AND id != ?",new String[]{email.trim(),""+excludingUserId})) {
            return c.moveToFirst();
        }
    }
    public boolean updateProfile(long userId,String fullName,String phone,String address,String email) {
        if(!vhu.edu.vn.utils.Validator.isValidEmail(email)) throw new IllegalArgumentException("Email không hợp lệ");
        if(isEmailExists(email,userId)) throw new IllegalArgumentException("Email đã được sử dụng");
        ContentValues values=new ContentValues();
        values.put("full_name",fullName); values.put("phone",phone); values.put("address",address); values.put("email",email.trim());
        return dbHelper.getWritableDatabase().update("Users",values,"id = ?",new String[]{""+userId})==1;
    }

    private final DatabaseHelper dbHelper;

    public UserDAO(Context context) { this(DatabaseHelper.getInstance(context)); }
    public UserDAO(DatabaseHelper helper) {
        this.dbHelper = helper;
    }

    public boolean isUsernameExists(String username) {
        SQLiteDatabase db = dbHelper.getReadableDatabase();
        Cursor cursor = db.rawQuery("SELECT id FROM Users WHERE username = ?", new String[]{username});
        boolean exists = cursor.moveToFirst();
        cursor.close();
        return exists;
    }

    public long register(String username, String password, String fullName, String phone, String address) {
        return registerWithEmail(username, password, fullName, phone, address, "");
    }

    public long registerWithEmail(String username, String password, String fullName, String phone, String address, String email) {
        if (isUsernameExists(username)) return -1;
        if (!vhu.edu.vn.utils.Validator.isValidEmail(email) || isEmailExists(email,-1)) throw new IllegalArgumentException("Email không hợp lệ hoặc đã được dùng");

        SQLiteDatabase db = dbHelper.getWritableDatabase();
        String salt = PasswordHasher.generateSalt();
        String hash = PasswordHasher.hashPassword(password, salt);

        ContentValues cv = new ContentValues();
        cv.put("username", username);
        cv.put("password_hash", hash);
        cv.put("salt", salt);
        cv.put("full_name", fullName);
        cv.put("phone", phone);
        cv.put("address", address != null ? address : "");
        cv.put("email", email != null ? email.trim() : username + "@gmail.com");
        cv.put("role", 0); // Customer

        return db.insert("Users", null, cv);
    }

    public User login(String username, String password) {
        SQLiteDatabase db = dbHelper.getReadableDatabase();
        Cursor cursor = db.rawQuery(
                "SELECT id, username, password_hash, salt, full_name, phone, address, email, role, is_active FROM Users WHERE username = ? OR LOWER(email) = LOWER(?)",
                new String[]{username, username}
        );

        if (cursor.moveToFirst()) {
            String salt = cursor.getString(3);
            String hash = cursor.getString(2);
            if (PasswordHasher.verifyPassword(password, salt, hash)) {
                User user = new User(
                        cursor.getLong(0),
                        cursor.getString(1),
                        hash,
                        salt,
                        cursor.getString(4),
                        cursor.getString(5),
                        cursor.getString(6),
                        cursor.getString(7),
                        cursor.getInt(8),
                        cursor.getInt(9) != 0
                );
                cursor.close();
                return user;
            }
        }
        cursor.close();
        return null;
    }

    /** Trả về user kể cả khi tài khoản đã bị khóa, để LoginActivity báo đúng lý do từ chối. */
    public User loginIgnoringActiveState(String username, String password) {
        SQLiteDatabase db = dbHelper.getReadableDatabase();
        Cursor cursor = db.rawQuery(
                "SELECT id, username, password_hash, salt, full_name, phone, address, email, role, is_active FROM Users WHERE username = ? OR LOWER(email) = LOWER(?)",
                new String[]{username, username}
        );
        User user = null;
        if (cursor.moveToFirst()) {
            String salt = cursor.getString(3);
            String hash = cursor.getString(2);
            if (PasswordHasher.verifyPassword(password, salt, hash)) {
                user = new User(
                        cursor.getLong(0), cursor.getString(1), hash, salt,
                        cursor.getString(4), cursor.getString(5), cursor.getString(6),
                        cursor.getString(7), cursor.getInt(8), cursor.getInt(9) != 0
                );
            }
        }
        cursor.close();
        return user;
    }

    /** Danh sách khách hàng (role = 0) kèm số đơn và tổng chi tiêu đã thanh toán, dùng cho màn Quản lý khách hàng. */
    public java.util.List<vhu.edu.vn.models.Customer> getAllCustomers() {
        java.util.List<vhu.edu.vn.models.Customer> result = new java.util.ArrayList<>();
        SQLiteDatabase db = dbHelper.getReadableDatabase();
        try (Cursor c = db.rawQuery(
                "SELECT u.id, u.username, u.full_name, u.phone, u.email, u.address, u.is_active, " +
                        "(SELECT COUNT(*) FROM Orders o WHERE o.user_id = u.id) AS order_count, " +
                        "COALESCE((SELECT SUM(o.total_amount) FROM Orders o WHERE o.user_id = u.id AND o.status = 3 AND o.payment_status = 'PAID'), 0) AS total_spent " +
                        "FROM Users u WHERE u.role = 0 ORDER BY u.full_name COLLATE NOCASE", null)) {
            while (c.moveToNext()) {
                result.add(new vhu.edu.vn.models.Customer(
                        c.getLong(0), c.getString(1), c.getString(2), c.getString(3),
                        c.getString(4), c.getString(5), c.getInt(6) != 0, c.getInt(7), c.getInt(8)
                ));
            }
        }
        return result;
    }

    /** Khóa/Mở khóa tài khoản khách hàng. */
    public boolean setActive(long userId, boolean active) {
        ContentValues cv = new ContentValues();
        cv.put("is_active", active ? 1 : 0);
        return dbHelper.getWritableDatabase().update("Users", cv, "id = ? AND role = 0", new String[]{String.valueOf(userId)}) > 0;
    }

    public User getUserByUsernameOrEmail(String identifier) {
        SQLiteDatabase db = dbHelper.getReadableDatabase();
        Cursor cursor = db.rawQuery(
                "SELECT id, username, password_hash, salt, full_name, phone, address, email, role, is_active FROM Users WHERE username = ? OR LOWER(email) = LOWER(?)",
                new String[]{identifier, identifier}
        );

        User user = null;
        if (cursor.moveToFirst()) {
            user = new User(
                    cursor.getLong(0),
                    cursor.getString(1),
                    cursor.getString(2),
                    cursor.getString(3),
                    cursor.getString(4),
                    cursor.getString(5),
                    cursor.getString(6),
                    cursor.getString(7),
                    cursor.getInt(8),
                    cursor.getInt(9) != 0
            );
        }
        cursor.close();
        return user;
    }

    public User getUserById(long userId) {
        SQLiteDatabase db = dbHelper.getReadableDatabase();
        Cursor cursor = db.rawQuery(
                "SELECT id, username, password_hash, salt, full_name, phone, address, email, role, is_active FROM Users WHERE id = ?",
                new String[]{String.valueOf(userId)}
        );

        User user = null;
        if (cursor.moveToFirst()) {
            user = new User(
                    cursor.getLong(0),
                    cursor.getString(1),
                    cursor.getString(2),
                    cursor.getString(3),
                    cursor.getString(4),
                    cursor.getString(5),
                    cursor.getString(6),
                    cursor.getString(7),
                    cursor.getInt(8),
                    cursor.getInt(9) != 0
            );
        }
        cursor.close();
        return user;
    }

    public boolean updateProfile(long userId, String fullName, String phone, String address) {
        SQLiteDatabase db = dbHelper.getWritableDatabase();
        ContentValues cv = new ContentValues();
        cv.put("full_name", fullName);
        cv.put("phone", phone);
        cv.put("address", address);
        int rows = db.update("Users", cv, "id = ?", new String[]{String.valueOf(userId)});
        return rows > 0;
    }

    public boolean changePassword(long userId, String oldPassword, String newPassword) {
        User user = getUserById(userId);
        if (user == null) return false;

        if (!PasswordHasher.verifyPassword(oldPassword, user.getSalt(), user.getPasswordHash())) {
            return false;
        }

        SQLiteDatabase db = dbHelper.getWritableDatabase();
        String newSalt = PasswordHasher.generateSalt();
        String newHash = PasswordHasher.hashPassword(newPassword, newSalt);

        ContentValues cv = new ContentValues();
        cv.put("password_hash", newHash);
        cv.put("salt", newSalt);

        int rows = db.update("Users", cv, "id = ?", new String[]{String.valueOf(userId)});
        return rows > 0;
    }

    public boolean resetPassword(long userId, String newPassword) {
        SQLiteDatabase db = dbHelper.getWritableDatabase();
        String newSalt = PasswordHasher.generateSalt();
        String newHash = PasswordHasher.hashPassword(newPassword, newSalt);

        ContentValues cv = new ContentValues();
        cv.put("password_hash", newHash);
        cv.put("salt", newSalt);

        int rows = db.update("Users", cv, "id = ?", new String[]{String.valueOf(userId)});
        return rows > 0;
    }
}
