package vhu.edu.vn;

import android.content.Intent;
import android.graphics.Color;
import android.graphics.drawable.ColorDrawable;
import android.os.Bundle;
import android.text.Editable;
import android.text.TextWatcher;
import android.view.View;
import android.widget.Button;
import android.widget.EditText;
import android.widget.ListView;
import android.widget.RadioButton;
import android.widget.RadioGroup;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AlertDialog;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

import vhu.edu.vn.adapters.VoucherAdapter;
import vhu.edu.vn.domain.VoucherRules;
import vhu.edu.vn.models.Voucher;
import vhu.edu.vn.ui.common.BottomNavController;
import vhu.edu.vn.utils.DialogHelper;
import vhu.edu.vn.utils.MenuDialogHelper;
import vhu.edu.vn.utils.SessionManager;
import vhu.edu.vn.utils.UIUtils;

public class VoucherManageActivity extends vhu.edu.vn.ui.common.BaseActivity {

    private TextView tvPageTitle;
    private TextView tvSubtitle;
    private TextView tvAdminBadge;
    private View layoutAddVoucher;
    private Button btnAddVoucher;
    private EditText etSearch;
    private View layoutEmpty;
    private ListView lvVouchers;

    private BottomNavController bottomNav;
    private SessionManager sessionManager;
    private VoucherAdapter adapter;
    private final List<Voucher> allVouchers = new ArrayList<>();
    private final List<Voucher> filteredVouchers = new ArrayList<>();
    private String currentQuery = "";
    private boolean isAdmin = false;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        if (!requireLogin()) return;

        sessionManager = new SessionManager(this);
        sessionManager.applyTheme();
        isAdmin = sessionManager.isAdmin();

        setContentView(R.layout.activity_voucher_manage);

