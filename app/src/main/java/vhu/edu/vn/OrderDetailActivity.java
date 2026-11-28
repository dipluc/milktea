package vhu.edu.vn;

import android.graphics.Color;
import android.os.Bundle;
import android.view.View;
import android.widget.Button;
import android.widget.ImageView;
import android.widget.ListView;
import android.widget.RadioButton;
import android.widget.RadioGroup;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.app.AppCompatActivity;

import java.util.ArrayList;
import java.util.List;

import vhu.edu.vn.adapters.OrderItemAdapter;
import vhu.edu.vn.dao.OrderDAO;
import vhu.edu.vn.models.Order;
import vhu.edu.vn.models.OrderItem;
import vhu.edu.vn.utils.MoneyFormatter;
import vhu.edu.vn.utils.SessionManager;
import vhu.edu.vn.utils.UIUtils;

public class OrderDetailActivity extends AppCompatActivity {

    private ImageView btnBack;
    private TextView tvOrderCodeDate;
    private TextView tvAdminBadge;
    private TextView tvStatusBadge;
    private TextView tvStatusTitle;
    private TextView tvStatusDesc;
    private ImageView imgStatusIcon;

    private ImageView imgStep1Icon;
    private TextView tvStep1Title;
    private TextView tvStep1Time;
    private ImageView imgStep2Icon;
    private TextView tvStep2Title;
    private TextView tvStep2Time;
    private ImageView imgStep3Icon;
    private TextView tvStep3Title;
    private TextView tvStep3Time;
    private ImageView imgStep4Icon;
    private TextView tvStep4Title;
    private TextView tvStep4Time;

    private TextView tvDetailItemCount;
    private TextView tvReceiverInfo;
    private TextView tvAddressInfo;
    private TextView tvPickupTimeInfo;
    private TextView tvPaymentInfo;
    private ListView lvDetailItems;
    private TextView tvSubtotalLabel;
    private TextView tvSubtotal;
    private TextView tvDetailTotal;

    private Button btnBackToMenu;
    private Button btnCancelOrder;
    private View layoutAdminPanel;
    private TextView tvAdminStatusDesc;
    private RadioGroup rgAdminStatus;
    private RadioButton rbStatusPreparing;
    private RadioButton rbStatusDelivering;
    private RadioButton rbStatusCompleted;
    private RadioButton rbStatusCancelled;
    private Button btnAdminUpdateStatus;

    private OrderDAO orderDAO;
    private SessionManager sessionManager;

