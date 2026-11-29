package vhu.edu.vn.domain;

import vhu.edu.vn.models.Order;

public final class OrderRules {
    private OrderRules() {}
    public static boolean canTransition(int from, int to, boolean admin) {
        if (from == Order.STATUS_COMPLETED || from == Order.STATUS_CANCELLED) return false;
        if (to == Order.STATUS_CANCELLED) return admin || from == Order.STATUS_PENDING;
        return admin && to == from + 1 && to <= Order.STATUS_COMPLETED;
    }
    public static boolean validPickup(long requested, long now) {
        return requested >= now + 15 * 60_000L;
    }

    public static boolean isWithinStoreHours(int hour, int minute, int openHour, int openMinute, int closeHour, int closeMinute) {
        int targetMinutes = hour * 60 + minute;
        int openMinutes = openHour * 60 + openMinute;
        int closeMinutes = closeHour * 60 + closeMinute;
        if (openMinutes == closeMinutes) return true;
        if (openMinutes < closeMinutes) {
            return targetMinutes >= openMinutes && targetMinutes < closeMinutes;
        }
        return targetMinutes >= openMinutes || targetMinutes < closeMinutes;
    }

    /**
     * Tính thời điểm nhận món mặc định hợp lệ theo giờ mở/đóng cửa và quy tắc tối thiểu +15 phút.
     * Nếu now + 20 phút đã nằm trong giờ phục vụ -> giữ nguyên now + 20 phút.
     * Nếu sát giờ đóng cửa nhưng now + 15 phút vẫn còn kịp -> lùi về trước giờ đóng cửa 1 phút.
     * Nếu giờ hiện tại trước giờ mở cửa -> gợi ý đúng giờ mở cửa (hoặc +15 phút nếu sát giờ).
     * Nếu đã quá giờ đóng cửa hôm nay -> gợi ý giờ mở cửa ngày hôm sau.
     */
    public static long suggestPickupTimeMillis(long nowMillis, int openHour, int openMinute, int closeHour, int closeMinute) {
        long minValid = nowMillis + 15 * 60_000L;
        long preferred = nowMillis + 20 * 60_000L;

        java.util.Calendar cal = java.util.Calendar.getInstance();
        cal.setTimeInMillis(preferred);
        cal.set(java.util.Calendar.SECOND, 0);
        cal.set(java.util.Calendar.MILLISECOND, 0);

        if (isWithinStoreHours(cal.get(java.util.Calendar.HOUR_OF_DAY), cal.get(java.util.Calendar.MINUTE),
                openHour, openMinute, closeHour, closeMinute)) {
            return Math.max(cal.getTimeInMillis(), minValid);
        }

        int openMinutes = openHour * 60 + openMinute;
        int closeMinutes = closeHour * 60 + closeMinute;
        if (openMinutes == closeMinutes) {
            return Math.max(cal.getTimeInMillis(), minValid);
        }

        // Trường hợp giờ trong ngày bình thường (open < close)
        if (openMinutes < closeMinutes) {
            java.util.Calendar todayOpen = java.util.Calendar.getInstance();
            todayOpen.setTimeInMillis(nowMillis);
            todayOpen.set(java.util.Calendar.HOUR_OF_DAY, openHour);
            todayOpen.set(java.util.Calendar.MINUTE, openMinute);
            todayOpen.set(java.util.Calendar.SECOND, 0);
            todayOpen.set(java.util.Calendar.MILLISECOND, 0);

            if (todayOpen.getTimeInMillis() >= minValid) {
                return todayOpen.getTimeInMillis();
            }

            java.util.Calendar todayLastValid = java.util.Calendar.getInstance();
            todayLastValid.setTimeInMillis(nowMillis);
            todayLastValid.set(java.util.Calendar.HOUR_OF_DAY, closeHour);
            todayLastValid.set(java.util.Calendar.MINUTE, closeMinute);
            todayLastValid.set(java.util.Calendar.SECOND, 0);
            todayLastValid.set(java.util.Calendar.MILLISECOND, 0);
            todayLastValid.add(java.util.Calendar.MINUTE, -1);

            if (todayLastValid.getTimeInMillis() >= minValid && todayLastValid.getTimeInMillis() >= todayOpen.getTimeInMillis()) {
                return todayLastValid.getTimeInMillis();
            }

            todayOpen.add(java.util.Calendar.DAY_OF_MONTH, 1);
            return todayOpen.getTimeInMillis();
        }

        // Trường hợp bán qua đêm (open > close, vd 20:00 -> 02:00):
        // Nếu đang ở khoảng nghỉ ban ngày [close..open), lấy giờ mở cửa hôm nay nếu >= minValid
        java.util.Calendar nextOpen = java.util.Calendar.getInstance();
        nextOpen.setTimeInMillis(nowMillis);
        nextOpen.set(java.util.Calendar.HOUR_OF_DAY, openHour);
        nextOpen.set(java.util.Calendar.MINUTE, openMinute);
        nextOpen.set(java.util.Calendar.SECOND, 0);
        nextOpen.set(java.util.Calendar.MILLISECOND, 0);
        if (nextOpen.getTimeInMillis() >= minValid) {
            return nextOpen.getTimeInMillis();
        }
        nextOpen.add(java.util.Calendar.DAY_OF_MONTH, 1);
        return nextOpen.getTimeInMillis();
    }
}
