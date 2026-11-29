package vhu.edu.vn;

import android.content.Intent;
import android.os.Bundle;
import android.view.ContextMenu;
import android.view.LayoutInflater;
import android.view.MenuItem;
import android.view.View;
import android.widget.AdapterView;
import android.widget.Button;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.ListView;
import android.widget.TextView;
import android.widget.Toast;

import java.util.ArrayList;
import java.util.List;

import vhu.edu.vn.adapters.CartAdapter;
import vhu.edu.vn.adapters.DrinkAdapter;
import vhu.edu.vn.models.CartItem;
import vhu.edu.vn.models.Drink;
import vhu.edu.vn.utils.LocaleHelper;
import vhu.edu.vn.utils.MoneyFormatter;
import vhu.edu.vn.utils.SessionManager;
import vhu.edu.vn.utils.StoreHoursManager;
import vhu.edu.vn.utils.UIUtils;

public class CartActivity extends vhu.edu.vn.ui.common.BaseActivity {

    private TextView tvSubtitle;
    private TextView btnClearCart;
    private View bottomCheckoutBar;
    private Button btnCheckout;
    private View layoutEmptyCart;
    private Button btnEmptyAction;
    private View layoutSuggestions;
    private LinearLayout containerSuggestions;
    private View btnViewAllDrinks;
    private View scrollCartContent;
    private ListView lvCartItems;
    private TextView tvSubtotal;
    private TextView tvTotal;

    private vhu.edu.vn.ui.common.BottomNavController bottomNav;

    private SessionManager sessionManager;
    private StoreHoursManager storeHoursManager;
    private View layoutCartClosedBanner;
    private TextView tvCartClosedBanner;
    private CartAdapter cartAdapter;
    private final List<CartItem> cartItemList = new ArrayList<>();

    private CartItem selectedItemForContext;
    private boolean suggestionsLoaded = false;
    private int currentCartTotal = 0;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        if (!requireLogin()) return;
        vhu.edu.vn.databinding.ActivityCartBinding binding = vhu.edu.vn.databinding.ActivityCartBinding.inflate(getLayoutInflater());
        setContentView(binding.getRoot());

        sessionManager = new SessionManager(this);
        storeHoursManager = new StoreHoursManager(this);
        sessionManager.applyTheme();

