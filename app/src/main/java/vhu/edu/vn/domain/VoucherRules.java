package vhu.edu.vn.domain;

import android.content.Context;

import java.util.Locale;
import vhu.edu.vn.R;
import vhu.edu.vn.models.Voucher;
import vhu.edu.vn.utils.MoneyFormatter;

public final class VoucherRules {
    private VoucherRules() {}

    public static String normalizeCode(String raw) {
        if (raw == null) return "";
        return raw.trim().toUpperCase(Locale.ROOT);
    }

    public static void validateForSave(Voucher v) {
        validateForSave(null, v);
    }

    public static void validateForSave(Context context, Voucher v) {
        if (v == null) {
            throw new IllegalArgumentException(context != null
                    ? context.getString(R.string.voucher_err_invalid)
                    : "Thông tin voucher không hợp lệ");
        }
        String code = normalizeCode(v.getCode());
        if (!code.matches("[A-Z0-9_-]{3,20}")) {
            throw new IllegalArgumentException(context != null
                    ? context.getString(R.string.voucher_err_code)
                    : "Mã voucher phải gồm 3–20 ký tự chữ in hoa, số, '-' hoặc '_'");
        }
        v.setCode(code);
        if (v.getTitle() == null || v.getTitle().trim().isEmpty()) {
            throw new IllegalArgumentException(context != null
                    ? context.getString(R.string.voucher_err_title)
                    : "Vui lòng nhập tiêu đề voucher");
        }
        v.setTitle(v.getTitle().trim());
        v.setDescription(v.getDescription().trim());

        String type = v.getDiscountType();
        if (!Voucher.TYPE_FIXED.equals(type) && !Voucher.TYPE_PERCENT.equals(type)) {
            throw new IllegalArgumentException(context != null
                    ? context.getString(R.string.voucher_err_type)
                    : "Loại giảm giá không hợp lệ");
        }
        if (v.getDiscountValue() <= 0) {
            throw new IllegalArgumentException(context != null
                    ? context.getString(R.string.voucher_err_value)
                    : "Giá trị giảm phải lớn hơn 0");
        }
        if (Voucher.TYPE_PERCENT.equals(type) && v.getDiscountValue() > 100) {
            throw new IllegalArgumentException(context != null
                    ? context.getString(R.string.voucher_err_percent)
                    : "Phần trăm giảm chỉ từ 1% đến 100%");
        }
        if (v.getMaxDiscount() < 0) {
            throw new IllegalArgumentException(context != null
                    ? context.getString(R.string.voucher_err_max)
                    : "Giảm tối đa không hợp lệ");
        }
        if (v.getMinOrderAmount() < 0) {
            throw new IllegalArgumentException(context != null
                    ? context.getString(R.string.voucher_err_min_order)
                    : "Đơn tối thiểu không hợp lệ");
        }
        if (v.getUsageLimit() < 0) {
            throw new IllegalArgumentException(context != null
                    ? context.getString(R.string.voucher_err_limit)
                    : "Giới hạn lượt dùng không hợp lệ");
        }
    }

    public static boolean isEligible(Voucher v, int subtotal) {
        return ineligibleReason(v, subtotal) == null;
    }

    public static String ineligibleReason(Voucher v, int subtotal) {
        if (v == null) return "Không tìm thấy mã voucher";
        if (!v.isActive()) return "Voucher " + v.getCode() + " đã tạm ngưng áp dụng";
        if (!v.hasRemainingUses()) return "Voucher " + v.getCode() + " đã hết lượt sử dụng";
        if (subtotal < v.getMinOrderAmount()) {
            return "Đơn hàng cần tối thiểu " + MoneyFormatter.format(v.getMinOrderAmount()) + " để dùng mã " + v.getCode();
        }
        return null;
    }

    public static String ineligibleReason(Context context, Voucher v, int subtotal) {
        if (context == null) return ineligibleReason(v, subtotal);
        if (v == null) return context.getString(R.string.voucher_err_not_found);
        if (!v.isActive()) return context.getString(R.string.voucher_err_inactive_fmt, v.getCode());
        if (!v.hasRemainingUses()) return context.getString(R.string.voucher_err_out_fmt, v.getCode());
        if (subtotal < v.getMinOrderAmount()) {
            return context.getString(
                    R.string.voucher_err_min_fmt,
                    MoneyFormatter.format(v.getMinOrderAmount()),
                    v.getCode()
            );
        }
        return null;
    }

    public static int calculateDiscount(Voucher v, int subtotal) {
        if (subtotal <= 0 || !isEligible(v, subtotal)) return 0;
        int raw;
        if (v.isPercent()) {
            raw = (int) (((long) subtotal * v.getDiscountValue()) / 100L);
            if (v.getMaxDiscount() > 0) {
                raw = Math.min(raw, v.getMaxDiscount());
            }
        } else {
            raw = v.getDiscountValue();
        }
        return Math.max(0, Math.min(subtotal, raw));
    }

    public static String formatDiscountBadge(Voucher v) {
        if (v == null) return "";
        if (v.isPercent()) {
            return "-" + v.getDiscountValue() + "%";
        }
        return "-" + MoneyFormatter.format(v.getDiscountValue());
    }
}
