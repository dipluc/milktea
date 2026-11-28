package vhu.edu.vn.utils;

import java.text.DecimalFormat;
import java.text.DecimalFormatSymbols;
import java.util.Locale;

public class MoneyFormatter {

    public static String format(int amount) {
        DecimalFormatSymbols symbols = new DecimalFormatSymbols(new Locale("vi", "VN"));
        symbols.setGroupingSeparator('.');
        DecimalFormat formatter = new DecimalFormat("#,###", symbols);
        return formatter.format(amount) + " ₫";
    }

    public static String formatWithSign(int amount) {
        if (amount > 0) {
            return "+" + format(amount);
        } else if (amount == 0) {
            return "+0 ₫";
        } else {
            return format(amount);
        }
    }
}
