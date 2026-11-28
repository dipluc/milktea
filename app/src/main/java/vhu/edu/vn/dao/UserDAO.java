package vhu.edu.vn.dao;

import android.content.ContentValues;
import android.content.Context;
import android.database.Cursor;
import android.database.sqlite.SQLiteDatabase;

import vhu.edu.vn.database.DatabaseHelper;
import vhu.edu.vn.models.User;
import vhu.edu.vn.utils.PasswordHasher;

public class UserDAO {
    private final DatabaseHelper dbHelper;

    public UserDAO(Context context) {
        this.dbHelper = DatabaseHelper.getInstance(context);
    }

    public boolean isUsernameExists(String username) {
        SQLiteDatabase db = dbHelper.getReadableDatabase();
        Cursor cursor = db.rawQuery("SELECT id FROM Users WHERE username = ?", new String[]{username});
        boolean exists = cursor.moveToFirst();
        cursor.close();
        return exists;
    }

    public long register(String username, String password, String fullName, String phone, String address) {
        return registerWithEmail(username, password, fullName, phone, address, username + "@gmail.com");
    }

    public long registerWithEmail(String username, String password, String fullName, String phone, String address, String email) {
        if (isUsernameExists(username)) return -1;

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
        cv.put("email", email != null ? email : username + "@gmail.com");
        cv.put("role", 0); // Customer

        return db.insert("Users", null, cv);
    }

    public User login(String username, String password) {
        SQLiteDatabase db = dbHelper.getReadableDatabase();
        Cursor cursor = db.rawQuery(
                "SELECT id, username, password_hash, salt, full_name, phone, address, email, role FROM Users WHERE username = ? OR email = ?",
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
                        cursor.getInt(8)
                );
                cursor.close();
                return user;
            }
        }
        cursor.close();
        return null;
    }

    public User getUserByUsernameOrEmail(String identifier) {
        SQLiteDatabase db = dbHelper.getReadableDatabase();
        Cursor cursor = db.rawQuery(
                "SELECT id, username, password_hash, salt, full_name, phone, address, email, role FROM Users WHERE username = ? OR email = ?",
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
                    cursor.getInt(8)
            );
        }
        cursor.close();
        return user;
    }

    public User getUserById(long userId) {
        SQLiteDatabase db = dbHelper.getReadableDatabase();
        Cursor cursor = db.rawQuery(
                "SELECT id, username, password_hash, salt, full_name, phone, address, email, role FROM Users WHERE id = ?",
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
                    cursor.getInt(8)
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