        initViews();
        setupListeners();
        setupBottomNav();
        watch("voucherWrite", true, (Boolean ok) -> loadVouchers());
        loadVouchers();
    }

    private void initViews() {
        tvPageTitle = findViewById(R.id.tv_voucher_page_title);
        tvSubtitle = findViewById(R.id.tv_voucher_subtitle);
        tvAdminBadge = findViewById(R.id.tv_voucher_admin_badge);
        layoutAddVoucher = findViewById(R.id.layout_add_voucher);
        btnAddVoucher = findViewById(R.id.btn_add_voucher);
        etSearch = findViewById(R.id.et_voucher_search);
        layoutEmpty = findViewById(R.id.layout_empty_vouchers);
        lvVouchers = findViewById(R.id.lv_vouchers);

        if (isAdmin) {
            tvPageTitle.setText(R.string.voucher_manage_title);
            tvAdminBadge.setVisibility(View.VISIBLE);
            layoutAddVoucher.setVisibility(View.VISIBLE);
        } else {
            tvPageTitle.setText(R.string.voucher_browse_title);
            tvAdminBadge.setVisibility(View.GONE);
            layoutAddVoucher.setVisibility(View.GONE);
        }

        adapter = new VoucherAdapter(this, filteredVouchers, isAdmin);
        adapter.setOnVoucherActionListener(new VoucherAdapter.OnVoucherActionListener() {
            @Override
            public void onUseVoucher(Voucher voucher) {
                sessionManager.setSelectedVoucherCode(voucher.getCode());
                Toast.makeText(VoucherManageActivity.this,
                        getString(R.string.voucher_selected_toast_fmt, voucher.getCode()),
                        Toast.LENGTH_SHORT).show();
                Intent intent = new Intent(VoucherManageActivity.this, CartActivity.class);
                navigateWithGlowTransition(intent, bottomNav.getGlowBubble());
            }

            @Override
            public void onToggleActive(Voucher voucher, boolean active) {
                long id = voucher.getId();
                action("voucherWrite", btnAddVoucher, repo -> repo.vouchers.setActive(id, active), ok -> loadVouchers());
            }

            @Override
            public void onMenuClick(Voucher voucher, View anchor) {
                MenuDialogHelper.showAdminVoucherMenu(VoucherManageActivity.this, voucher.getCode(), optionId -> {
                    if (optionId == MenuDialogHelper.OPTION_EDIT_VOUCHER) {
                        showAddEditDialog(voucher);
                    } else if (optionId == MenuDialogHelper.OPTION_DELETE_VOUCHER) {
                        confirmDeleteVoucher(voucher);
                    }
                });
            }
        });
        lvVouchers.setAdapter(adapter);
    }

    private void setupListeners() {
        btnAddVoucher.setOnClickListener(v -> showAddEditDialog(null));

        etSearch.addTextChangedListener(new TextWatcher() {
            @Override public void beforeTextChanged(CharSequence s, int start, int count, int after) {}
            @Override public void onTextChanged(CharSequence s, int start, int before, int count) {
                currentQuery = s.toString().trim().toLowerCase(Locale.getDefault());
                applyFilter();
            }
            @Override public void afterTextChanged(Editable s) {}
        });
    }

    private void setupBottomNav() {
        bottomNav = new BottomNavController(this).setup(isAdmin, BottomNavController.Tab.VOUCHERS);

        if (isAdmin) {
            bottomNav.getItemView(BottomNavController.Tab.MENU)
                    .setOnClickListener(v -> navigateWithGlowTransition(ManageDrinkActivity.class, bottomNav.getGlowBubble()));
            bottomNav.getItemView(BottomNavController.Tab.CART)
                    .setOnClickListener(v -> navigateWithGlowTransition(CustomerManageActivity.class, bottomNav.getGlowBubble()));
        } else {
            bottomNav.getItemView(BottomNavController.Tab.MENU).setOnClickListener(v -> {
                Intent intent = new Intent(this, MainActivity.class);
                intent.setFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP | Intent.FLAG_ACTIVITY_SINGLE_TOP);
                navigateWithGlowTransition(intent, bottomNav.getGlowBubble());
            });
            bottomNav.getItemView(BottomNavController.Tab.CART)
                    .setOnClickListener(v -> navigateWithGlowTransition(CartActivity.class, bottomNav.getGlowBubble()));
        }

        bottomNav.getItemView(BottomNavController.Tab.VOUCHERS).setOnClickListener(v -> loadVouchers());
        bottomNav.getItemView(BottomNavController.Tab.ORDERS)
                .setOnClickListener(v -> navigateWithGlowTransition(OrderHistoryActivity.class, bottomNav.getGlowBubble()));
        bottomNav.getItemView(BottomNavController.Tab.ACCOUNT)
                .setOnClickListener(v -> navigateWithGlowTransition(SettingsActivity.class, bottomNav.getGlowBubble()));
    }

    private static final class VoucherPageData {
        List<Voucher> vouchers;
        int cartCount;
    }

    private void loadVouchers() {
        boolean onlyActive = !isAdmin;
        long userId = sessionManager.getUserId();
        boolean admin = isAdmin;
        load("vouchers", repo -> {
            VoucherPageData data = new VoucherPageData();
            data.vouchers = repo.vouchers.getAllVouchers(onlyActive);
            data.cartCount = admin ? 0 : repo.cart.getCartItemCount(userId);
            return data;
        }, data -> {
            allVouchers.clear();
            allVouchers.addAll(data.vouchers);
            if (bottomNav != null) {
                bottomNav.setCartBadgeCount(isAdmin ? 0 : data.cartCount);
            }
            applyFilter();
        });
    }

    private void applyFilter() {
        filteredVouchers.clear();
        int activeCount = 0;
        int totalUsed = 0;
        for (Voucher v : allVouchers) {
            if (v.isActive()) activeCount++;
            totalUsed += v.getUsedCount();
            if (currentQuery.isEmpty()
                    || v.getCode().toLowerCase(Locale.getDefault()).contains(currentQuery)
                    || v.getTitle().toLowerCase(Locale.getDefault()).contains(currentQuery)
                    || v.getDescription().toLowerCase(Locale.getDefault()).contains(currentQuery)) {
                filteredVouchers.add(v);
            }
        }
        adapter.notifyDataSetChanged();
        UIUtils.setListViewHeightBasedOnChildren(lvVouchers);

        if (isAdmin) {
            tvSubtitle.setText(getString(R.string.voucher_admin_subtitle_fmt,
                    allVouchers.size(), activeCount, totalUsed));
        } else {
            tvSubtitle.setText(getString(R.string.voucher_customer_subtitle_fmt,
                    filteredVouchers.size()));
        }
        boolean empty = filteredVouchers.isEmpty();
        layoutEmpty.setVisibility(empty ? View.VISIBLE : View.GONE);
        lvVouchers.setVisibility(empty ? View.GONE : View.VISIBLE);
    }

    private void showAddEditDialog(Voucher editing) {
        View view = getLayoutInflater().inflate(R.layout.dialog_add_edit_voucher, null);
        TextView tvTitle = view.findViewById(R.id.tv_voucher_dialog_title);
        EditText etCode = view.findViewById(R.id.et_voucher_form_code);
        EditText etTitle = view.findViewById(R.id.et_voucher_form_title);
        EditText etDesc = view.findViewById(R.id.et_voucher_form_desc);
        RadioGroup rgType = view.findViewById(R.id.rg_voucher_type);
        RadioButton rbFixed = view.findViewById(R.id.rb_voucher_fixed);
        RadioButton rbPercent = view.findViewById(R.id.rb_voucher_percent);
        TextView tvValueLabel = view.findViewById(R.id.tv_voucher_value_label);
        EditText etValue = view.findViewById(R.id.et_voucher_form_value);
        View layoutMax = view.findViewById(R.id.layout_voucher_max_discount);
        EditText etMax = view.findViewById(R.id.et_voucher_form_max);
        EditText etMinOrder = view.findViewById(R.id.et_voucher_form_min_order);
        EditText etLimit = view.findViewById(R.id.et_voucher_form_limit);
        TextView tvError = view.findViewById(R.id.tv_voucher_form_error);
        View btnCancel = view.findViewById(R.id.btn_voucher_form_cancel);
        View btnSave = view.findViewById(R.id.btn_voucher_form_save);

        if (editing != null) {
            tvTitle.setText(R.string.voucher_dialog_edit_title);
            etCode.setText(editing.getCode());
            etTitle.setText(editing.getTitle());
            etDesc.setText(editing.getDescription());
            if (editing.isPercent()) {
                rbPercent.setChecked(true);
                layoutMax.setVisibility(View.VISIBLE);
                tvValueLabel.setText(R.string.voucher_value_percent_label);
            } else {
                rbFixed.setChecked(true);
                layoutMax.setVisibility(View.GONE);
                tvValueLabel.setText(R.string.voucher_value_fixed_label);
            }
            etValue.setText(String.valueOf(editing.getDiscountValue()));
            etMax.setText(String.valueOf(editing.getMaxDiscount()));
            etMinOrder.setText(String.valueOf(editing.getMinOrderAmount()));
            etLimit.setText(String.valueOf(editing.getUsageLimit()));
        }

        rgType.setOnCheckedChangeListener((group, checkedId) -> {
            boolean percent = checkedId == R.id.rb_voucher_percent;
            layoutMax.setVisibility(percent ? View.VISIBLE : View.GONE);
            tvValueLabel.setText(percent ? R.string.voucher_value_percent_label : R.string.voucher_value_fixed_label);
            etValue.setHint(percent ? "15" : "10000");
        });

        AlertDialog dialog = new AlertDialog.Builder(this).setView(view).create();
        if (dialog.getWindow() != null) {
            dialog.getWindow().setBackgroundDrawable(new ColorDrawable(Color.TRANSPARENT));
        }
        dialog.show();
        DialogHelper.applyCompactDialogWidth(dialog, this, 326);

        btnCancel.setOnClickListener(v -> dialog.dismiss());
        btnSave.setOnClickListener(v -> {
            tvError.setVisibility(View.GONE);
            boolean percent = rbPercent.isChecked();
            int value = parseIntOrDefault(etValue.getText().toString(), -1);
            int maxDiscount = percent ? parseIntOrDefault(etMax.getText().toString(), 0) : 0;
            int minOrder = parseIntOrDefault(etMinOrder.getText().toString(), 0);
            int limit = parseIntOrDefault(etLimit.getText().toString(), 0);

            Voucher candidate = new Voucher(
                    editing == null ? 0 : editing.getId(),
                    etCode.getText().toString(),
                    etTitle.getText().toString(),
                    etDesc.getText().toString(),
                    percent ? Voucher.TYPE_PERCENT : Voucher.TYPE_FIXED,
                    value,
                    maxDiscount,
                    minOrder,
                    limit,
                    editing == null ? 0 : editing.getUsedCount(),
                    editing == null ? 1 : editing.getIsActive()
            );

            try {
                VoucherRules.validateForSave(this, candidate);
            } catch (IllegalArgumentException ex) {
                tvError.setText(ex.getMessage());
                tvError.setVisibility(View.VISIBLE);
                return;
            }

            action("voucherWrite", btnSave, repo -> {
                if (editing == null) {
                    return repo.vouchers.insertVoucher(candidate) > 0;
                } else {
                    return repo.vouchers.updateVoucher(candidate);
                }
            }, ok -> {
                if (Boolean.TRUE.equals(ok)) {
                    dialog.dismiss();
                    Toast.makeText(this,
                            editing == null
                                    ? getString(R.string.voucher_created_fmt, candidate.getCode())
                                    : getString(R.string.voucher_updated_toast),
                            Toast.LENGTH_SHORT).show();
                    loadVouchers();
                } else {
                    tvError.setText(R.string.voucher_save_err);
                    tvError.setVisibility(View.VISIBLE);
                }
            });
        });
    }

    private int parseIntOrDefault(String raw, int fallback) {
        String s = raw == null ? "" : raw.trim();
        if (s.isEmpty()) return fallback;
        try {
            return Integer.parseInt(s);
        } catch (NumberFormatException e) {
            return -1;
        }
    }

    private void confirmDeleteVoucher(Voucher voucher) {
        DialogHelper.showConfirmDialog(
                this,
                R.drawable.ic_trash_2,
                getString(R.string.voucher_delete_title_fmt, voucher.getCode()),
                getString(R.string.voucher_delete_msg),
                getString(R.string.voucher_delete_btn),
                getString(R.string.common_cancel),
                true,
                () -> action("voucherWrite", btnAddVoucher, repo -> repo.vouchers.deleteVoucher(voucher.getId()), ok -> {
                    if (Boolean.TRUE.equals(ok)) {
                        Toast.makeText(this, getString(R.string.voucher_deleted_fmt, voucher.getCode()), Toast.LENGTH_SHORT).show();
                        loadVouchers();
                    }
                })
        );
    }

    @Override
    protected void onResume() {
        super.onResume();
        loadVouchers();
    }
}
