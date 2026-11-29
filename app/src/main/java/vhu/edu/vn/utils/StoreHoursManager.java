package vhu.edu.vn.utils;

import android.content.Context;
import android.content.SharedPreferences;

import java.util.Calendar;

/**
 * Lưu & tính toán giờ hoạt động của cửa hàng (dùng SharedPreferences, không cần DB).
 * Admin cấu hình trong SettingsActivity; MainActivity hiển thị banner cho khách khi cửa hàng đóng cửa.
 */
public class StoreHoursManager {
    private static final String PREF_NAME = "StoreHoursPrefs";
    private static final String KEY_OPEN_HOUR = "open_hour";
    private static final String KEY_OPEN_MINUTE = "open_minute";
    private static final String KEY_CLOSE_HOUR = "close_hour";
    private static final String KEY_CLOSE_MINUTE = "close_minute";
    private static final String KEY_MANUAL_CLOSED = "manual_closed";
    private static final String KEY_BUSINESS_NAME = "tax_business_name";
    private static final String KEY_TAX_CODE = "tax_code";
    private static final String KEY_TAX_REGIME = "tax_regime";
    private static final String KEY_TAX_INCLUDE_PENDING = "tax_include_pending";

    private static final int DEFAULT_OPEN_HOUR = 8;
    private static final int DEFAULT_CLOSE_HOUR = 22;

    private final SharedPreferences pref;

    public StoreHoursManager(Context context) {
        pref = context.getApplicationContext().getSharedPreferences(PREF_NAME, Context.MODE_PRIVATE);
    }

    public int getOpenHour() { return pref.getInt(KEY_OPEN_HOUR, DEFAULT_OPEN_HOUR); }
    public int getOpenMinute() { return pref.getInt(KEY_OPEN_MINUTE, 0); }
    public int getCloseHour() { return pref.getInt(KEY_CLOSE_HOUR, DEFAULT_CLOSE_HOUR); }
    public int getCloseMinute() { return pref.getInt(KEY_CLOSE_MINUTE, 0); }

    /** Admin chủ động đóng cửa (nghỉ lễ, hết hàng...) bất kể giờ giấc. */
    public boolean isManuallyClosed() { return pref.getBoolean(KEY_MANUAL_CLOSED, false); }

    public void setHours(int openHour, int openMinute, int closeHour, int closeMinute) {
        pref.edit()
                .putInt(KEY_OPEN_HOUR, openHour)
                .putInt(KEY_OPEN_MINUTE, openMinute)
                .putInt(KEY_CLOSE_HOUR, closeHour)
                .putInt(KEY_CLOSE_MINUTE, closeMinute)
                .apply();
    }

    public void setManuallyClosed(boolean closed) {
        pref.edit().putBoolean(KEY_MANUAL_CLOSED, closed).apply();
    }

    public String getOpenTimeLabel() { return formatTime(getOpenHour(), getOpenMinute()); }
    public String getCloseTimeLabel() { return formatTime(getCloseHour(), getCloseMinute()); }

    private String formatTime(int hour, int minute) {
        return String.format(java.util.Locale.getDefault(), "%02d:%02d", hour, minute);
    }

    /** Cửa hàng có đang mở cửa hay không, dựa trên giờ hiện tại + cờ đóng cửa thủ công. */
    public boolean isOpenNow() {
        Calendar now = Calendar.getInstance();
        return isOpenAt(now.get(Calendar.HOUR_OF_DAY), now.get(Calendar.MINUTE));
    }

    /** Kiểm tra một khung giờ cụ thể (HH:mm) có nằm trong thời gian hoạt động khi quán không tạm đóng hay không. */
    public boolean isOpenAt(int hour, int minute) {
        if (isManuallyClosed()) return false;
        return isWithinOperatingHours(hour, minute);
    }

    /** Kiểm tra khung giờ (HH:mm) có nằm trong khung giờ mở/đóng cửa đã cấu hình hay không. */
    public boolean isWithinOperatingHours(int hour, int minute) {
        return vhu.edu.vn.domain.OrderRules.isWithinStoreHours(
                hour, minute, getOpenHour(), getOpenMinute(), getCloseHour(), getCloseMinute()
        );
    }

    /** Gợi ý thời điểm nhận món mặc định phù hợp với giờ mở/đóng cửa. */
    public long suggestPickupTimeMillis(long nowMillis) {
        return vhu.edu.vn.domain.OrderRules.suggestPickupTimeMillis(
                nowMillis, getOpenHour(), getOpenMinute(), getCloseHour(), getCloseMinute()
        );
    }

    public String getClosedShortLabel() {
        if (isManuallyClosed()) {
            return "Đang tạm đóng cửa";
        }
        return "Đang đóng cửa · Mở lại lúc " + getOpenTimeLabel();
    }

    public String getClosedShortLabel(Context context) {
        if (context == null) return getClosedShortLabel();
        if (isManuallyClosed()) {
            return context.getString(vhu.edu.vn.R.string.store_closed_manual_short);
        }
        return context.getString(vhu.edu.vn.R.string.store_closed_schedule_short_fmt, getOpenTimeLabel());
    }

    public String getClosedNotice() {
        if (isManuallyClosed()) {
            return "Cửa hàng đang tạm đóng cửa nên chưa thể nhận đơn lúc này.";
        }
        return "Đang trong thời gian đóng cửa (mở cửa " + getOpenTimeLabel() + " – " + getCloseTimeLabel() + "). Vui lòng quay lại đặt hàng sau nhé.";
    }

    public String getClosedNotice(Context context) {
        if (context == null) return getClosedNotice();
        if (isManuallyClosed()) {
            return context.getString(vhu.edu.vn.R.string.store_closed_manual_notice);
        }
        return context.getString(vhu.edu.vn.R.string.store_closed_schedule_notice_fmt, getOpenTimeLabel(), getCloseTimeLabel());
    }

    public String getBusinessName() {
        return pref.getString(KEY_BUSINESS_NAME, "Hộ kinh doanh Trà Chưa · Nguyễn Trãi");
    }

    public void setBusinessName(String name) {
        String clean = name == null || name.trim().isEmpty()
                ? "Hộ kinh doanh Trà Chưa · Nguyễn Trãi"
                : name.trim();
        pref.edit().putString(KEY_BUSINESS_NAME, clean).apply();
    }

    public String getTaxCode() {
        return pref.getString(KEY_TAX_CODE, "");
    }

    public void setTaxCode(String taxCode) {
        pref.edit().putString(KEY_TAX_CODE, taxCode == null ? "" : taxCode.trim()).apply();
    }

    public String getTaxRegimeName() {
        return pref.getString(KEY_TAX_REGIME, vhu.edu.vn.domain.TaxReportCalculator.TaxRegime.HOUSEHOLD_FB.name());
    }

    public void setTaxRegimeName(String regimeName) {
        pref.edit().putString(KEY_TAX_REGIME, regimeName).apply();
    }

    public boolean isIncludePendingInTax() {
        return pref.getBoolean(KEY_TAX_INCLUDE_PENDING, false);
    }

    public void setIncludePendingInTax(boolean includePending) {
        pref.edit().putBoolean(KEY_TAX_INCLUDE_PENDING, includePending).apply();
    }
}
