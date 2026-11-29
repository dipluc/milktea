package vhu.edu.vn;

import android.app.DatePickerDialog;
import android.app.TimePickerDialog;
import android.content.Intent;
import android.os.Bundle;
import android.view.View;
import android.widget.Button;
import android.widget.EditText;
import android.widget.ImageView;
import android.widget.RadioButton;
import android.widget.RadioGroup;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.app.AppCompatActivity;

import java.text.SimpleDateFormat;
import java.util.Calendar;
import java.util.List;
import java.util.Locale;

import vhu.edu.vn.dao.CartDAO;
import vhu.edu.vn.dao.OrderDAO;
import vhu.edu.vn.models.CartItem;
import vhu.edu.vn.models.Order;
import vhu.edu.vn.utils.LocaleHelper;
import vhu.edu.vn.utils.MoneyFormatter;
import vhu.edu.vn.utils.SessionManager;
import vhu.edu.vn.utils.StoreHoursManager;
import vhu.edu.vn.utils.Validator;

public class CheckoutActivity extends vhu.edu.vn.ui.common.BaseActivity {

    private ImageView btnBack;
    private EditText etReceiverName;
    private EditText etReceiverPhone;
    private EditText etReceiverAddress;
    private RadioGroup rgDeliveryMethod;
    private RadioButton rbPickup;
    private RadioButton rbDelivery;
    private EditText etPickupDate;
    private EditText etPickupTime;
    private RadioGroup rgPaymentMethod;
    private RadioButton rbCash;
    private RadioButton rbTransfer;
    private TextView tvSubtotal;
    private TextView tvTotal;
    private Button btnConfirmOrder;
    private View layoutCheckoutClosedBanner;
    private TextView tvCheckoutClosedBanner;
    private TextView tvPickupHoursHint;
    private TextView tvPickupValidationNote;

    private EditText etVoucherCode;
    private Button btnApplyVoucher;
    private TextView btnPickVoucher;
    private View layoutAppliedVoucher;
    private TextView tvAppliedVoucherInfo;
    private TextView btnRemoveVoucher;
    private TextView tvVoucherMessage;
    private View layoutCheckoutDiscount;
    private TextView tvCheckoutDiscountLabel;
    private TextView tvCheckoutDiscount;

    private SessionManager sessionManager;
    private StoreHoursManager storeHoursManager;

    private List<CartItem> cartItemList;
    private int subtotalAmount = 0;
    private int discountAmount = 0;
    private int totalAmount = 0;
    private vhu.edu.vn.models.Voucher appliedVoucher;
    private String requestKey;
    private Bundle restored;
    private boolean userEditedPickupTime = false;
    private android.widget.LinearLayout reviewItems;

    private final Calendar pickupCalendar = Calendar.getInstance();
    private final SimpleDateFormat dateFormat = new SimpleDateFormat("dd/MM/yyyy", Locale.getDefault());
    private final SimpleDateFormat timeFormat = new SimpleDateFormat("HH:mm", Locale.getDefault());
    private final SimpleDateFormat fullDateTimeFormat = new SimpleDateFormat("dd/MM/yyyy HH:mm", Locale.getDefault());

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        if(!requireLogin()) return;
        restored=savedInstanceState;
        requestKey=savedInstanceState==null?java.util.UUID.randomUUID().toString():savedInstanceState.getString("requestKey");
        vhu.edu.vn.databinding.ActivityCheckoutBinding binding = vhu.edu.vn.databinding.ActivityCheckoutBinding.inflate(getLayoutInflater());
        setContentView(binding.getRoot());

        sessionManager = new SessionManager(this);
        storeHoursManager = new StoreHoursManager(this);
        sessionManager.applyTheme();

