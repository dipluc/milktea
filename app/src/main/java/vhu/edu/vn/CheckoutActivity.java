package vhu.edu.vn;

import android.app.DatePickerDialog;
import android.app.TimePickerDialog;
import android.content.Intent;
import android.os.Bundle;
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
import vhu.edu.vn.utils.MoneyFormatter;
import vhu.edu.vn.utils.SessionManager;
import vhu.edu.vn.utils.Validator;

public class CheckoutActivity extends AppCompatActivity {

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

    private SessionManager sessionManager;
    private CartDAO cartDAO;
    private OrderDAO orderDAO;

    private List<CartItem> cartItemList;
    private int totalAmount = 0;

    private final Calendar pickupCalendar = Calendar.getInstance();
    private final SimpleDateFormat dateFormat = new SimpleDateFormat("dd/MM/yyyy", Locale.getDefault());
    private final SimpleDateFormat timeFormat = new SimpleDateFormat("HH:mm", Locale.getDefault());
    private final SimpleDateFormat fullDateTimeFormat = new SimpleDateFormat("dd/MM/yyyy HH:mm", Locale.getDefault());

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_checkout);

        sessionManager = new SessionManager(this);
        sessionManager.applyTheme();
        cartDAO = new CartDAO(this);
        orderDAO = new OrderDAO(this);

        initViews();
        loadCartData();
        setupDateTimePickers();
        setupListeners();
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

        // Prefill from user session
        etReceiverName.setText(sessionManager.getFullName());
        etReceiverPhone.setText(sessionManager.getPhone());
        etReceiverAddress.setText(sessionManager.getAddress());
    }

    private void loadCartData() {
        long userId = sessionManager.getUserId();
        cartItemList = cartDAO.getCartItems(userId);
        totalAmount = 0;
        for (CartItem item : cartItemList) {
            totalAmount += item.getLineTotal();
        }

        if (cartItemList.isEmpty()) {
            Toast.makeText(this, "Giỏ hàng đang trống", Toast.LENGTH_SHORT).show();
            finish();
            return;
        }

        tvSubtotal.setText(MoneyFormatter.format(totalAmount));
        tvTotal.setText(MoneyFormatter.format(totalAmount));
        btnConfirmOrder.setText("Xác nhận đặt hàng · " + MoneyFormatter.format(totalAmount));
    }

    private void setupDateTimePickers() {
        // Default: 20 minutes from now
        pickupCalendar.add(Calendar.MINUTE, 20);
        etPickupDate.setText(dateFormat.format(pickupCalendar.getTime()));
        etPickupTime.setText(timeFormat.format(pickupCalendar.getTime()));

        etPickupDate.setOnClickListener(v -> {
            int year = pickupCalendar.get(Calendar.YEAR);
            int month = pickupCalendar.get(Calendar.MONTH);
            int day = pickupCalendar.get(Calendar.DAY_OF_MONTH);

            DatePickerDialog dialog = new DatePickerDialog(this, (view, y, m, d) -> {
                pickupCalendar.set(Calendar.YEAR, y);
                pickupCalendar.set(Calendar.MONTH, m);
                pickupCalendar.set(Calendar.DAY_OF_MONTH, d);
                etPickupDate.setText(dateFormat.format(pickupCalendar.getTime()));
            }, year, month, day);

            // Cannot choose past date
            dialog.getDatePicker().setMinDate(System.currentTimeMillis() - 1000);
            dialog.show();
        });

        etPickupTime.setOnClickListener(v -> {
            int hour = pickupCalendar.get(Calendar.HOUR_OF_DAY);
            int minute = pickupCalendar.get(Calendar.MINUTE);

            TimePickerDialog dialog = new TimePickerDialog(this, (view, h, m) -> {
                pickupCalendar.set(Calendar.HOUR_OF_DAY, h);
                pickupCalendar.set(Calendar.MINUTE, m);
                etPickupTime.setText(timeFormat.format(pickupCalendar.getTime()));
            }, hour, minute, true);

            dialog.show();
        });
    }

    private void setupListeners() {
        btnBack.setOnClickListener(v -> finish());
        btnConfirmOrder.setOnClickListener(v -> handleConfirmOrder());
    }

    private void handleConfirmOrder() {
        String receiverName = etReceiverName.getText().toString().trim();
        String phone = etReceiverPhone.getText().toString().trim();
        String address = etReceiverAddress.getText().toString().trim();

        if (!Validator.isNotEmpty(receiverName)) {
            etReceiverName.setError("Vui lòng nhập tên người nhận");
            etReceiverName.requestFocus();
            return;
        }

        if (!Validator.isValidPhone(phone)) {
            etReceiverPhone.setError("Số điện thoại không hợp lệ (10 chữ số)");
            etReceiverPhone.requestFocus();
            return;
        }

        if (rbDelivery.isChecked() && !Validator.isNotEmpty(address)) {
            etReceiverAddress.setError("Vui lòng nhập địa chỉ giao hàng");
            etReceiverAddress.requestFocus();
            return;
        }

        // Kiểm tra giờ nhận không sớm hơn hiện tại 15 phút
        Calendar nowPlus15 = Calendar.getInstance();
        nowPlus15.add(Calendar.MINUTE, 15);
        if (pickupCalendar.before(nowPlus15)) {
            Toast.makeText(this, "Thời gian nhận món phải sau thời điểm hiện tại ít nhất 15 phút!", Toast.LENGTH_LONG).show();
            return;
        }

        String pickupMethod = rbPickup.isChecked() ? "Đến lấy tại quán" : "Giao hàng tận nơi";
        String pickupTimeStr = etPickupDate.getText().toString() + " " + etPickupTime.getText().toString();
        String paymentMethod = rbCash.isChecked() ? "Tiền mặt khi nhận hàng (COD)" : "Chuyển khoản mô phỏng";

        vhu.edu.vn.utils.DialogHelper.showConfirmDialog(
                this,
                R.drawable.ic_shopping_bag,
                "Xác nhận đặt đơn?",
                "Tổng thanh toán: " + MoneyFormatter.format(totalAmount) + "\nThời gian nhận: " + pickupTimeStr + "\nHình thức: " + pickupMethod,
                "Đặt ngay",
                "Xem lại",
                false,
                () -> processOrder(receiverName, phone, address, pickupMethod, pickupTimeStr, paymentMethod)
        );
    }

    private void processOrder(String receiverName, String phone, String address, String pickupMethod, String pickupTimeStr, String paymentMethod) {
        long userId = sessionManager.getUserId();
        String createdAt = fullDateTimeFormat.format(Calendar.getInstance().getTime());

        String finalAddress = rbPickup.isChecked() ? "Lấy tại quầy (120 Nguyễn Trãi, Q.5)" : address;

        Order order = new Order(
                0,
                userId,
                createdAt,
                pickupTimeStr,
                receiverName,
                phone,
                finalAddress,
                paymentMethod,
                Order.STATUS_PENDING,
                totalAmount
        );

        long orderId = orderDAO.createOrder(order, cartItemList);
        if (orderId > 0) {
            Toast.makeText(this, "🎉 Đặt hàng thành công! Mã đơn: #TC-" + String.format("%04d", orderId), Toast.LENGTH_LONG).show();
            Intent intent = new Intent(CheckoutActivity.this, OrderDetailActivity.class);
            intent.putExtra("order_id", orderId);
            startActivity(intent);
            finish();
        } else {
            Toast.makeText(this, "Có lỗi xảy ra khi tạo đơn hàng, vui lòng thử lại!", Toast.LENGTH_SHORT).show();
        }
    }
}