    private Order currentOrder;
    private long orderId = -1;
    private final List<OrderItem> orderItemList = new ArrayList<>();
    private OrderItemAdapter orderItemAdapter;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_order_detail);

        sessionManager = new SessionManager(this);
        sessionManager.applyTheme();
        orderDAO = new OrderDAO(this);

        orderId = getIntent().getLongExtra("order_id", -1);

        initViews();
        loadOrderDetail();
        setupListeners();
    }

    private void initViews() {
        btnBack = findViewById(R.id.arrow_left);
        tvOrderCodeDate = findViewById(R.id.tv_detail_order_code_date);
        tvAdminBadge = findViewById(R.id.tv_admin_badge);
        tvStatusBadge = findViewById(R.id.tv_status_badge);
        tvStatusTitle = findViewById(R.id.tv_status_title);
        tvStatusDesc = findViewById(R.id.tv_status_desc);
        imgStatusIcon = findViewById(R.id.img_status_icon);

        imgStep1Icon = findViewById(R.id.img_step1_icon);
        tvStep1Title = findViewById(R.id.tv_step1_title);
        tvStep1Time = findViewById(R.id.tv_step1_time);
        imgStep2Icon = findViewById(R.id.img_step2_icon);
        tvStep2Title = findViewById(R.id.tv_step2_title);
        tvStep2Time = findViewById(R.id.tv_step2_time);
        imgStep3Icon = findViewById(R.id.img_step3_icon);
        tvStep3Title = findViewById(R.id.tv_step3_title);
        tvStep3Time = findViewById(R.id.tv_step3_time);
        imgStep4Icon = findViewById(R.id.img_step4_icon);
        tvStep4Title = findViewById(R.id.tv_step4_title);
        tvStep4Time = findViewById(R.id.tv_step4_time);

        tvDetailItemCount = findViewById(R.id.tv_detail_item_count);
        tvReceiverInfo = findViewById(R.id.tv_receiver_info);
        tvAddressInfo = findViewById(R.id.tv_address_info);
        tvPickupTimeInfo = findViewById(R.id.tv_pickup_time_info);
        tvPaymentInfo = findViewById(R.id.tv_payment_info);
        lvDetailItems = findViewById(R.id.lv_detail_items);
        tvSubtotalLabel = findViewById(R.id.tv_detail_subtotal_label);
        tvSubtotal = findViewById(R.id.tv_detail_subtotal);
        tvDetailTotal = findViewById(R.id.tv_detail_total);

        btnBackToMenu = findViewById(R.id.btn_back_to_menu);
        btnCancelOrder = findViewById(R.id.btn_cancel_order);
        layoutAdminPanel = findViewById(R.id.layout_admin_panel);
        tvAdminStatusDesc = findViewById(R.id.tv_admin_status_desc);
        rgAdminStatus = findViewById(R.id.rg_admin_status);
        rbStatusPreparing = findViewById(R.id.rb_status_preparing);
        rbStatusDelivering = findViewById(R.id.rb_status_delivering);
        rbStatusCompleted = findViewById(R.id.rb_status_completed);
        rbStatusCancelled = findViewById(R.id.rb_status_cancelled);
        btnAdminUpdateStatus = findViewById(R.id.btn_admin_update_status);

        orderItemAdapter = new OrderItemAdapter(this, orderItemList);
        lvDetailItems.setAdapter(orderItemAdapter);

        btnBack.setOnClickListener(v -> finish());
        if (btnBackToMenu != null) {
            btnBackToMenu.setOnClickListener(v -> finish());
        }
    }

    private void loadOrderDetail() {
        if (orderId <= 0) {
            Toast.makeText(this, "Không tìm thấy thông tin đơn hàng", Toast.LENGTH_SHORT).show();
            finish();
            return;
        }

        currentOrder = orderDAO.getOrderById(orderId);
        if (currentOrder == null) {
            Toast.makeText(this, "Đơn hàng không tồn tại", Toast.LENGTH_SHORT).show();
            finish();
            return;
        }

        if (tvOrderCodeDate != null) {
            tvOrderCodeDate.setText(currentOrder.getOrderCode() + " · " + currentOrder.getCreatedAt());
        }

        if (tvAdminBadge != null) {
            tvAdminBadge.setVisibility(sessionManager.isAdmin() ? View.VISIBLE : View.GONE);
        }

        tvStatusBadge.setText(currentOrder.getStatusText());

        // Status banner & Stepper timeline matching Image 12 (activity_order_detail · Quản trị.png)
        switch (currentOrder.getStatus()) {
            case Order.STATUS_PENDING:
                tvStatusBadge.setTextColor(Color.parseColor("#FF087F90"));
                if (tvStatusTitle != null) tvStatusTitle.setText("Đơn của bạn đã được lưu");
                tvStatusDesc.setText("Nhận tại quán lúc " + currentOrder.getPickupTime() + ". Thanh toán tiền mặt khi nhận món.");
                if (imgStatusIcon != null) {
                    imgStatusIcon.setImageResource(R.drawable.ic_clock_3);
                    imgStatusIcon.setColorFilter(Color.parseColor("#FF087F90"));
                }

                // Stepper states: Step 1 Active, Steps 2,3,4 Inactive
                setStepStyle(imgStep1Icon, tvStep1Title, tvStep1Time, false, true);
                setStepStyle(imgStep2Icon, tvStep2Title, tvStep2Time, false, false);
                setStepStyle(imgStep3Icon, tvStep3Title, tvStep3Time, false, false);
                setStepStyle(imgStep4Icon, tvStep4Title, tvStep4Time, false, false);
                break;

            case Order.STATUS_PREPARING:
                tvStatusBadge.setTextColor(Color.parseColor("#FFE65100"));
                if (tvStatusTitle != null) tvStatusTitle.setText("Quán đang chuẩn bị món");
                tvStatusDesc.setText("Barista đang pha chế những ly trà thơm ngon cho bạn.");
                if (imgStatusIcon != null) {
                    imgStatusIcon.setImageResource(R.drawable.ic_coffee);
                    imgStatusIcon.setColorFilter(Color.parseColor("#FFE65100"));
                }

                setStepStyle(imgStep1Icon, tvStep1Title, tvStep1Time, false, true);
                setStepStyle(imgStep2Icon, tvStep2Title, tvStep2Time, false, true);
                setStepStyle(imgStep3Icon, tvStep3Title, tvStep3Time, false, false);
                setStepStyle(imgStep4Icon, tvStep4Title, tvStep4Time, false, false);
                break;

            case Order.STATUS_DELIVERING:
                tvStatusBadge.setTextColor(Color.parseColor("#FF5E35B1"));
                if (tvStatusTitle != null) tvStatusTitle.setText("Đơn hàng sẵn sàng");
                tvStatusDesc.setText("Đơn hàng đã chuẩn bị xong, sẵn sàng nhận món tại quầy.");
                if (imgStatusIcon != null) {
                    imgStatusIcon.setImageResource(R.drawable.ic_check);
                    imgStatusIcon.setColorFilter(Color.parseColor("#FF5E35B1"));
                }

                setStepStyle(imgStep1Icon, tvStep1Title, tvStep1Time, false, true);
                setStepStyle(imgStep2Icon, tvStep2Title, tvStep2Time, false, true);
                setStepStyle(imgStep3Icon, tvStep3Title, tvStep3Time, false, true);
                setStepStyle(imgStep4Icon, tvStep4Title, tvStep4Time, false, false);
                break;

            case Order.STATUS_COMPLETED:
                tvStatusBadge.setTextColor(Color.parseColor("#FF2E7D32"));
                if (tvStatusTitle != null) tvStatusTitle.setText("Đơn hàng đã hoàn thành");
                tvStatusDesc.setText("Đã nhận món & thanh toán. Cảm ơn bạn đã lựa chọn Trà Chưa!");
                if (imgStatusIcon != null) {
                    imgStatusIcon.setImageResource(R.drawable.ic_check);
                    imgStatusIcon.setColorFilter(Color.parseColor("#FF2E7D32"));
                }

                setStepStyle(imgStep1Icon, tvStep1Title, tvStep1Time, false, true);
                setStepStyle(imgStep2Icon, tvStep2Title, tvStep2Time, false, true);
                setStepStyle(imgStep3Icon, tvStep3Title, tvStep3Time, false, true);
                setStepStyle(imgStep4Icon, tvStep4Title, tvStep4Time, false, true);
                break;

            case Order.STATUS_CANCELLED:
                tvStatusBadge.setTextColor(Color.parseColor("#FFB84053"));
                if (tvStatusTitle != null) tvStatusTitle.setText("Hẹn bạn một ly lần sau");
                tvStatusDesc.setText("Bạn đã hủy lúc " + extractTimeOnly(currentOrder.getCreatedAt()) + ", trước khi quán xác nhận. Chưa phát sinh thanh toán.");
                if (imgStatusIcon != null) {
                    imgStatusIcon.setImageResource(R.drawable.ic_circle_x);
                    imgStatusIcon.setColorFilter(Color.parseColor("#FFB84053"));
                }

                setStepStyle(imgStep1Icon, tvStep1Title, tvStep1Time, false, true);
                setStepStyle(imgStep2Icon, tvStep2Title, tvStep2Time, true, true);
                if (tvStep2Title != null) tvStep2Title.setText("Đã hủy");
                if (tvStep2Time != null) tvStep2Time.setText(extractTimeOnly(currentOrder.getCreatedAt()) + " · Khách hàng yêu cầu");
                setStepStyle(imgStep3Icon, tvStep3Title, tvStep3Time, false, false);
                setStepStyle(imgStep4Icon, tvStep4Title, tvStep4Time, false, false);
                break;
        }

        if (tvStep1Time != null && currentOrder.getStatus() != Order.STATUS_CANCELLED) {
            tvStep1Time.setText(extractTimeOnly(currentOrder.getCreatedAt()) + " · Đơn đã được ghi nhận");
        }

        tvReceiverInfo.setText(currentOrder.getReceiverName() + " · " + currentOrder.getPhone());
        tvAddressInfo.setText("Địa chỉ liên hệ: " + currentOrder.getAddress());
        tvPickupTimeInfo.setText("Nhận tại Trà Chưa · 120 Nguyễn Trãi\n" + currentOrder.getPickupTime());
        tvPaymentInfo.setText(currentOrder.getPaymentMethod());

        // Bind items
        orderItemList.clear();
        int totalCups = 0;
        int calculatedItemsTotal = 0;
        if (currentOrder.getOrderItems() != null) {
            orderItemList.addAll(currentOrder.getOrderItems());
            for (OrderItem item : currentOrder.getOrderItems()) {
                totalCups += item.getQuantity();
                calculatedItemsTotal += item.getLineTotal();
            }
        }
        orderItemAdapter.notifyDataSetChanged();
        UIUtils.setListViewHeightBasedOnChildren(lvDetailItems);

        int finalOrderTotal = (calculatedItemsTotal > 0) ? calculatedItemsTotal : currentOrder.getTotalAmount();

        tvDetailTotal.setText(MoneyFormatter.format(finalOrderTotal));

        if (tvDetailItemCount != null) {
            tvDetailItemCount.setText(totalCups + " ly");
        }

        if (tvSubtotalLabel != null) {
            tvSubtotalLabel.setText("Tiền món · " + totalCups + " ly");
        }
        if (tvSubtotal != null) {
            tvSubtotal.setText(MoneyFormatter.format(finalOrderTotal));
        }

        // Cancel order button visibility: only for customer when status is PENDING
        if (!sessionManager.isAdmin() && currentOrder.getStatus() == Order.STATUS_PENDING) {
            btnCancelOrder.setVisibility(View.VISIBLE);
        } else {
            btnCancelOrder.setVisibility(View.GONE);
        }

        // Admin panel visibility & radio state setup
        if (sessionManager.isAdmin()) {
            layoutAdminPanel.setVisibility(View.VISIBLE);
            if (tvAdminStatusDesc != null) {
                tvAdminStatusDesc.setText("Hiện tại: " + currentOrder.getStatusText() + ". Chọn bước tiếp theo cho đơn.");
            }

            if (rgAdminStatus != null) {
                switch (currentOrder.getStatus()) {
                    case Order.STATUS_PENDING:
                        if (rbStatusPreparing != null) rbStatusPreparing.setChecked(true);
                        break;
                    case Order.STATUS_PREPARING:
                        if (rbStatusDelivering != null) rbStatusDelivering.setChecked(true);
                        break;
                    case Order.STATUS_DELIVERING:
                        if (rbStatusCompleted != null) rbStatusCompleted.setChecked(true);
                        break;
                    case Order.STATUS_COMPLETED:
                        if (rbStatusCompleted != null) rbStatusCompleted.setChecked(true);
                        break;
                    case Order.STATUS_CANCELLED:
                        if (rbStatusCancelled != null) rbStatusCancelled.setChecked(true);
                        break;
                }
            }
        } else {
            layoutAdminPanel.setVisibility(View.GONE);
        }
    }

    private void setStepStyle(ImageView icon, TextView title, TextView time, boolean isCancelled, boolean isActive) {
        if (icon == null || title == null || time == null) return;
        if (isCancelled) {
            icon.setImageResource(R.drawable.ic_circle_x_filled);
            icon.clearColorFilter();
            title.setTextColor(Color.parseColor("#FF182F38"));
            time.setTextColor(Color.parseColor("#FF667B84"));
        } else if (isActive) {
            icon.setImageResource(R.drawable.ic_circle_check_filled);
            icon.clearColorFilter();
            title.setTextColor(Color.parseColor("#FF182F38"));
            time.setTextColor(Color.parseColor("#FF667B84"));
        } else {
            icon.setImageResource(R.drawable.ic_circle_gray_hollow);
            icon.clearColorFilter();
            title.setTextColor(Color.parseColor("#FF667B84"));
            time.setTextColor(Color.parseColor("#FFACC0CA"));
        }
    }

    private String extractTimeOnly(String fullDateTime) {
        if (fullDateTime == null || fullDateTime.isEmpty()) return "09:41";
        if (fullDateTime.contains(" ")) {
            String[] parts = fullDateTime.split(" ");
            return parts[parts.length - 1];
        }
        return fullDateTime;
    }

    private void setupListeners() {
        btnCancelOrder.setOnClickListener(v -> {
            vhu.edu.vn.utils.DialogHelper.showConfirmDialog(
                    this,
                    R.drawable.ic_circle_x,
                    "Xác nhận hủy đơn?",
                    "Bạn có chắc chắn muốn hủy đơn hàng " + currentOrder.getOrderCode() + "?",
                    "Hủy đơn",
                    "Giữ lại",
                    true,
                    () -> {
                        boolean cancelled = orderDAO.cancelOrder(currentOrder.getId(), sessionManager.getUserId());
                        if (cancelled) {
                            Toast.makeText(this, "Đã hủy đơn hàng thành công", Toast.LENGTH_SHORT).show();
                            loadOrderDetail();
                        } else {
                            Toast.makeText(this, "Không thể hủy đơn hàng này!", Toast.LENGTH_SHORT).show();
                        }
                    }
            );
        });

        btnAdminUpdateStatus.setOnClickListener(v -> {
            int newStatus = currentOrder.getStatus();
            int checkedId = rgAdminStatus.getCheckedRadioButtonId();

            if (checkedId == R.id.rb_status_preparing) {
                newStatus = Order.STATUS_PREPARING;
            } else if (checkedId == R.id.rb_status_delivering) {
                newStatus = Order.STATUS_DELIVERING;
            } else if (checkedId == R.id.rb_status_completed) {
                newStatus = Order.STATUS_COMPLETED;
            } else if (checkedId == R.id.rb_status_cancelled) {
                newStatus = Order.STATUS_CANCELLED;
            }

            boolean updated = orderDAO.updateOrderStatus(currentOrder.getId(), newStatus);
            if (updated) {
                Toast.makeText(this, "Đã cập nhật trạng thái đơn thành công!", Toast.LENGTH_SHORT).show();
                loadOrderDetail();
            } else {
                Toast.makeText(this, "Cập nhật thất bại, vui lòng thử lại!", Toast.LENGTH_SHORT).show();
            }
        });
    }
}
