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

public class OrderHistoryActivity extends AppCompatActivity {

    private ImageView btnBack;
    private TextView tvOrderCountSubtitle;
    private TextView tvTotalSpent;
    private Spinner spinnerFilter;
    private View layoutEmptyOrders;
    private ListView lvOrders;

    private View navMenu;
    private View navCart;
    private TextView tvNavCart;
    private View navOrders;
    private View navAccount;

    private SessionManager sessionManager;
    private OrderDAO orderDAO;
    private CartDAO cartDAO;

    private OrderAdapter orderAdapter;
    private final List<Order> orderList = new ArrayList<>();

    private int selectedStatusFilter = -1; // -1: All

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_order_history);

        sessionManager = new SessionManager(this);
        sessionManager.applyTheme();
        orderDAO = new OrderDAO(this);
        cartDAO = new CartDAO(this);

        initViews();
        setupSpinner();
        setupBottomNav();
        setupListView();
        loadOrders();
    }

    private void initViews() {
        btnBack = findViewById(R.id.arrow_left);
        tvOrderCountSubtitle = findViewById(R.id.tv_order_count_subtitle);
        tvTotalSpent = findViewById(R.id.tv_total_spent);
        spinnerFilter = findViewById(R.id.spinner_status_filter);
        layoutEmptyOrders = findViewById(R.id.layout_empty_orders);
        lvOrders = findViewById(R.id.lv_orders);

        navMenu = findViewById(R.id.nav_menu);
        navCart = findViewById(R.id.nav_cart);
        tvNavCart = findViewById(R.id.tv_nav_cart);
        navOrders = findViewById(R.id.nav_orders);
        navAccount = findViewById(R.id.nav_account);

        btnBack.setOnClickListener(v -> finish());
    }

    private void setupSpinner() {
        String[] filters = {
                "Tất cả đơn hàng",
                "Chờ xác nhận",
                "Đang pha chế",
                "Đang giao hàng",
                "Hoàn thành",
                "Đã hủy"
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

    private void loadOrders() {
        long userId = sessionManager.getUserId();
        orderList.clear();

        if (sessionManager.isAdmin()) {
            orderList.addAll(orderDAO.getAllOrders(selectedStatusFilter));
        } else {
            orderList.addAll(orderDAO.getOrdersByUser(userId, selectedStatusFilter));
        }

        orderAdapter.notifyDataSetChanged();
        UIUtils.setListViewHeightBasedOnChildren(lvOrders);

        // Update Total Amount (For customer: Total spent; For admin: Total revenue)
        int totalAmount = sessionManager.isAdmin() ? orderDAO.getTotalRevenue() : orderDAO.getTotalSpent(userId);
        tvTotalSpent.setText(MoneyFormatter.format(totalAmount));

        if (sessionManager.isAdmin()) {
            tvOrderCountSubtitle.setText(orderList.size() + " đơn toàn hệ thống • Chế độ Quản trị");
        } else {
            tvOrderCountSubtitle.setText(orderList.size() + " đơn hàng • Đã lưu trong hệ thống");
        }

        if (orderList.isEmpty()) {
            layoutEmptyOrders.setVisibility(View.VISIBLE);
            lvOrders.setVisibility(View.GONE);
        } else {
            layoutEmptyOrders.setVisibility(View.GONE);
            lvOrders.setVisibility(View.VISIBLE);
        }
    }

    private void setupBottomNav() {
        navMenu.setOnClickListener(v -> {
            Intent intent = new Intent(OrderHistoryActivity.this, MainActivity.class);
            intent.setFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP | Intent.FLAG_ACTIVITY_SINGLE_TOP);
            startActivity(intent);
            overridePendingTransition(0, 0);
            finish();
        });
        navCart.setOnClickListener(v -> {
            startActivity(new Intent(OrderHistoryActivity.this, CartActivity.class));
            overridePendingTransition(0, 0);
            finish();
        });
        navOrders.setOnClickListener(v -> loadOrders());
        navAccount.setOnClickListener(v -> {
            startActivity(new Intent(OrderHistoryActivity.this, SettingsActivity.class));
            overridePendingTransition(0, 0);
            finish();
        });

        int count = cartDAO.getCartItemCount(sessionManager.getUserId());
        tvNavCart.setText(count > 0 ? "Giỏ hàng · " + count : "Giỏ hàng");
    }

    @Override
    protected void onResume() {
        super.onResume();
        loadOrders();
    }
}
