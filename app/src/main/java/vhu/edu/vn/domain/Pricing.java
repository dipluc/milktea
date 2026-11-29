package vhu.edu.vn.domain;

public final class Pricing {
    private Pricing() {}
    public static int sizeExtra(String size) {
        switch (size) {
            case "S": return 0;
            case "M": return 6000;
            case "L": return 10000;
            default: throw new IllegalArgumentException("Size không hợp lệ");
        }
    }
    public static int normalizeDiscountPercent(int discountPercent) {
        if (discountPercent < 0 || discountPercent > 100) {
            throw new IllegalArgumentException("Phần trăm giảm giá phải từ 0 đến 100");
        }
        return discountPercent;
    }

    public static int discountedBasePrice(int basePrice, int discountPercent) {
        if (basePrice < 0) throw new IllegalArgumentException("Giá món không hợp lệ");
        int normalized = normalizeDiscountPercent(discountPercent);
        if (normalized == 0) return basePrice;
        if (normalized == 100) return 0;
        return Math.max(0, (int) Math.round(basePrice * (100.0 - normalized) / 100.0));
    }

    public static int unitPrice(int base, String size, int toppings) {
        if (base < 0 || toppings < 0) throw new IllegalArgumentException("Giá món không hợp lệ");
        return Math.addExact(Math.addExact(base, sizeExtra(size)), toppings);
    }
    public static int lineTotal(int unit, int quantity) {
        requireQuantity(quantity);
        return Math.multiplyExact(unit, quantity);
    }
    public static void requireQuantity(int quantity) {
        if (quantity < 1 || quantity > 20)
            throw new IllegalArgumentException("Mỗi món được chọn từ 1 đến 20 phần");
    }
}
