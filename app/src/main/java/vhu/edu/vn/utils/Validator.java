package vhu.edu.vn.utils;

public class Validator {
    public static boolean isValidEmail(String email) {
        return email != null && email.length() <= 254 && email.matches("^[A-Za-z0-9.!#$%&'*+/=?^_`{|}~-]+@[A-Za-z0-9-]+(?:\\.[A-Za-z0-9-]+)+$");
    }


    // Tên đăng nhập: 4-20 ký tự, không dấu, không khoảng trắng
    public static boolean isValidUsername(String username) {
        if (username == null) return false;
        return username.matches("^[a-zA-Z0-9_]{4,20}$");
    }

    // Mật khẩu: Tối thiểu 6 ký tự
    public static boolean isValidPassword(String password) {
        return password != null && password.length() >= 6;
    }

    // Số điện thoại: 10 chữ số, bắt đầu bằng 0
    public static boolean isValidPhone(String phone) {
        if (phone == null) return false;
        return phone.matches("^0\\d{9}$");
    }

    // Giá món: Số nguyên > 0
    public static boolean isValidPrice(int price) {
        return price > 0 && price <= 10_000_000;
    }

    // Phần trăm giảm giá: 0 - 100
    public static boolean isValidDiscountPercent(int discountPercent) {
        return discountPercent >= 0 && discountPercent <= 100;
    }

    // Số lượng: 1–20 mỗi dòng
    public static boolean isValidQuantity(int quantity) {
        return quantity >= 1 && quantity <= 20;
    }

    // Tên món/người nhận/địa chỉ không được rỗng
    public static boolean isNotEmpty(String text) {
        return text != null && !text.trim().isEmpty();
    }
}
