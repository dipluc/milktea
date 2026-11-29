package vhu.edu.vn;

import android.content.Intent;
import android.os.Bundle;
import android.view.View;
import android.widget.AdapterView;
import android.widget.ArrayAdapter;
import android.widget.ImageView;
import android.widget.ListView;
import android.widget.Spinner;
import android.widget.TextView;

import androidx.appcompat.app.AppCompatActivity;

import java.util.ArrayList;
import java.util.List;

import vhu.edu.vn.adapters.OrderAdapter;
import vhu.edu.vn.dao.CartDAO;
import vhu.edu.vn.dao.OrderDAO;
import vhu.edu.vn.models.Order;
import vhu.edu.vn.utils.MoneyFormatter;
import vhu.edu.vn.utils.SessionManager;
import vhu.edu.vn.utils.UIUtils;

public class OrderHistoryActivity extends vhu.edu.vn.ui.common.BaseActivity {

    private TextView tvOrderCountSubtitle;
    private TextView tvSummaryLabel;
    private TextView tvTotalSpent;
    private TextView tvSpentSubtext;
    private TextView tvEmptyOrdersDesc;
    private Spinner spinnerFilter;
    private View layoutEmptyOrders;
    private ListView lvOrders;

    private vhu.edu.vn.ui.common.BottomNavController bottomNav;

    private SessionManager sessionManager;

    private OrderAdapter orderAdapter;
    private final List<Order> orderList = new ArrayList<>();

    private int selectedStatusFilter = -1; // -1: All

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        if(!requireLogin()) return;
        vhu.edu.vn.databinding.ActivityOrderHistoryBinding binding = vhu.edu.vn.databinding.ActivityOrderHistoryBinding.inflate(getLayoutInflater());
        setContentView(binding.getRoot());

        sessionManager = new SessionManager(this);
        sessionManager.applyTheme();