        initViews();
        loadCartData();
        setupDateTimePickers();
        setupListeners();
        watch("placeOrder", true, (Long id) -> openOrder(id));
    }

    private void initViews() {
        btnBack = findViewById(R.id.arrow_left);
        etReceiverName = findViewById(R.id.et_receiver_name);
        etReceiverPhone = findViewById(R.id.et_receiver_phone);
        etReceiverAddress = findViewById(R.id.et_receiver_address);
        rgDeliveryMethod = findViewById(R.id.rg_delivery_method);
        rbPickup = findViewById(R.id.rb_pickup);
        rbDelivery = findViewById(R.id.rb_delivery);
        etPickupDate = findViewById(R.id.et_pickup_date);
        etPickupTime = findViewById(R.id.et_pickup_time);
        rgPaymentMethod = findViewById(R.id.rg_payment_method);
        rbCash = findViewById(R.id.rb_cash);
        rbTransfer = findViewById(R.id.rb_transfer);
        tvSubtotal = findViewById(R.id.tv_checkout_subtotal);
        tvTotal = findViewById(R.id.tv_checkout_total);
        btnConfirmOrder = findViewById(R.id.btn_confirm_order);
        layoutCheckoutClosedBanner = findViewById(R.id.layout_checkout_closed_banner);
        tvCheckoutClosedBanner = findViewById(R.id.tv_checkout_closed_banner);
        tvPickupHoursHint = findViewById(R.id.tv_pickup_hours_hint);
        tvPickupValidationNote = findViewById(R.id.tv_pickup_validation_note);

        etVoucherCode = findViewById(R.id.et_voucher_code);
        btnApplyVoucher = findViewById(R.id.btn_apply_voucher);
        btnPickVoucher = findViewById(R.id.btn_pick_voucher);
        layoutAppliedVoucher = findViewById(R.id.layout_applied_voucher);
        tvAppliedVoucherInfo = findViewById(R.id.tv_applied_voucher_info);
        btnRemoveVoucher = findViewById(R.id.btn_remove_voucher);
        tvVoucherMessage = findViewById(R.id.tv_voucher_message);
        layoutCheckoutDiscount = findViewById(R.id.layout_checkout_discount);
        tvCheckoutDiscountLabel = findViewById(R.id.tv_checkout_discount_label);
        tvCheckoutDiscount = findViewById(R.id.tv_checkout_discount);

        // Prefill from user session
        etReceiverName.setText(sessionManager.getFullName());
        etReceiverPhone.setText(sessionManager.getPhone());
        etReceiverAddress.setText(sessionManager.getAddress());
    }

    private void loadCartData() {
        long userId = sessionManager.getUserId();
        btnConfirmOrder.setEnabled(false);
        load("checkoutCart", repo -> repo.cart.getCartItems(userId), this::renderCart);
    }
    private void renderCart(List<CartItem> items) {
        cartItemList = items;
        subtotalAmount = 0;
        for (CartItem item : cartItemList) {
            subtotalAmount = Math.addExact(subtotalAmount, item.getLineTotal());
        }

        if (cartItemList.isEmpty()) {
            Toast.makeText(this, R.string.cart_empty_toast, Toast.LENGTH_SHORT).show();
            finish();
            return;
        }

        btnConfirmOrder.setEnabled(true);
        reviewItems=findViewById(R.id.checkout_review_items);
        reviewItems.removeAllViews();
        for(CartItem item:items) {
            TextView line=new TextView(this);
            String name = item.getDrink()==null
                    ? getString(R.string.checkout_item_unavailable)
                    : LocaleHelper.translateDrinkName(this, item.getDrink().getName());
            line.setText(name+" × "+item.getQuantity()+"\n"+item.getOptionsSummary(this)+"\n"+MoneyFormatter.format(item.getLineTotal()));
            line.setTextColor(getColor(R.color.text_primary));
            line.setTextSize(14); line.setPadding(0,12,0,12); reviewItems.addView(line);
        }
        recalculateTotals();
        String savedVoucher = restored != null
                ? restored.getString("appliedVoucherCode", "")
                : sessionManager.getSelectedVoucherCode();
        if (savedVoucher != null && !savedVoucher.isEmpty() && appliedVoucher == null) {
            applyVoucherByCode(savedVoucher, false);
        }
        updateStoreHoursUI();
    }

    private void recalculateTotals() {
        if (appliedVoucher != null) {
            String reason = vhu.edu.vn.domain.VoucherRules.ineligibleReason(this, appliedVoucher, subtotalAmount);
            if (reason == null) {
                discountAmount = vhu.edu.vn.domain.VoucherRules.calculateDiscount(appliedVoucher, subtotalAmount);
                layoutAppliedVoucher.setVisibility(View.VISIBLE);
                tvAppliedVoucherInfo.setText(getString(R.string.checkout_voucher_applied_fmt,
                        appliedVoucher.getCode(), MoneyFormatter.format(discountAmount)));
                tvVoucherMessage.setVisibility(View.GONE);
            } else {
                discountAmount = 0;
                appliedVoucher = null;
                layoutAppliedVoucher.setVisibility(View.GONE);
                tvVoucherMessage.setText(reason);
                tvVoucherMessage.setVisibility(View.VISIBLE);
            }
        } else {
            discountAmount = 0;
            if (layoutAppliedVoucher != null) layoutAppliedVoucher.setVisibility(View.GONE);
        }
        totalAmount = Math.max(0, subtotalAmount - discountAmount);
        tvSubtotal.setText(MoneyFormatter.format(subtotalAmount));
        if (layoutCheckoutDiscount != null) {
            if (discountAmount > 0 && appliedVoucher != null) {
                layoutCheckoutDiscount.setVisibility(View.VISIBLE);
                tvCheckoutDiscountLabel.setText(getString(R.string.checkout_discount_label) + " (" + appliedVoucher.getCode() + ")");
                tvCheckoutDiscount.setText("-" + MoneyFormatter.format(discountAmount));
            } else {
                layoutCheckoutDiscount.setVisibility(View.GONE);
            }
        }
        tvTotal.setText(MoneyFormatter.format(totalAmount));
        updateStoreHoursUI();
    }

    private void updateStoreHoursUI() {
        if (storeHoursManager == null || btnConfirmOrder == null) return;
        if (tvPickupHoursHint != null) {
            tvPickupHoursHint.setText(getString(R.string.checkout_pickup_hours_hint_fmt,
                    storeHoursManager.getOpenTimeLabel(), storeHoursManager.getCloseTimeLabel()));
        }
        if (!userEditedPickupTime) {
            syncDefaultPickupWithStoreHours();
        }
        String pickupError = getPickupValidationError();
        if (tvPickupValidationNote != null) {
            if (pickupError != null) {
                tvPickupValidationNote.setText(pickupError);
                tvPickupValidationNote.setVisibility(View.VISIBLE);
            } else {
                tvPickupValidationNote.setVisibility(View.GONE);
            }
        }

        boolean open = storeHoursManager.isOpenNow();
        if (layoutCheckoutClosedBanner != null) {
            layoutCheckoutClosedBanner.setVisibility(open ? View.GONE : View.VISIBLE);
        }
        if (tvCheckoutClosedBanner != null && !open) {
            tvCheckoutClosedBanner.setText(storeHoursManager.getClosedNotice(this));
        }
        boolean hasItems = cartItemList != null && !cartItemList.isEmpty();
        if (open) {
            btnConfirmOrder.setEnabled(hasItems && pickupError == null);
            int tint = (hasItems && pickupError == null)
                    ? android.graphics.Color.parseColor("#FF087F90")
                    : android.graphics.Color.parseColor("#FFACC0CA");
            btnConfirmOrder.setBackgroundTintList(android.content.res.ColorStateList.valueOf(tint));
            btnConfirmOrder.setText(getString(R.string.checkout_confirm_btn_fmt, MoneyFormatter.format(totalAmount)));
        } else {
            btnConfirmOrder.setEnabled(false);
            btnConfirmOrder.setBackgroundTintList(android.content.res.ColorStateList.valueOf(android.graphics.Color.parseColor("#FFACC0CA")));
            btnConfirmOrder.setText(storeHoursManager.getClosedShortLabel(this));
        }
    }

    private void syncDefaultPickupWithStoreHours() {
        long suggested = storeHoursManager.suggestPickupTimeMillis(System.currentTimeMillis());
        pickupCalendar.setTimeInMillis(suggested);
        if (etPickupDate != null) etPickupDate.setText(dateFormat.format(pickupCalendar.getTime()));
        if (etPickupTime != null) etPickupTime.setText(timeFormat.format(pickupCalendar.getTime()));
    }

    private String getPickupValidationError() {
        long now = System.currentTimeMillis();
        if (!vhu.edu.vn.domain.OrderRules.validPickup(pickupCalendar.getTimeInMillis(), now)) {
            return getString(R.string.checkout_err_pickup_15min);
        }
        if (storeHoursManager != null && !storeHoursManager.isWithinOperatingHours(
                pickupCalendar.get(Calendar.HOUR_OF_DAY),
                pickupCalendar.get(Calendar.MINUTE))) {
            return getString(R.string.checkout_err_pickup_hours_fmt,
                    timeFormat.format(pickupCalendar.getTime()),
                    storeHoursManager.getOpenTimeLabel(),
                    storeHoursManager.getCloseTimeLabel());
        }
        return null;
    }

    private void setupDateTimePickers() {
        if (restored != null) {
            pickupCalendar.setTimeInMillis(restored.getLong("pickupTime"));
            userEditedPickupTime = restored.getBoolean("userEditedPickupTime", false);
        } else {
            syncDefaultPickupWithStoreHours();
        }
        etPickupDate.setText(dateFormat.format(pickupCalendar.getTime()));
        etPickupTime.setText(timeFormat.format(pickupCalendar.getTime()));

        etPickupDate.setOnClickListener(v -> {
            int year = pickupCalendar.get(Calendar.YEAR);
            int month = pickupCalendar.get(Calendar.MONTH);
            int day = pickupCalendar.get(Calendar.DAY_OF_MONTH);

            DatePickerDialog dialog = new DatePickerDialog(this, (view, y, m, d) -> {
                userEditedPickupTime = true;
                pickupCalendar.set(Calendar.YEAR, y);
                pickupCalendar.set(Calendar.MONTH, m);
                pickupCalendar.set(Calendar.DAY_OF_MONTH, d);
                etPickupDate.setText(dateFormat.format(pickupCalendar.getTime()));
                updateStoreHoursUI();
            }, year, month, day);

            // Cannot choose past date
            dialog.getDatePicker().setMinDate(System.currentTimeMillis() - 1000);
            dialog.show();
        });

        etPickupTime.setOnClickListener(v -> {
            int hour = pickupCalendar.get(Calendar.HOUR_OF_DAY);
            int minute = pickupCalendar.get(Calendar.MINUTE);

            TimePickerDialog dialog = new TimePickerDialog(this, (view, h, m) -> {
                userEditedPickupTime = true;
                pickupCalendar.set(Calendar.HOUR_OF_DAY, h);
                pickupCalendar.set(Calendar.MINUTE, m);
                etPickupTime.setText(timeFormat.format(pickupCalendar.getTime()));
                updateStoreHoursUI();
            }, hour, minute, true);

            dialog.show();
        });
        updateStoreHoursUI();
    }

    private void setupListeners() {
        btnBack.setOnClickListener(v -> finish());
        btnConfirmOrder.setOnClickListener(v -> handleConfirmOrder());
        rgDeliveryMethod.setOnCheckedChangeListener((group,id) -> {
            etReceiverAddress.setEnabled(id==R.id.rb_delivery);
            findViewById(R.id.layout_store_pickup_note).setVisibility(id==R.id.rb_pickup?android.view.View.VISIBLE:android.view.View.GONE);
        });
        etReceiverAddress.setEnabled(rbDelivery.isChecked());

        if (btnApplyVoucher != null) {
            btnApplyVoucher.setOnClickListener(v -> {
                String code = etVoucherCode.getText().toString();
                applyVoucherByCode(code, true);
            });
        }
        if (btnRemoveVoucher != null) {
            btnRemoveVoucher.setOnClickListener(v -> {
                appliedVoucher = null;
                etVoucherCode.setText("");
                tvVoucherMessage.setVisibility(View.GONE);
                sessionManager.clearSelectedVoucherCode();
                recalculateTotals();
            });
        }
        if (btnPickVoucher != null) {
            btnPickVoucher.setOnClickListener(v -> showVoucherPickerSheet());
        }
    }

    private void applyVoucherByCode(String rawCode, boolean showErrorFeedback) {
        String code = vhu.edu.vn.domain.VoucherRules.normalizeCode(rawCode);
        if (code.isEmpty()) {
            if (showErrorFeedback) {
                tvVoucherMessage.setText(R.string.checkout_voucher_empty_err);
                tvVoucherMessage.setVisibility(View.VISIBLE);
            }
            return;
        }
        load("applyVoucher", repo -> repo.vouchers.getVoucherByCode(code), voucher -> {
            String reason = vhu.edu.vn.domain.VoucherRules.ineligibleReason(this, voucher, subtotalAmount);
            if (reason != null) {
                appliedVoucher = null;
                tvVoucherMessage.setText(reason);
                tvVoucherMessage.setVisibility(View.VISIBLE);
                recalculateTotals();
                return;
            }
            appliedVoucher = voucher;
            etVoucherCode.setText(voucher.getCode());
            sessionManager.setSelectedVoucherCode(voucher.getCode());
            tvVoucherMessage.setVisibility(View.GONE);
            recalculateTotals();
            Toast.makeText(this, getString(R.string.checkout_voucher_applied_toast_fmt, voucher.getCode()), Toast.LENGTH_SHORT).show();
        });
    }

    private void showVoucherPickerSheet() {
        load("pickVouchers", repo -> repo.vouchers.getAllVouchers(true), vouchers -> {
            com.google.android.material.bottomsheet.BottomSheetDialog dialog =
                    new com.google.android.material.bottomsheet.BottomSheetDialog(this);
            View sheet = getLayoutInflater().inflate(R.layout.dialog_custom_menu, null);
            TextView tvTitle = sheet.findViewById(R.id.tv_menu_dialog_title);
            TextView tvSub = sheet.findViewById(R.id.tv_menu_dialog_subtitle);
            android.widget.LinearLayout container = sheet.findViewById(R.id.layout_menu_options);

            tvTitle.setText(R.string.checkout_voucher_picker_title);
            tvSub.setText(getString(R.string.checkout_voucher_picker_sub_fmt, MoneyFormatter.format(subtotalAmount)));

            if (vouchers == null || vouchers.isEmpty()) {
                TextView empty = new TextView(this);
                empty.setText(R.string.checkout_voucher_picker_empty);
                empty.setTextColor(getColor(R.color.color_102_123_132));
                empty.setPadding(8, 20, 8, 20);
                container.addView(empty);
            } else {
                for (vhu.edu.vn.models.Voucher v : vouchers) {
                    View row = getLayoutInflater().inflate(R.layout.item_menu_option, container, false);
                    ImageView icon = row.findViewById(R.id.img_menu_icon);
                    TextView rowTitle = row.findViewById(R.id.tv_menu_title);
                    TextView rowDesc = row.findViewById(R.id.tv_menu_desc);
                    icon.setImageResource(R.drawable.ic_nav_voucher_inactive);
                    String reason = vhu.edu.vn.domain.VoucherRules.ineligibleReason(this, v, subtotalAmount);
                    int discount = vhu.edu.vn.domain.VoucherRules.calculateDiscount(v, subtotalAmount);
                    rowTitle.setText(v.getCode() + " · " + v.getTitle());
                    if (reason == null) {
                        icon.setColorFilter(android.graphics.Color.parseColor("#FF087F90"));
                        rowTitle.setTextColor(android.graphics.Color.parseColor("#FF182F38"));
                        rowDesc.setText(getString(R.string.checkout_voucher_row_desc_fmt, MoneyFormatter.format(discount)));
                        row.setOnClickListener(click -> {
                            dialog.dismiss();
                            appliedVoucher = v;
                            etVoucherCode.setText(v.getCode());
                            sessionManager.setSelectedVoucherCode(v.getCode());
                            tvVoucherMessage.setVisibility(View.GONE);
                            recalculateTotals();
                        });
                    } else {
                        icon.setColorFilter(android.graphics.Color.parseColor("#FFACC0CA"));
                        rowTitle.setTextColor(android.graphics.Color.parseColor("#FF667B84"));
                        rowDesc.setText(reason);
                        row.setAlpha(0.65f);
                    }
                    container.addView(row);
                }
            }
            View btnClose = sheet.findViewById(R.id.btn_menu_dialog_close);
            if (btnClose != null) btnClose.setOnClickListener(c -> dialog.dismiss());
            dialog.setContentView(sheet);
            dialog.show();
        });
    }

    private void handleConfirmOrder() {
        if(cartItemList==null || cartItemList.isEmpty()) return;
        if (storeHoursManager != null && !storeHoursManager.isOpenNow()) {
            updateStoreHoursUI();
            message(storeHoursManager.getClosedNotice(this));
            return;
        }
        String receiverName = etReceiverName.getText().toString().trim();
        String phone = etReceiverPhone.getText().toString().trim();
        String address = etReceiverAddress.getText().toString().trim();

        if (!Validator.isNotEmpty(receiverName)) {
            etReceiverName.setError(getString(R.string.checkout_err_name));
            etReceiverName.requestFocus();
            return;
        }

        if (!Validator.isValidPhone(phone)) {
            etReceiverPhone.setError(getString(R.string.checkout_err_phone));
            etReceiverPhone.requestFocus();
            return;
        }

        if (rbDelivery.isChecked() && !Validator.isNotEmpty(address)) {
            etReceiverAddress.setError(getString(R.string.checkout_err_address));
            etReceiverAddress.requestFocus();
            return;
        }

        // Kiểm tra giờ nhận không sớm hơn hiện tại 15 phút
        Calendar nowPlus15 = Calendar.getInstance();
        nowPlus15.add(Calendar.MINUTE, 15);
        if (pickupCalendar.before(nowPlus15)) {
            Toast.makeText(this, R.string.checkout_err_pickup_15min, Toast.LENGTH_LONG).show();
            return;
        }

        if (storeHoursManager != null && !storeHoursManager.isOpenAt(
                pickupCalendar.get(Calendar.HOUR_OF_DAY),
                pickupCalendar.get(Calendar.MINUTE))) {
            Toast.makeText(this, getString(R.string.checkout_err_pickup_hours_submit_fmt,
                    storeHoursManager.getOpenTimeLabel(), storeHoursManager.getCloseTimeLabel()), Toast.LENGTH_LONG).show();
            return;
        }

        String pickupMethod = getString(rbPickup.isChecked()
                ? R.string.checkout_pickup_method_store
                : R.string.checkout_pickup_method_delivery);
        String pickupTimeStr = etPickupDate.getText().toString() + " " + etPickupTime.getText().toString();
        String paymentMethod = rbCash.isChecked() ? Order.CASH : Order.TRANSFER;

        vhu.edu.vn.utils.DialogHelper.showConfirmDialog(
                this,
                R.drawable.ic_shopping_bag,
                getString(R.string.checkout_confirm_title),
                getString(R.string.checkout_confirm_msg_fmt,
                        MoneyFormatter.format(totalAmount), pickupTimeStr, pickupMethod),
                getString(R.string.checkout_place_now),
                getString(R.string.checkout_review_again),
                false,
                () -> processOrder(receiverName, phone, address, pickupMethod, pickupTimeStr, paymentMethod)
        );
    }

    private void processOrder(String receiverName, String phone, String address, String pickupMethod, String pickupTimeStr, String paymentMethod) {
        if (storeHoursManager != null && !storeHoursManager.isOpenNow()) {
            updateStoreHoursUI();
            message(storeHoursManager.getClosedNotice(this));
            return;
        }
        if (storeHoursManager != null && !storeHoursManager.isOpenAt(
                pickupCalendar.get(Calendar.HOUR_OF_DAY),
                pickupCalendar.get(Calendar.MINUTE))) {
            message(getString(R.string.checkout_err_pickup_hours_submit_fmt,
                    storeHoursManager.getOpenTimeLabel(), storeHoursManager.getCloseTimeLabel()));
            return;
        }
        long userId=sessionManager.getUserId();
        if(!vhu.edu.vn.domain.OrderRules.validPickup(pickupCalendar.getTimeInMillis(),System.currentTimeMillis())) {
            message(getString(R.string.checkout_err_pickup_15min)); return;
        }
        Order order=new Order(0,userId,fullDateTimeFormat.format(Calendar.getInstance().getTime()),pickupTimeStr,
            receiverName,phone,rbPickup.isChecked()?getString(R.string.checkout_store_pickup_address):address,paymentMethod,Order.STATUS_PENDING,totalAmount);
        order.setDeliveryMethod(rbPickup.isChecked()?Order.PICKUP:Order.DELIVERY);
        order.setRequestKey(requestKey);
        if (appliedVoucher != null && discountAmount > 0) {
            order.setVoucherCode(appliedVoucher.getCode());
            order.setDiscountAmount(discountAmount);
        }
        List<CartItem> reviewed=new java.util.ArrayList<>(cartItemList);
        action("placeOrder",btnConfirmOrder,repo -> repo.orders.createOrder(order,reviewed), id -> {
            sessionManager.clearSelectedVoucherCode();
            if (Order.TRANSFER.equals(paymentMethod)) showTransferPaymentDialog(id);
            else openOrder(id);
        });
    }

    /** Mô phỏng bước quét mã chuyển khoản của chuỗi cửa hàng thực tế: hiện QR + thông tin trước khi báo đã chuyển. */
    private void showTransferPaymentDialog(long orderId) {
        View view = getLayoutInflater().inflate(R.layout.dialog_transfer_payment, null);
        TextView tvAmount = view.findViewById(R.id.tv_transfer_amount);
        TextView tvContent = view.findViewById(R.id.tv_transfer_content);
        Button btnLater = view.findViewById(R.id.btn_transfer_later);
        com.google.android.material.button.MaterialButton btnConfirm = view.findViewById(R.id.btn_transfer_confirm);

        tvAmount.setText(getString(R.string.transfer_amount_fmt, MoneyFormatter.format(totalAmount)));
        tvContent.setText(getString(R.string.transfer_content_fmt, String.format(Locale.getDefault(), "TC-%04d", orderId)));

        AlertDialog dialog = new AlertDialog.Builder(this).setView(view).setCancelable(false).create();
        if (dialog.getWindow() != null) {
            dialog.getWindow().setBackgroundDrawable(new android.graphics.drawable.ColorDrawable(android.graphics.Color.TRANSPARENT));
        }
        dialog.show();
        vhu.edu.vn.utils.DialogHelper.applyCompactDialogWidth(dialog, this, 316);

        btnLater.setOnClickListener(v -> { dialog.dismiss(); openOrder(orderId); });
        btnConfirm.setOnClickListener(v -> {
            long userId = sessionManager.getUserId();
            action("reportPayment", btnConfirm, repo -> repo.orders.updatePayment(orderId, userId, false), ok -> {
                dialog.dismiss();
                openOrder(orderId);
            });
        });
    }

    private void openOrder(long id) {
        sessionManager.clearSelectedVoucherCode();
        Intent intent=new Intent(this,OrderDetailActivity.class);
        intent.putExtra("order_id",id); startActivity(intent); finish();
    }
    @Override
    protected void onResume() {
        super.onResume();
        updateStoreHoursUI();
    }

    @Override protected void onSaveInstanceState(Bundle out) {
        out.putString("requestKey",requestKey); out.putLong("pickupTime",pickupCalendar.getTimeInMillis());
        out.putBoolean("userEditedPickupTime", userEditedPickupTime);
        out.putString("appliedVoucherCode", appliedVoucher == null ? "" : appliedVoucher.getCode());
        super.onSaveInstanceState(out);
    }
}
