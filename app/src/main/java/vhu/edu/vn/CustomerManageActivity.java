package vhu.edu.vn;

import android.content.Intent;
import android.content.res.ColorStateList;
import android.graphics.Color;
import android.net.Uri;
import android.os.Bundle;
import android.text.Editable;
import android.text.TextWatcher;
import android.view.View;
import android.widget.EditText;
import android.widget.ImageView;
import android.widget.ListView;
import android.widget.TextView;
import android.widget.Toast;

import androidx.core.content.ContextCompat;

import com.google.android.material.bottomsheet.BottomSheetDialog;
import com.google.android.material.button.MaterialButton;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

import vhu.edu.vn.adapters.CustomerAdapter;
import vhu.edu.vn.models.Customer;
import vhu.edu.vn.utils.MoneyFormatter;
import vhu.edu.vn.utils.SessionManager;

public class CustomerManageActivity extends vhu.edu.vn.ui.common.BaseActivity {

    private enum FilterStatus { ALL, ACTIVE, LOCKED }

    private TextView tvCountSubtitle;
    private EditText etSearch;
    private ImageView btnClearSearch;
    private TextView chipAll, chipActive, chipLocked;
    private View layoutEmpty;
    private ListView lvCustomers;

    private SessionManager sessionManager;
    private CustomerAdapter adapter;
    private final List<Customer> allCustomers = new ArrayList<>();
    private final List<Customer> filteredCustomers = new ArrayList<>();
    private String currentQuery = "";
    private FilterStatus currentFilter = FilterStatus.ALL;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);

        sessionManager = new SessionManager(this);
        sessionManager.applyTheme();

        if (!sessionManager.isAdmin()) {
            Toast.makeText(this, R.string.error_admin_only, Toast.LENGTH_SHORT).show();
            finish();
            return;
        }

        setContentView(getLayoutInflater().inflate(R.layout.activity_customer_manage, null));

        initViews();
        setupBottomNav();
        loadCustomers();
    }

    private void initViews() {
        tvCountSubtitle = findViewById(R.id.tv_customer_count_subtitle);
        etSearch = findViewById(R.id.et_customer_search);
        btnClearSearch = findViewById(R.id.btn_clear_customer_search);
        chipAll = findViewById(R.id.chip_filter_all);
        chipActive = findViewById(R.id.chip_filter_active);
        chipLocked = findViewById(R.id.chip_filter_locked);
        layoutEmpty = findViewById(R.id.layout_empty_customers);
        lvCustomers = findViewById(R.id.lv_customers);

        adapter = new CustomerAdapter(this, filteredCustomers);
        adapter.setOnCustomerActionListener(new CustomerAdapter.OnCustomerActionListener() {
            @Override
            public void onToggleLock(Customer customer, int position) {
                confirmToggleLock(customer);
            }

            @Override
            public void onCustomerClick(Customer customer, int position) {
                showCustomerDetailSheet(customer);
            }
        });
        lvCustomers.setAdapter(adapter);

        etSearch.addTextChangedListener(new TextWatcher() {
            @Override public void beforeTextChanged(CharSequence s, int start, int count, int after) {}
            @Override public void onTextChanged(CharSequence s, int start, int before, int count) {
                currentQuery = s.toString().trim().toLowerCase(Locale.getDefault());
                btnClearSearch.setVisibility(currentQuery.isEmpty() ? View.GONE : View.VISIBLE);
                applyFilter();
            }
            @Override public void afterTextChanged(Editable s) {}
        });

        btnClearSearch.setOnClickListener(v -> etSearch.setText(""));

        chipAll.setOnClickListener(v -> selectFilter(FilterStatus.ALL));
        chipActive.setOnClickListener(v -> selectFilter(FilterStatus.ACTIVE));
        chipLocked.setOnClickListener(v -> selectFilter(FilterStatus.LOCKED));
        updateChipStyles();
    }

    private void selectFilter(FilterStatus filter) {
        if (currentFilter == filter) return;
        currentFilter = filter;
        updateChipStyles();
        applyFilter();
    }

    private void updateChipStyles() {
        styleChip(chipAll, currentFilter == FilterStatus.ALL);
        styleChip(chipActive, currentFilter == FilterStatus.ACTIVE);
        styleChip(chipLocked, currentFilter == FilterStatus.LOCKED);
    }

    private void styleChip(TextView chip, boolean selected) {
        if (selected) {
            chip.setBackgroundResource(R.drawable.bg_customer_filter_chip_selected);
            chip.setTextColor(Color.WHITE);
        } else {
            chip.setBackgroundResource(R.drawable.bg_customer_filter_chip_unselected);
            chip.setTextColor(ContextCompat.getColor(this, R.color.color_102_123_132));
        }
    }

    private void setupBottomNav() {
        vhu.edu.vn.ui.common.BottomNavController bottomNav = new vhu.edu.vn.ui.common.BottomNavController(this)
                .setup(true, vhu.edu.vn.ui.common.BottomNavController.Tab.CART);

        bottomNav.getItemView(vhu.edu.vn.ui.common.BottomNavController.Tab.MENU)
                .setOnClickListener(v -> navigateWithGlowTransition(ManageDrinkActivity.class, bottomNav.getGlowBubble()));
        bottomNav.getItemView(vhu.edu.vn.ui.common.BottomNavController.Tab.CART)
                .setOnClickListener(v -> { /* Đang ở Khách hàng rồi */ });
        bottomNav.getItemView(vhu.edu.vn.ui.common.BottomNavController.Tab.VOUCHERS)
                .setOnClickListener(v -> navigateWithGlowTransition(VoucherManageActivity.class, bottomNav.getGlowBubble()));
        bottomNav.getItemView(vhu.edu.vn.ui.common.BottomNavController.Tab.ORDERS)
                .setOnClickListener(v -> navigateWithGlowTransition(OrderHistoryActivity.class, bottomNav.getGlowBubble()));
        bottomNav.getItemView(vhu.edu.vn.ui.common.BottomNavController.Tab.ACCOUNT)
                .setOnClickListener(v -> navigateWithGlowTransition(SettingsActivity.class, bottomNav.getGlowBubble()));
    }

    private void loadCustomers() {
        load("customers", repo -> repo.users.getAllCustomers(), customers -> {
            allCustomers.clear();
            allCustomers.addAll(customers);
            applyFilter();
        });
    }

    private void applyFilter() {
        int activeCount = 0;
        int lockedCount = 0;
        filteredCustomers.clear();

        for (Customer c : allCustomers) {
            if (c.isActive()) activeCount++;
            else lockedCount++;

            boolean matchesStatus = currentFilter == FilterStatus.ALL
                    || (currentFilter == FilterStatus.ACTIVE && c.isActive())
                    || (currentFilter == FilterStatus.LOCKED && !c.isActive());
            if (matchesStatus && (currentQuery.isEmpty() || matches(c))) {
                filteredCustomers.add(c);
            }
        }

        chipAll.setText(getString(R.string.customer_filter_all_fmt, allCustomers.size()));
        chipActive.setText(getString(R.string.customer_filter_active_fmt, activeCount));
        chipLocked.setText(getString(R.string.customer_filter_locked_fmt, lockedCount));

        adapter.notifyDataSetChanged();
        String baseSubtitle = (!currentQuery.isEmpty() || currentFilter != FilterStatus.ALL)
                ? getString(R.string.customer_subtitle_filtered_fmt, allCustomers.size(), activeCount, filteredCustomers.size())
                : getString(R.string.customer_subtitle_fmt, allCustomers.size(), activeCount);
        tvCountSubtitle.setText(baseSubtitle);
        layoutEmpty.setVisibility(filteredCustomers.isEmpty() ? View.VISIBLE : View.GONE);
        lvCustomers.setVisibility(filteredCustomers.isEmpty() ? View.GONE : View.VISIBLE);
    }

    private boolean matches(Customer c) {
        String q = currentQuery;
        return safe(c.getFullName()).contains(q) || safe(c.getUsername()).contains(q)
                || safe(c.getPhone()).contains(q) || safe(c.getEmail()).contains(q);
    }

    private String safe(String s) { return s == null ? "" : s.toLowerCase(Locale.getDefault()); }

    private void showCustomerDetailSheet(Customer customer) {
        BottomSheetDialog dialog = new BottomSheetDialog(this);
        View sheet = getLayoutInflater().inflate(R.layout.dialog_customer_detail, null);
        dialog.setContentView(sheet);

        TextView tvAvatar = sheet.findViewById(R.id.tv_detail_avatar);
        TextView tvName = sheet.findViewById(R.id.tv_detail_name);
        TextView tvUsername = sheet.findViewById(R.id.tv_detail_username);
        TextView tvStatus = sheet.findViewById(R.id.tv_detail_status);
        TextView tvOrderCount = sheet.findViewById(R.id.tv_detail_order_count);
        TextView tvTotalSpent = sheet.findViewById(R.id.tv_detail_total_spent);
        TextView tvPhone = sheet.findViewById(R.id.tv_detail_phone);
        TextView tvEmail = sheet.findViewById(R.id.tv_detail_email);
        TextView tvAddress = sheet.findViewById(R.id.tv_detail_address);
        MaterialButton btnCall = sheet.findViewById(R.id.btn_detail_call);
        MaterialButton btnToggleLock = sheet.findViewById(R.id.btn_detail_toggle_lock);

        tvAvatar.setText(CustomerAdapter.getInitials(customer.getFullName()));
        tvName.setText(customer.getFullName());
        tvUsername.setText("@" + customer.getUsername());
        tvOrderCount.setText(getString(R.string.customer_orders_short_fmt, customer.getOrderCount()));
        tvTotalSpent.setText(MoneyFormatter.format(customer.getTotalSpent()));

        String phone = customer.getPhone();
        boolean hasPhone = phone != null && !phone.trim().isEmpty();
        tvPhone.setText(hasPhone ? phone : getString(R.string.customer_no_phone_full));

        String email = customer.getEmail();
        tvEmail.setText(email != null && !email.trim().isEmpty() ? email : getString(R.string.customer_no_email_full));

        String address = customer.getAddress();
        tvAddress.setText(address != null && !address.trim().isEmpty() ? address : getString(R.string.customer_no_address_full));

        int teal = Color.parseColor("#FF087F90");
        int rose = Color.parseColor("#FFB84053");
        if (customer.isActive()) {
            tvStatus.setText(R.string.customer_status_active);
            tvStatus.setTextColor(teal);
            tvStatus.setBackgroundResource(R.drawable.bg_customer_status_active);

            btnToggleLock.setText(R.string.customer_lock_full);
            btnToggleLock.setTextColor(rose);
            btnToggleLock.setBackgroundTintList(ColorStateList.valueOf(Color.parseColor("#FFFCECEF")));
            btnToggleLock.setStrokeColor(ColorStateList.valueOf(Color.parseColor("#33B84053")));
        } else {
            tvStatus.setText(R.string.customer_status_locked);
            tvStatus.setTextColor(rose);
            tvStatus.setBackgroundResource(R.drawable.bg_customer_status_locked);

            btnToggleLock.setText(R.string.customer_unlock_full);
            btnToggleLock.setTextColor(teal);
            btnToggleLock.setBackgroundTintList(ColorStateList.valueOf(Color.parseColor("#FFE6F6F4")));
            btnToggleLock.setStrokeColor(ColorStateList.valueOf(Color.parseColor("#33087F90")));
        }

        btnCall.setOnClickListener(v -> {
            if (!hasPhone) {
                message(getString(R.string.customer_no_phone_call_err));
                return;
            }
            dialog.dismiss();
            startActivity(new Intent(Intent.ACTION_DIAL, Uri.parse("tel:" + phone.trim())));
        });

        btnToggleLock.setOnClickListener(v -> {
            dialog.dismiss();
            confirmToggleLock(customer);
        });

        dialog.show();
    }

    private void confirmToggleLock(Customer customer) {
        boolean willLock = customer.isActive();
        String title = getString(willLock ? R.string.customer_confirm_lock_title : R.string.customer_confirm_unlock_title);
        String message = getString(
                willLock ? R.string.customer_confirm_lock_msg_fmt : R.string.customer_confirm_unlock_msg_fmt,
                customer.getFullName()
        );
        vhu.edu.vn.utils.DialogHelper.showConfirmDialog(
                this,
                willLock ? R.drawable.ic_lock_small : R.drawable.ic_lock_open,
                title,
                message,
                getString(willLock ? R.string.customer_lock_short : R.string.customer_unlock_short),
                getString(R.string.common_cancel),
                willLock,
                () -> toggleLock(customer, !willLock)
        );
    }

    private void toggleLock(Customer customer, boolean newActive) {
        action("toggleLock", null, repo -> repo.users.setActive(customer.getId(), newActive), ok -> {
            if (Boolean.TRUE.equals(ok)) {
                customer.setActive(newActive);
                applyFilter();
                message(getString(newActive ? R.string.customer_unlocked_toast : R.string.customer_locked_toast));
            } else {
                message(getString(R.string.customer_toggle_err));
            }
        });
    }
}
