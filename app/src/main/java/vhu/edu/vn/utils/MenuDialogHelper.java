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
    public static final int OPTION_ADMIN_CUSTOMERS = 7;
    public static final int OPTION_LANGUAGE = 8;

    public static final int OPTION_EDIT_DRINK = 10;
    public static final int OPTION_DELETE_DRINK = 11;

    public static final int OPTION_EDIT_VOUCHER = 20;
    public static final int OPTION_DELETE_VOUCHER = 21;

    public static void showTopMainMenu(Activity activity, boolean isAdmin, OnOptionClickListener listener) {
        BottomSheetDialog dialog = new BottomSheetDialog(activity);
        View view = LayoutInflater.from(activity).inflate(R.layout.dialog_custom_menu, null);

        TextView tvTitle = view.findViewById(R.id.tv_menu_dialog_title);
        TextView tvSubtitle = view.findViewById(R.id.tv_menu_dialog_subtitle);
        LinearLayout container = view.findViewById(R.id.layout_menu_options);

        tvTitle.setText(activity.getString(R.string.menu_title));
        tvSubtitle.setText(activity.getString(R.string.menu_subtitle));

        if (!isAdmin) {
            addOptionRow(activity, container, R.drawable.ic_heart,
                    activity.getString(R.string.menu_fav_title),
                    activity.getString(R.string.menu_fav_desc), false, () -> {
                dialog.dismiss();
                if (listener != null) listener.onOptionClick(OPTION_FAVORITES);
            });

            addOptionRow(activity, container, R.drawable.ic_shopping_bag,
                    activity.getString(R.string.menu_cart_title),
                    activity.getString(R.string.menu_cart_desc), false, () -> {
                dialog.dismiss();
                if (listener != null) listener.onOptionClick(OPTION_CART);
            });
        }

        addOptionRow(activity, container, R.drawable.ic_receipt_text,
                activity.getString(R.string.menu_orders_title),
                activity.getString(R.string.menu_orders_desc), false, () -> {
            dialog.dismiss();
            if (listener != null) listener.onOptionClick(OPTION_ORDERS);
        });

        if (isAdmin) {
            addOptionRow(activity, container, R.drawable.ic_settings_2,
                    activity.getString(R.string.menu_admin_drinks_title),
                    activity.getString(R.string.menu_admin_drinks_desc), false, () -> {
                dialog.dismiss();
                if (listener != null) listener.onOptionClick(OPTION_ADMIN_MANAGE);
            });

            addOptionRow(activity, container, R.drawable.ic_user_round,
                    activity.getString(R.string.menu_admin_customers_title),
                    activity.getString(R.string.menu_admin_customers_desc), false, () -> {
                dialog.dismiss();
                if (listener != null) listener.onOptionClick(OPTION_ADMIN_CUSTOMERS);
            });
        }

        addOptionRow(activity, container, R.drawable.ic_user_round,
                activity.getString(R.string.menu_settings_title),
                activity.getString(R.string.menu_settings_desc), false, () -> {
            dialog.dismiss();
            if (listener != null) listener.onOptionClick(OPTION_SETTINGS);
        });

        String currentLang = LocaleHelper.getLanguageDisplayName(activity, LocaleHelper.getLanguage(activity));
        addOptionRow(activity, container, R.drawable.ic_language,
                activity.getString(R.string.menu_language_title),
                activity.getString(R.string.menu_language_desc_fmt, currentLang), false, () -> {
            dialog.dismiss();
            if (listener != null) listener.onOptionClick(OPTION_LANGUAGE);
        });

        addOptionRow(activity, container, R.drawable.ic_log_out,
                activity.getString(R.string.menu_logout_title),
                activity.getString(R.string.menu_logout_desc), true, () -> {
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

        tvTitle.setText(activity.getString(R.string.menu_admin_drink_title_fmt, drinkName));
        tvSubtitle.setText(activity.getString(R.string.menu_admin_drink_sub));

        addOptionRow(activity, container, R.drawable.ic_pencil,
                activity.getString(R.string.menu_edit_drink_title),
                activity.getString(R.string.menu_edit_drink_desc), false, () -> {
            dialog.dismiss();
            if (listener != null) listener.onOptionClick(OPTION_EDIT_DRINK);
        });

        addOptionRow(activity, container, R.drawable.ic_trash_2,
                activity.getString(R.string.menu_delete_drink_title),
                activity.getString(R.string.menu_delete_drink_desc), true, () -> {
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

    public static void showAdminVoucherMenu(Activity activity, String voucherCode, OnOptionClickListener listener) {
        BottomSheetDialog dialog = new BottomSheetDialog(activity);
        View view = LayoutInflater.from(activity).inflate(R.layout.dialog_custom_menu, null);

        TextView tvTitle = view.findViewById(R.id.tv_menu_dialog_title);
        TextView tvSubtitle = view.findViewById(R.id.tv_menu_dialog_subtitle);
        LinearLayout container = view.findViewById(R.id.layout_menu_options);

        tvTitle.setText(activity.getString(R.string.menu_admin_voucher_title_fmt, voucherCode));
        tvSubtitle.setText(activity.getString(R.string.menu_admin_voucher_sub));

        addOptionRow(activity, container, R.drawable.ic_pencil,
                activity.getString(R.string.menu_edit_voucher_title),
                activity.getString(R.string.menu_edit_voucher_desc), false, () -> {
            dialog.dismiss();
            if (listener != null) listener.onOptionClick(OPTION_EDIT_VOUCHER);
        });

        addOptionRow(activity, container, R.drawable.ic_trash_2,
                activity.getString(R.string.menu_delete_voucher_title),
                activity.getString(R.string.menu_delete_voucher_desc), true, () -> {
            dialog.dismiss();
            if (listener != null) listener.onOptionClick(OPTION_DELETE_VOUCHER);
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
