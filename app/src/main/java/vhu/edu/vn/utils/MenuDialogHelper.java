package vhu.edu.vn.utils;

import android.app.Activity;
import android.graphics.Color;
import android.view.LayoutInflater;
import android.view.View;
import android.widget.FrameLayout;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.TextView;

import com.google.android.material.bottomsheet.BottomSheetDialog;

import vhu.edu.vn.R;

public class MenuDialogHelper {

    public interface OnOptionClickListener {
        void onOptionClick(int optionId);
    }

    public static final int OPTION_FAVORITES = 1;
    public static final int OPTION_CART = 2;
    public static final int OPTION_ORDERS = 3;
    public static final int OPTION_ADMIN_MANAGE = 4;
    public static final int OPTION_SETTINGS = 5;
    public static final int OPTION_LOGOUT = 6;

    public static final int OPTION_EDIT_DRINK = 10;
    public static final int OPTION_DELETE_DRINK = 11;

    public static void showTopMainMenu(Activity activity, boolean isAdmin, OnOptionClickListener listener) {
        BottomSheetDialog dialog = new BottomSheetDialog(activity);
        View view = LayoutInflater.from(activity).inflate(R.layout.dialog_custom_menu, null);

        TextView tvTitle = view.findViewById(R.id.tv_menu_dialog_title);
        TextView tvSubtitle = view.findViewById(R.id.tv_menu_dialog_subtitle);
        LinearLayout container = view.findViewById(R.id.layout_menu_options);

        tvTitle.setText("Tùy chọn ứng dụng");
        tvSubtitle.setText("Trà Chưa • Cửa hàng trà sữa cao cấp");

        addOptionRow(activity, container, R.drawable.ic_heart, "Món yêu thích", "Xem danh sách món bạn đã lưu yêu thích", false, () -> {
            dialog.dismiss();
            if (listener != null) listener.onOptionClick(OPTION_FAVORITES);
        });

        addOptionRow(activity, container, R.drawable.ic_shopping_bag, "Giỏ hàng", "Xem và quản lý món trong giỏ", false, () -> {
            dialog.dismiss();
            if (listener != null) listener.onOptionClick(OPTION_CART);
        });

        addOptionRow(activity, container, R.drawable.ic_receipt_text, "Lịch sử đơn hàng", "Theo dõi tiến trình đơn hàng của bạn", false, () -> {
            dialog.dismiss();
            if (listener != null) listener.onOptionClick(OPTION_ORDERS);
        });

        if (isAdmin) {
            addOptionRow(activity, container, R.drawable.ic_settings_2, "Quản lý món (Admin)", "Thêm, sửa, xóa và bật/tắt bán nhanh đồ uống", false, () -> {
                dialog.dismiss();
                if (listener != null) listener.onOptionClick(OPTION_ADMIN_MANAGE);
            });
        }

        addOptionRow(activity, container, R.drawable.ic_user_round, "Cài đặt & Hồ sơ", "Chỉnh sửa thông tin cá nhân & mật khẩu", false, () -> {
            dialog.dismiss();
            if (listener != null) listener.onOptionClick(OPTION_SETTINGS);
        });

        addOptionRow(activity, container, R.drawable.ic_log_out, "Đăng xuất", "Thoát tài khoản hiện tại", true, () -> {
            dialog.dismiss();
            if (listener != null) listener.onOptionClick(OPTION_LOGOUT);
        });

        View btnClose = view.findViewById(R.id.btn_menu_dialog_close);
        if (btnClose != null) {
            btnClose.setOnClickListener(v -> dialog.dismiss());
        }

        dialog.setContentView(view);
        dialog.show();
    }

    public static void showAdminDrinkMenu(Activity activity, String drinkName, OnOptionClickListener listener) {
        BottomSheetDialog dialog = new BottomSheetDialog(activity);
        View view = LayoutInflater.from(activity).inflate(R.layout.dialog_custom_menu, null);

        TextView tvTitle = view.findViewById(R.id.tv_menu_dialog_title);
        TextView tvSubtitle = view.findViewById(R.id.tv_menu_dialog_subtitle);
        LinearLayout container = view.findViewById(R.id.layout_menu_options);

        tvTitle.setText("Tùy chọn: " + drinkName);
        tvSubtitle.setText("Quản lý thực đơn đồ uống");

        addOptionRow(activity, container, R.drawable.ic_pencil, "Chỉnh sửa món", "Chỉnh sửa tên, giá, danh mục và hình ảnh", false, () -> {
            dialog.dismiss();
            if (listener != null) listener.onOptionClick(OPTION_EDIT_DRINK);
        });

        addOptionRow(activity, container, R.drawable.ic_trash_2, "Xóa món này", "Chuyển món sang trạng thái tạm ngưng / xóa", true, () -> {
            dialog.dismiss();
            if (listener != null) listener.onOptionClick(OPTION_DELETE_DRINK);
        });

        View btnClose = view.findViewById(R.id.btn_menu_dialog_close);
        if (btnClose != null) {
            btnClose.setOnClickListener(v -> dialog.dismiss());
        }

        dialog.setContentView(view);
        dialog.show();
    }

    private static void addOptionRow(Activity activity, LinearLayout container, int iconRes, String title, String desc, boolean isDestructive, Runnable onClick) {
        View row = LayoutInflater.from(activity).inflate(R.layout.item_menu_option, container, false);

        FrameLayout badge = row.findViewById(R.id.layout_icon_badge);
        ImageView imgIcon = row.findViewById(R.id.img_menu_icon);
        TextView tvTitle = row.findViewById(R.id.tv_menu_title);
        TextView tvDesc = row.findViewById(R.id.tv_menu_desc);

        imgIcon.setImageResource(iconRes);
        tvTitle.setText(title);
        tvDesc.setText(desc);

        if (isDestructive) {
            badge.setBackgroundResource(R.drawable.bg_rounded_card);
            badge.setBackgroundTintList(android.content.res.ColorStateList.valueOf(Color.parseColor("#FFFFF0F2")));
            imgIcon.setColorFilter(Color.parseColor("#FFB84053"));
            tvTitle.setTextColor(Color.parseColor("#FFB84053"));
        } else {
            badge.setBackgroundResource(R.drawable.bg_badge_teal);
            imgIcon.setColorFilter(Color.parseColor("#FF087F90"));
            tvTitle.setTextColor(Color.parseColor("#FF182F38"));
        }

        row.setOnClickListener(v -> onClick.run());
        container.addView(row);
    }
}
