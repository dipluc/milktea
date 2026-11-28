package vhu.edu.vn;

import android.content.Intent;
import android.os.Bundle;
import android.view.ContextMenu;
import android.view.MenuItem;
import android.view.View;
import android.widget.AdapterView;
import android.widget.Button;
import android.widget.ImageView;
import android.widget.ListView;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.app.AppCompatActivity;

import java.util.ArrayList;
import java.util.List;

import vhu.edu.vn.adapters.CartAdapter;
import vhu.edu.vn.dao.CartDAO;
import vhu.edu.vn.models.CartItem;
import vhu.edu.vn.utils.MoneyFormatter;
import vhu.edu.vn.utils.SessionManager;
import vhu.edu.vn.utils.UIUtils;

public class CartActivity extends AppCompatActivity {

    private ImageView btnBack;
    private TextView tvSubtitle;
    private TextView btnClearCart;
    private View bottomCheckoutBar;
    private Button btnCheckout;
    private View layoutEmptyCart;
    private Button btnEmptyAction;
    private View scrollCartContent;
    private ListView lvCartItems;
    private TextView tvSubtotal;
    private TextView tvTotal;

    private View navMenu;
    private View navCart;
    private TextView tvNavCart;
    private View navOrders;
    private View navAccount;

    private CartDAO cartDAO;
    private SessionManager sessionManager;
    private CartAdapter cartAdapter;
    private final List<CartItem> cartItemList = new ArrayList<>();