        initViews();
        setupSpinner();
        setupBottomNav();
        setupListView();
        loadOrders();
    }

    private void initViews() {
        TextView tvOrdersHeader = findViewById(R.id.tv_orders_header);
        tvOrderCountSubtitle = findViewById(R.id.tv_order_count_subtitle);
        tvSummaryLabel = findViewById(R.id.tv_summary_label);
        tvTotalSpent = findViewById(R.id.tv_total_spent);
        tvSpentSubtext = findViewById(R.id.tv_spent_subtext);
        tvEmptyOrdersDesc = findViewById(R.id.tv_empty_orders_desc);
        spinnerFilter = findViewById(R.id.spinner_status_filter);
        layoutEmptyOrders = findViewById(R.id.layout_empty_orders);
        lvOrders = findViewById(R.id.lv_orders);

        boolean admin = sessionManager.isAdmin();
        if (admin) {
            if (tvOrdersHeader != null) tvOrdersHeader.setText(R.string.orders_title_admin);
            if (tvSummaryLabel != null) tvSummaryLabel.setText(R.string.orders_summary_admin);
            if (tvEmptyOrdersDesc != null) tvEmptyOrdersDesc.setText(R.string.orders_empty_desc_admin);
        } else {
            if (tvOrdersHeader != null) tvOrdersHeader.setText(R.string.orders_title_customer);
            if (tvSummaryLabel != null) tvSummaryLabel.setText(R.string.orders_summary_customer);
            if (tvEmptyOrdersDesc != null) tvEmptyOrdersDesc.setText(R.string.orders_empty_desc_customer);
        }
    }

    private void setupSpinner() {
        String[] filters = {
                getString(R.string.orders_filter_all),
                getString(R.string.order_status_pending),
                getString(R.string.order_status_preparing),
                getString(R.string.orders_filter_delivering),
                getString(R.string.order_status_completed),
                getString(R.string.order_status_cancelled)
        };

        ArrayAdapter<String> adapter = new ArrayAdapter<>(this, android.R.layout.simple_spinner_item, filters);
        adapter.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item);
        spinnerFilter.setAdapter(adapter);

        spinnerFilter.setOnItemSelectedListener(new AdapterView.OnItemSelectedListener() {
            @Override
            public void onItemSelected(AdapterView<?> parent, View view, int position, long id) {
                // position 0 -> -1 (Tất cả), 1 -> 0, 2 -> 1, 3 -> 2, 4 -> 3, 5 -> 4
                selectedStatusFilter = position == 0 ? -1 : (position - 1);
                loadOrders();
            }

            @Override
            public void onNothingSelected(AdapterView<?> parent) {}
        });
    }

    private void setupListView() {
        orderAdapter = new OrderAdapter(this, orderList);
        lvOrders.setAdapter(orderAdapter);

        lvOrders.setOnItemClickListener((parent, view, position, id) -> {
            Order order = orderList.get(position);
            Intent intent = new Intent(OrderHistoryActivity.this, OrderDetailActivity.class);
            intent.putExtra("order_id", order.getId());
            startActivity(intent);
        });
    }

    private static final class OrdersData {
        List<Order> orders;
        int total;
        int paidCount;
        int pendingValue;
        int cartCount;
    }

    private void loadOrders() {
        if (orderAdapter == null) return;
        long userId = sessionManager.getUserId();
        int filter = selectedStatusFilter;
        boolean admin = sessionManager.isAdmin();
        load("orders", repo -> {
            OrdersData data = new OrdersData();
            data.orders = admin ? repo.orders.getAllOrders(filter) : repo.orders.getOrdersByUser(userId, filter);
            data.total = admin ? repo.orders.getTotalRevenue() : repo.orders.getTotalSpent(userId);
            if (admin) {
                List<Order> allOrders = (filter == -1) ? data.orders : repo.orders.getAllOrders(-1);
                int paidOrders = 0;
                int pendingAmount = 0;
                for (Order o : allOrders) {
                    if (o.getStatus() == Order.STATUS_COMPLETED && Order.PAID.equals(o.getPaymentStatus())) {
                        paidOrders++;
                    } else if (o.getStatus() != Order.STATUS_CANCELLED) {
                        pendingAmount += o.getTotalAmount();
                    }
                }
                data.paidCount = paidOrders;
                data.pendingValue = pendingAmount;
            }
            data.cartCount = repo.cart.getCartItemCount(userId);
            return data;
        }, data -> {
            orderList.clear();
            orderList.addAll(data.orders);
            orderAdapter.notifyDataSetChanged();
            UIUtils.setListViewHeightBasedOnChildren(lvOrders);
            tvTotalSpent.setText(MoneyFormatter.format(data.total));
            if (tvSpentSubtext != null) {
                if (admin) {
                    tvSpentSubtext.setText(getString(R.string.orders_summary_sub_admin_fmt,
                            data.paidCount, MoneyFormatter.format(data.pendingValue)));
                } else {
                    tvSpentSubtext.setText(R.string.orders_summary_sub_customer);
                }
            }
            tvOrderCountSubtitle.setText(getString(R.string.orders_count_sub_fmt,
                    orderList.size(),
                    getString(admin ? R.string.orders_role_admin : R.string.orders_role_customer)));
            layoutEmptyOrders.setVisibility(orderList.isEmpty() ? View.VISIBLE : View.GONE);
            lvOrders.setVisibility(orderList.isEmpty() ? View.GONE : View.VISIBLE);
            bottomNav.setCartBadgeCount(admin ? 0 : data.cartCount);
        });
    }

    private void setupBottomNav() {
        boolean isAdmin = sessionManager.isAdmin();
        bottomNav = new vhu.edu.vn.ui.common.BottomNavController(this)
                .setup(isAdmin, vhu.edu.vn.ui.common.BottomNavController.Tab.ORDERS);

        if (isAdmin) {
            bottomNav.getItemView(vhu.edu.vn.ui.common.BottomNavController.Tab.MENU)
                    .setOnClickListener(v -> navigateWithGlowTransition(ManageDrinkActivity.class, bottomNav.getGlowBubble()));
            bottomNav.getItemView(vhu.edu.vn.ui.common.BottomNavController.Tab.CART)
                    .setOnClickListener(v -> navigateWithGlowTransition(CustomerManageActivity.class, bottomNav.getGlowBubble()));
        } else {
            bottomNav.getItemView(vhu.edu.vn.ui.common.BottomNavController.Tab.MENU).setOnClickListener(v -> {
                Intent intent = new Intent(OrderHistoryActivity.this, MainActivity.class);
                intent.setFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP | Intent.FLAG_ACTIVITY_SINGLE_TOP);
                navigateWithGlowTransition(intent, bottomNav.getGlowBubble());
            });
            bottomNav.getItemView(vhu.edu.vn.ui.common.BottomNavController.Tab.CART)
                    .setOnClickListener(v -> navigateWithGlowTransition(CartActivity.class, bottomNav.getGlowBubble()));
        }
        bottomNav.getItemView(vhu.edu.vn.ui.common.BottomNavController.Tab.VOUCHERS)
                .setOnClickListener(v -> navigateWithGlowTransition(VoucherManageActivity.class, bottomNav.getGlowBubble()));
        bottomNav.getItemView(vhu.edu.vn.ui.common.BottomNavController.Tab.ORDERS).setOnClickListener(v -> loadOrders());
        bottomNav.getItemView(vhu.edu.vn.ui.common.BottomNavController.Tab.ACCOUNT)
                .setOnClickListener(v -> navigateWithGlowTransition(SettingsActivity.class, bottomNav.getGlowBubble()));
    }

    @Override
    protected void onResume() {
        super.onResume();
        loadOrders();
    }
}
