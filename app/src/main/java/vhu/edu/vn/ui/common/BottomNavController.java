package vhu.edu.vn.ui.common;

import android.annotation.SuppressLint;
import android.app.Activity;
import android.view.MotionEvent;
import android.view.View;
import android.widget.ImageView;
import android.widget.TextView;

import androidx.core.view.ViewCompat;

import vhu.edu.vn.R;

/**
 * Gắn & cấu hình thanh điều hướng dưới (layout_bottom_nav) dùng chung cho mọi màn hình,
 * tránh phải chép lại XML + code Java riêng ở từng Activity.
 */
public class BottomNavController {

    public enum Tab { MENU, CART, VOUCHERS, ORDERS, ACCOUNT }

    private static final String GLOW_TRANSITION_NAME = "navGlowBubble";

    private final View navMenu, navCart, navVouchers, navOrders, navAccount;
    private final View glowMenu, glowCart, glowVouchers, glowOrders, glowAccount;
    private final ImageView imgMenu, imgCart, imgVouchers, imgOrders, imgAccount;
    private final TextView tvCartBadge;

    private View activeGlowView;

    public BottomNavController(Activity activity) {
        navMenu = activity.findViewById(R.id.nav_menu);
        navCart = activity.findViewById(R.id.nav_cart);
        navVouchers = activity.findViewById(R.id.nav_vouchers);
        navOrders = activity.findViewById(R.id.nav_orders);
        navAccount = activity.findViewById(R.id.nav_account);

        glowMenu = activity.findViewById(R.id.nav_glow_menu);
        glowCart = activity.findViewById(R.id.nav_glow_cart);
        glowVouchers = activity.findViewById(R.id.nav_glow_vouchers);
        glowOrders = activity.findViewById(R.id.nav_glow_orders);
        glowAccount = activity.findViewById(R.id.nav_glow_account);

        imgMenu = activity.findViewById(R.id.img_nav_menu);
        imgCart = activity.findViewById(R.id.img_nav_cart);
        imgVouchers = activity.findViewById(R.id.img_nav_vouchers);
        imgOrders = activity.findViewById(R.id.img_nav_orders);
        imgAccount = activity.findViewById(R.id.img_nav_account);

        tvCartBadge = activity.findViewById(R.id.tv_nav_cart_badge);
    }

    /** Cấu hình icon theo vai trò (khách hàng hoặc admin) và đánh dấu tab đang chọn. */
    public BottomNavController setup(boolean isAdmin, Tab active) {
        if (isAdmin) {
            imgMenu.setImageResource(R.drawable.ic_nav_menu);
            imgCart.setImageResource(R.drawable.ic_nav_account);
            if (imgVouchers != null) imgVouchers.setImageResource(R.drawable.ic_nav_voucher);
            if (imgOrders != null) imgOrders.setImageResource(R.drawable.ic_nav_orders);
            imgAccount.setImageResource(R.drawable.ic_nav_admin_settings);
            if (imgMenu != null) imgMenu.setContentDescription(imgMenu.getContext().getString(R.string.nav_menu));
            if (imgCart != null) imgCart.setContentDescription(imgCart.getContext().getString(R.string.nav_customers));
            if (imgVouchers != null) imgVouchers.setContentDescription(imgVouchers.getContext().getString(R.string.nav_vouchers));
            if (imgOrders != null) imgOrders.setContentDescription(imgOrders.getContext().getString(R.string.nav_orders));
            if (imgAccount != null) imgAccount.setContentDescription(imgAccount.getContext().getString(R.string.nav_admin_settings));
        } else {
            imgMenu.setImageResource(R.drawable.ic_nav_menu);
            imgCart.setImageResource(R.drawable.ic_nav_cart);
            if (imgVouchers != null) imgVouchers.setImageResource(R.drawable.ic_nav_voucher);
            if (imgOrders != null) imgOrders.setImageResource(R.drawable.ic_nav_orders);
            imgAccount.setImageResource(R.drawable.ic_nav_account);
            if (imgMenu != null) imgMenu.setContentDescription(imgMenu.getContext().getString(R.string.nav_menu));
            if (imgCart != null) imgCart.setContentDescription(imgCart.getContext().getString(R.string.nav_cart));
            if (imgVouchers != null) imgVouchers.setContentDescription(imgVouchers.getContext().getString(R.string.nav_vouchers));
            if (imgOrders != null) imgOrders.setContentDescription(imgOrders.getContext().getString(R.string.nav_orders));
            if (imgAccount != null) imgAccount.setContentDescription(imgAccount.getContext().getString(R.string.nav_account));
        }

        setActive(navMenu, glowMenu, imgMenu, active == Tab.MENU);
        setActive(navCart, glowCart, imgCart, active == Tab.CART);
        setActive(navVouchers, glowVouchers, imgVouchers, active == Tab.VOUCHERS);
        setActive(navOrders, glowOrders, imgOrders, active == Tab.ORDERS);
        setActive(navAccount, glowAccount, imgAccount, active == Tab.ACCOUNT);

        attachPressFeedback(navMenu);
        attachPressFeedback(navCart);
        attachPressFeedback(navVouchers);
        attachPressFeedback(navOrders);
        attachPressFeedback(navAccount);
        return this;
    }

    private void setActive(View item, View glow, ImageView icon, boolean active) {
        if (item != null) {
            item.setSelected(active);
        }
        if (glow != null) {
            glow.setBackgroundResource(active ? R.drawable.bg_nav_icon_glow : 0);
            if (active) {
                activeGlowView = glow;
                ViewCompat.setTransitionName(glow, GLOW_TRANSITION_NAME);
            } else {
                ViewCompat.setTransitionName(glow, null);
            }
        }
        if (icon != null) {
            icon.setSelected(active);
            float targetScale = active ? 1.06f : 1.0f;
            icon.setScaleX(targetScale);
            icon.setScaleY(targetScale);
        }
    }

    @SuppressLint("ClickableViewAccessibility")
    private void attachPressFeedback(View item) {
        if (item == null) return;
        item.setOnTouchListener((v, event) -> {
            switch (event.getActionMasked()) {
                case MotionEvent.ACTION_DOWN:
                    v.animate().scaleX(0.92f).scaleY(0.92f).setDuration(90).start();
                    break;
                case MotionEvent.ACTION_UP:
                case MotionEvent.ACTION_CANCEL:
                    v.animate().scaleX(1.0f).scaleY(1.0f).setDuration(140).start();
                    break;
            }
            return false;
        });
    }

    public View getGlowBubble() { return activeGlowView; }

    public View getItemView(Tab tab) {
        switch (tab) {
            case MENU: return navMenu;
            case CART: return navCart;
            case VOUCHERS: return navVouchers;
            case ORDERS: return navOrders;
            default: return navAccount;
        }
    }

    /** Hiện số lượng món trong giỏ hàng dạng chấm đỏ nhỏ trên icon Giỏ hàng; count<=0 sẽ ẩn đi. */
    public void setCartBadgeCount(int count) {
        if (tvCartBadge == null) return;
        if (count > 0) {
            tvCartBadge.setText(count > 99 ? "99+" : String.valueOf(count));
            tvCartBadge.setVisibility(View.VISIBLE);
        } else {
            tvCartBadge.setVisibility(View.GONE);
        }
    }
}