    private CartItem selectedItemForContext;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_cart);

        sessionManager = new SessionManager(this);
        sessionManager.applyTheme();
        cartDAO = new CartDAO(this);

        initViews();
        setupListeners();
        registerForContextMenu(lvCartItems);
        loadCart();
    }

    private void initViews() {
        btnBack = findViewById(R.id.arrow_left);
        tvSubtitle = findViewById(R.id.tv_cart_subtitle);
        btnClearCart = findViewById(R.id.btn_clear_cart);
        bottomCheckoutBar = findViewById(R.id.bottom_checkout_bar);
        btnCheckout = findViewById(R.id.btn_checkout);
        layoutEmptyCart = findViewById(R.id.layout_empty_cart);
        btnEmptyAction = findViewById(R.id.btn_cart_empty_action);
        scrollCartContent = findViewById(R.id.scroll_cart_content);
        lvCartItems = findViewById(R.id.lv_cart_items);
        tvSubtotal = findViewById(R.id.tv_cart_subtotal);
        tvTotal = findViewById(R.id.tv_cart_total);

        navMenu = findViewById(R.id.nav_menu);
        navCart = findViewById(R.id.nav_cart);
        tvNavCart = findViewById(R.id.tv_nav_cart);
        navOrders = findViewById(R.id.nav_orders);
        navAccount = findViewById(R.id.nav_account);

        cartAdapter = new CartAdapter(this, cartItemList);
        cartAdapter.setOnCartItemListener(new CartAdapter.OnCartItemListener() {
            @Override
            public void onQuantityChanged(CartItem item, int newQuantity) {
                if (newQuantity <= 0) {
                    confirmDeleteItem(item);
                } else {
                    cartDAO.updateQuantity(item.getId(), newQuantity);
                    loadCart();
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
                startActivity(intent);
            }
        });
        lvCartItems.setAdapter(cartAdapter);
    }

    private void setupListeners() {
        btnBack.setOnClickListener(v -> finish());

        btnEmptyAction.setOnClickListener(v -> finish());

        btnClearCart.setOnClickListener(v -> {
            vhu.edu.vn.utils.DialogHelper.showConfirmDialog(
                    this,
                    R.drawable.ic_trash_2,
                    "Xác nhận xóa?",
                    "Bạn có chắc muốn xóa tất cả món trong giỏ hàng?",
                    "Xóa hết",
                    "Hủy",
                    true,
                    () -> {
                        cartDAO.clearCart(sessionManager.getUserId());
                        loadCart();
                        Toast.makeText(this, "Đã dọn sạch giỏ hàng", Toast.LENGTH_SHORT).show();
                    }
            );
        });

        UIUtils.setSingleClickListener(btnCheckout, v -> {
            if (cartItemList.isEmpty()) {
                Toast.makeText(this, "Giỏ hàng đang trống", Toast.LENGTH_SHORT).show();
                return;
            }
            startActivity(new Intent(CartActivity.this, CheckoutActivity.class));
        });

        if (navMenu != null) {
            navMenu.setOnClickListener(v -> {
                Intent intent = new Intent(CartActivity.this, MainActivity.class);
                intent.setFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP | Intent.FLAG_ACTIVITY_SINGLE_TOP);
                startActivity(intent);
                overridePendingTransition(0, 0);
                finish();
            });
        }

        if (navOrders != null) {
            navOrders.setOnClickListener(v -> {
                startActivity(new Intent(CartActivity.this, OrderHistoryActivity.class));
                overridePendingTransition(0, 0);
                finish();
            });
        }

        if (navAccount != null) {
            navAccount.setOnClickListener(v -> {
                startActivity(new Intent(CartActivity.this, SettingsActivity.class));
                overridePendingTransition(0, 0);
                finish();
            });
        }

        lvCartItems.setOnItemLongClickListener((parent, view, position, id) -> {
            selectedItemForContext = cartItemList.get(position);
            return false;
        });
    }

    private void loadCart() {
        long userId = sessionManager.getUserId();
        cartItemList.clear();
        cartItemList.addAll(cartDAO.getCartItems(userId));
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
            tvSubtitle.setText("0 món · Đã lưu tùy chỉnh");
            if (tvNavCart != null) {
                tvNavCart.setText("Giỏ hàng");
            }
        } else {
            layoutEmptyCart.setVisibility(View.GONE);
            scrollCartContent.setVisibility(View.VISIBLE);
            bottomCheckoutBar.setVisibility(View.VISIBLE);
            btnClearCart.setVisibility(View.GONE);

            if (tvNavCart != null) {
                tvNavCart.setText("Giỏ hàng · " + totalQty);
            }

            TextView tvPillBadge = findViewById(R.id.tv_cart_pill_badge);
            if (tvPillBadge != null) {
                tvPillBadge.setText("ĐÃ CHỌN · " + totalQty + " LY ÊM DỊU");
            }

            TextView tvSubtotalLabel = findViewById(R.id.tv_cart_subtotal_label);
            if (tvSubtotalLabel != null) {
                tvSubtotalLabel.setText("Tiền món · " + totalQty + " ly");
            }

            View btnAddMore = findViewById(R.id.btn_add_more_drink);
            if (btnAddMore != null) {
                btnAddMore.setOnClickListener(v -> finish());
            }

            tvSubtitle.setText(cartItemList.size() + " món · " + totalQty + " ly · Đã lưu tùy chỉnh");
            tvSubtotal.setText(MoneyFormatter.format(total));
            tvTotal.setText(MoneyFormatter.format(total));
            btnCheckout.setText("Tiếp tục đặt hàng · " + MoneyFormatter.format(total));
        }
    }

    private void confirmDeleteItem(CartItem item) {
        String drinkName = (item.getDrink() != null) ? item.getDrink().getName() : "món này";
        vhu.edu.vn.utils.DialogHelper.showConfirmDialog(
                this,
                R.drawable.ic_trash_2,
                "Xóa khỏi giỏ?",
                "Bạn muốn bỏ " + drinkName + " ra khỏi giỏ hàng?",
                "Xóa món",
                "Giữ lại",
                true,
                () -> {
                    cartDAO.deleteCartItem(item.getId());
                    loadCart();
                    Toast.makeText(this, "Đã xóa " + drinkName, Toast.LENGTH_SHORT).show();
                }
        );
    }

    @Override
    public void onCreateContextMenu(ContextMenu menu, View v, ContextMenu.ContextMenuInfo menuInfo) {
        super.onCreateContextMenu(menu, v, menuInfo);
        getMenuInflater().inflate(R.menu.menu_context_item, menu);
        menu.setHeaderTitle("Tùy chọn món");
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
        loadCart();
    }
}
