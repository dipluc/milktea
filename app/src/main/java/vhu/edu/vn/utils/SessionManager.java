package vhu.edu.vn.utils;

import android.content.Context;
import android.content.SharedPreferences;
import androidx.appcompat.app.AppCompatDelegate;

import vhu.edu.vn.models.User;

public class SessionManager {
    private static final String PREF_NAME = "MilkTeaSession";
    private static final String KEY_USER_ID = "user_id";
    private static final String KEY_USERNAME = "username";
    private static final String KEY_FULL_NAME = "full_name";
    private static final String KEY_PHONE = "phone";
    private static final String KEY_ADDRESS = "address";
    private static final String KEY_ROLE = "role";
    private static final String KEY_DARK_MODE = "dark_mode";
    private static final String KEY_SELECTED_VOUCHER = "selected_voucher_code";

    private static User transientUser;
    private final SharedPreferences pref;
    private final SharedPreferences.Editor editor;

    public SessionManager(Context context) {
        pref = context.getSharedPreferences(PREF_NAME, Context.MODE_PRIVATE);
        editor = pref.edit();
    }

    public void saveUser(User user, boolean remember) {
        logout();
        if(remember) saveUser(user);
        else transientUser=user;
    }

    public void saveUser(User user) {
        transientUser=null;
        editor.putLong(KEY_USER_ID, user.getId());
        editor.putString(KEY_USERNAME, user.getUsername());
        editor.putString(KEY_FULL_NAME, user.getFullName());
        editor.putString(KEY_PHONE, user.getPhone());
        editor.putString(KEY_ADDRESS, user.getAddress());
        editor.putInt(KEY_ROLE, user.getRole());
        editor.apply();
    }

    public void updateUserProfile(String fullName, String phone, String address) {
        if(transientUser!=null) {
            transientUser.setFullName(fullName); transientUser.setPhone(phone); transientUser.setAddress(address); return;
        }
        editor.putString(KEY_FULL_NAME, fullName);
        editor.putString(KEY_PHONE, phone);
        editor.putString(KEY_ADDRESS, address);
        editor.apply();
    }

    public long getUserId() {
        if(transientUser!=null) return transientUser.getId();
        return pref.getLong(KEY_USER_ID, -1);
    }

    public String getUsername() {
        if(transientUser!=null) return transientUser.getUsername();
        return pref.getString(KEY_USERNAME, "");
    }

    public String getFullName() {
        if(transientUser!=null) return transientUser.getFullName();
        return pref.getString(KEY_FULL_NAME, "Khách hàng");
    }

    public String getPhone() {
        if(transientUser!=null) return transientUser.getPhone();
        return pref.getString(KEY_PHONE, "");
    }

    public String getAddress() {
        if(transientUser!=null) return transientUser.getAddress();
        return pref.getString(KEY_ADDRESS, "");
    }

    public int getRole() {
        if(transientUser!=null) return transientUser.getRole();
        return pref.getInt(KEY_ROLE, 0);
    }

    public boolean isAdmin() {
        return getRole() == 1;
    }

    public boolean isLoggedIn() {
        return getUserId() != -1;
    }

    public void logout() {
        transientUser=null;
        boolean darkMode = isDarkMode();
        editor.clear();
        editor.putBoolean(KEY_DARK_MODE, darkMode);
        editor.apply();
    }

    public boolean isDarkMode() {
        return pref.getBoolean(KEY_DARK_MODE, false);
    }

    public void setDarkMode(boolean enabled) {
        editor.putBoolean(KEY_DARK_MODE, enabled);
        editor.apply();
        if (enabled) {
            AppCompatDelegate.setDefaultNightMode(AppCompatDelegate.MODE_NIGHT_YES);
        } else {
            AppCompatDelegate.setDefaultNightMode(AppCompatDelegate.MODE_NIGHT_NO);
        }
    }

    public void applyTheme() {
        if (isDarkMode()) {
            AppCompatDelegate.setDefaultNightMode(AppCompatDelegate.MODE_NIGHT_YES);
        } else {
            AppCompatDelegate.setDefaultNightMode(AppCompatDelegate.MODE_NIGHT_NO);
        }
    }

    public void setSelectedVoucherCode(String code) {
        if (code == null || code.trim().isEmpty()) {
            editor.remove(KEY_SELECTED_VOUCHER).apply();
        } else {
            editor.putString(KEY_SELECTED_VOUCHER, vhu.edu.vn.domain.VoucherRules.normalizeCode(code)).apply();
        }
    }

    public String getSelectedVoucherCode() {
        return pref.getString(KEY_SELECTED_VOUCHER, "");
    }

    public void clearSelectedVoucherCode() {
        editor.remove(KEY_SELECTED_VOUCHER).apply();
    }
}