        initViews();
        setupListeners();
        registerForContextMenu(lvCartItems);
        watch("cartWrite", true, (Boolean ok) -> loadCart());
        loadCart();
    }

    private void openMenu() {
        Intent intent = new Intent(this, MainActivity.class);
        intent.setFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP | Intent.FLAG_ACTIVITY_SINGLE_TOP);
        startActivity(intent);
        overridePendingTransition(0, 0);
        finish();
    }

    private void initViews() {
        tvSubtitle = findViewById(R.id.tv_cart_subtitle);
        btnClearCart = findViewById(R.id.btn_clear_cart);
        bottomCheckoutBar = findViewById(R.id.bottom_checkout_bar);
        btnCheckout = findViewById(R.id.btn_checkout);
        layoutEmptyCart = findViewById(R.id.layout_empty_cart);
        btnEmptyAction = findViewById(R.id.btn_cart_empty_action);
        layoutSuggestions = findViewById(R.id.layout_cart_suggestions);
        containerSuggestions = findViewById(R.id.container_cart_suggestions);
        btnViewAllDrinks = findViewById(R.id.btn_cart_view_all_drinks);
        scrollCartContent = findViewById(R.id.scroll_cart_content);
        lvCartItems = findViewById(R.id.lv_cart_items);
        tvSubtotal = findViewById(R.id.tv_cart_subtotal);
        tvTotal = findViewById(R.id.tv_cart_total);
        layoutCartClosedBanner = findViewById(R.id.layout_cart_closed_banner);
        tvCartClosedBanner = findViewById(R.id.tv_cart_closed_banner);

        bottomNav = new vhu.edu.vn.ui.common.BottomNavController(this)
                .setup(false, vhu.edu.vn.ui.common.BottomNavController.Tab.CART);

        cartAdapter = new CartAdapter(this, cartItemList);
        cartAdapter.setOnCartItemListener(new CartAdapter.OnCartItemListener() {
            @Override
            public void onQuantityChanged(CartItem item, int newQuantity) {
                if (newQuantity <= 0) {
                    confirmDeleteItem(item);
                } else {
                    long userId = sessionManager.getUserId();
                    action("cartWrite", btnCheckout, repo -> repo.cart.updateQuantity(item.getId(), userId, newQuantity), ok -> loadCart());
                }
            }

            @Override
            public void onItemDeleted(CartItem item) {
                confirmDeleteItem(item);
            }

            @Override
            public void onItemClick(CartItem item) {
                Intent intent = new Intent(CartActivity.this, DrinkDetailActivity.class);
                intent.putExtra("drink_id", item.getDrinkId());
                intent.putExtra("cart_item_id", item.getId());
                startActivity(intent);
            }
        });
        lvCartItems.setAdapter(cartAdapter);
    }

    private void setupListeners() {
        btnEmptyAction.setOnClickListener(v -> openMenu());
        if (btnViewAllDrinks != null) {
            btnViewAllDrinks.setOnClickListener(v -> openMenu());
        }

        btnClearCart.setOnClickListener(v -> {
            vhu.edu.vn.utils.DialogHelper.showConfirmDialog(
                    this,
                    R.drawable.ic_trash_2,
                    getString(R.string.cart_clear_confirm_title),
                    getString(R.string.cart_clear_confirm_msg),
                    getString(R.string.cart_clear_all),
                    getString(R.string.common_cancel),
                    true,
                    () -> {
                        long userId = sessionManager.getUserId();
                        action("cartWrite", btnCheckout, repo -> { repo.cart.clearCart(userId); return true; }, ok -> loadCart());
                    }
            );
        });

        UIUtils.setSingleClickListener(btnCheckout, v -> {
            if (cartItemList.isEmpty()) {
                Toast.makeText(this, R.string.cart_empty_toast, Toast.LENGTH_SHORT).show();
                return;
            }
            if (storeHoursManager != null && !storeHoursManager.isOpenNow()) {
                updateStoreHoursUI();
                message(storeHoursManager.getClosedNotice(this));
                return;
            }
            startActivity(new Intent(CartActivity.this, CheckoutActivity.class));
        });

        bottomNav.getItemView(vhu.edu.vn.ui.common.BottomNavController.Tab.MENU).setOnClickListener(v -> {
            Intent intent = new Intent(CartActivity.this, MainActivity.class);
            intent.setFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP | Intent.FLAG_ACTIVITY_SINGLE_TOP);
            navigateWithGlowTransition(intent, bottomNav.getGlowBubble());
        });

        bottomNav.getItemView(vhu.edu.vn.ui.common.BottomNavController.Tab.VOUCHERS)
                .setOnClickListener(v -> navigateWithGlowTransition(VoucherManageActivity.class, bottomNav.getGlowBubble()));

        bottomNav.getItemView(vhu.edu.vn.ui.common.BottomNavController.Tab.ORDERS)
                .setOnClickListener(v -> navigateWithGlowTransition(OrderHistoryActivity.class, bottomNav.getGlowBubble()));

        bottomNav.getItemView(vhu.edu.vn.ui.common.BottomNavController.Tab.ACCOUNT)
                .setOnClickListener(v -> navigateWithGlowTransition(SettingsActivity.class, bottomNav.getGlowBubble()));

        lvCartItems.setOnItemLongClickListener((parent, view, position, id) -> {
            selectedItemForContext = cartItemList.get(position);
            return false;
        });
    }

    private void loadCart() {
        if (cartAdapter == null) return;
        long userId = sessionManager.getUserId();
        load("cart", repo -> repo.cart.getCartItems(userId), this::renderCart);
    }

    private void loadEmptySuggestions() {
        if (suggestionsLoaded || containerSuggestions == null) return;
        long userId = sessionManager.getUserId();
        load("cartSuggestions", repo -> repo.drinks.getBestSellingDrinks(userId, 4), this::renderSuggestions);
    }

    private void renderSuggestions(List<Drink> drinks) {
        if (layoutSuggestions == null || containerSuggestions == null) return;
        containerSuggestions.removeAllViews();
        if (drinks == null || drinks.isEmpty()) {
            layoutSuggestions.setVisibility(View.GONE);
            return;
        }
        suggestionsLoaded = true;
        LayoutInflater inflater = LayoutInflater.from(this);
        for (Drink drink : drinks) {
            if (!drink.isAvailable()) continue;
            View card = inflater.inflate(R.layout.item_cart_suggestion, containerSuggestions, false);
            ImageView img = card.findViewById(R.id.img_suggestion_drink);
            TextView tvName = card.findViewById(R.id.tv_suggestion_name);
            TextView tvPrice = card.findViewById(R.id.tv_suggestion_price);

            DrinkAdapter.bindDrinkImage(drink.getImageUri(), img);
            tvName.setText(LocaleHelper.translateDrinkName(this, drink.getName()));
            tvPrice.setText(MoneyFormatter.format(drink.getBasePrice()));

            card.setOnClickListener(v -> {
                Intent intent = new Intent(CartActivity.this, DrinkDetailActivity.class);
                intent.putExtra("drink_id", drink.getId());
                startActivity(intent);
            });
            containerSuggestions.addView(card);
        }
        layoutSuggestions.setVisibility(containerSuggestions.getChildCount() > 0 ? View.VISIBLE : View.GONE);
    }

    private void renderCart(List<CartItem> items) {
        cartItemList.clear();
        cartItemList.addAll(items);
        cartAdapter.notifyDataSetChanged();
        UIUtils.setListViewHeightBasedOnChildren(lvCartItems);

        int total = 0;
        int totalQty = 0;
        for (CartItem ci : cartItemList) {
            totalQty += ci.getQuantity();
            total += ci.getLineTotal();
        }

        if (cartItemList.isEmpty()) {
            layoutEmptyCart.setVisibility(View.VISIBLE);
            scrollCartContent.setVisibility(View.GONE);
            bottomCheckoutBar.setVisibility(View.GONE);
            btnClearCart.setVisibility(View.GONE);
            tvSubtitle.setText(R.string.cart_subtitle_empty);
            bottomNav.setCartBadgeCount(0);
            loadEmptySuggestions();
        } else {
            layoutEmptyCart.setVisibility(View.GONE);
            scrollCartContent.setVisibility(View.VISIBLE);
            bottomCheckoutBar.setVisibility(View.VISIBLE);
            btnClearCart.setVisibility(View.VISIBLE);

            bottomNav.setCartBadgeCount(totalQty);

            TextView tvPillBadge = findViewById(R.id.tv_cart_pill_badge);
            if (tvPillBadge != null) {
                tvPillBadge.setText(getString(R.string.cart_pill_selected_fmt, totalQty));
            }

            TextView tvSubtotalLabel = findViewById(R.id.tv_cart_subtotal_label);
            if (tvSubtotalLabel != null) {
                tvSubtotalLabel.setText(getString(R.string.cart_subtotal_items_fmt, totalQty));
            }

            View btnAddMore = findViewById(R.id.btn_add_more_drink);
            if (btnAddMore != null) {
                btnAddMore.setOnClickListener(v -> openMenu());
            }

            currentCartTotal = total;
            tvSubtitle.setText(getString(R.string.cart_subtitle_fmt, cartItemList.size(), totalQty));
            tvSubtotal.setText(MoneyFormatter.format(total));
            tvTotal.setText(MoneyFormatter.format(total));
            updateStoreHoursUI();
        }
    }

    private void updateStoreHoursUI() {
        if (storeHoursManager == null || btnCheckout == null) return;
        boolean open = storeHoursManager.isOpenNow();
        if (layoutCartClosedBanner != null) {
            layoutCartClosedBanner.setVisibility(open ? View.GONE : View.VISIBLE);
        }
        if (tvCartClosedBanner != null && !open) {
            tvCartClosedBanner.setText(storeHoursManager.getClosedNotice(this));
        }
        if (open) {
            btnCheckout.setEnabled(true);
            btnCheckout.setBackgroundTintList(android.content.res.ColorStateList.valueOf(android.graphics.Color.parseColor("#FF087F90")));
            btnCheckout.setText(getString(R.string.cart_checkout_btn_fmt, MoneyFormatter.format(currentCartTotal)));
        } else {
            btnCheckout.setEnabled(false);
            btnCheckout.setBackgroundTintList(android.content.res.ColorStateList.valueOf(android.graphics.Color.parseColor("#FFACC0CA")));
            btnCheckout.setText(storeHoursManager.getClosedShortLabel(this));
        }
    }

    private void confirmDeleteItem(CartItem item) {
        String drinkName = (item.getDrink() != null)
                ? LocaleHelper.translateDrinkName(this, item.getDrink().getName())
                : getString(R.string.cart_default_item_name);
        vhu.edu.vn.utils.DialogHelper.showConfirmDialog(
                this,
                R.drawable.ic_trash_2,
                getString(R.string.cart_remove_confirm_title),
                getString(R.string.cart_remove_confirm_msg_fmt, drinkName),
                getString(R.string.cart_remove_confirm_btn),
                getString(R.string.cart_keep_btn),
                true,
                () -> {
                    long userId = sessionManager.getUserId();
                    action("cartWrite", btnCheckout, repo -> repo.cart.deleteCartItem(item.getId(), userId), ok -> loadCart());
                }
        );
    }

    @Override
    public void onCreateContextMenu(ContextMenu menu, View v, ContextMenu.ContextMenuInfo menuInfo) {
        super.onCreateContextMenu(menu, v, menuInfo);
        getMenuInflater().inflate(R.menu.menu_context_item, menu);
        menu.setHeaderTitle(R.string.cart_context_menu_title);
    }

    @Override
    public boolean onContextItemSelected(MenuItem item) {
        AdapterView.AdapterContextMenuInfo info = (AdapterView.AdapterContextMenuInfo) item.getMenuInfo();
        CartItem targetItem = selectedItemForContext;
        if (targetItem == null && info != null && info.position < cartItemList.size()) {
            targetItem = cartItemList.get(info.position);
        }

        if (targetItem == null) return super.onContextItemSelected(item);

        int itemId = item.getItemId();
        if (itemId == R.id.action_edit) {
            Intent intent = new Intent(CartActivity.this, DrinkDetailActivity.class);
            intent.putExtra("drink_id", targetItem.getDrinkId());
            intent.putExtra("cart_item_id", targetItem.getId());
            startActivity(intent);
            return true;
        } else if (itemId == R.id.action_delete) {
            confirmDeleteItem(targetItem);
            return true;
        }
        return super.onContextItemSelected(item);
    }

    @Override
    protected void onResume() {
        super.onResume();
        updateStoreHoursUI();
        loadCart();
    }
}
