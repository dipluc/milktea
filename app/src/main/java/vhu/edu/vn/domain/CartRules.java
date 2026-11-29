package vhu.edu.vn.domain;

import java.util.TreeSet;
import java.util.stream.Collectors;
import vhu.edu.vn.models.CartItem;

public final class CartRules {
    private CartRules() {}
    public static String normalizeToppings(String input) {
        TreeSet<Long> ids = new TreeSet<>();
        if (input != null && !input.trim().isEmpty()) {
            for (String token : input.split(",")) {
                long id = Long.parseLong(token.trim());
                if (id <= 0) throw new IllegalArgumentException("Topping không hợp lệ");
                ids.add(id);
            }
        }
        return ids.stream().map(String::valueOf).collect(Collectors.joining(","));
    }
    public static String note(String value) { return value == null ? "" : value.trim(); }
    public static void validate(CartItem item) {
        Pricing.requireQuantity(item.getQuantity());
        Pricing.sizeExtra(item.getSize());
        if (!percent(item.getSugar()) || !percent(item.getIce()))
            throw new IllegalArgumentException("Mức đường hoặc đá không hợp lệ");
        item.setToppingIds(normalizeToppings(item.getToppingIds()));
        item.setNote(note(item.getNote()));
    }
    private static boolean percent(int value) {
        return value == 0 || value == 30 || value == 50 || value == 70 || value == 100;
    }
}
