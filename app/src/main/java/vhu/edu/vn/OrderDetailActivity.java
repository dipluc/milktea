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
import vhu.edu.vn.utils.LocaleHelper;
import vhu.edu.vn.utils.MoneyFormatter;
import vhu.edu.vn.utils.SessionManager;
import vhu.edu.vn.utils.UIUtils;

public class OrderDetailActivity extends vhu.edu.vn.ui.common.BaseActivity {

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
    private TextView tvPaymentMethod;
    private TextView tvPaymentStatusBadge;
    private TextView tvPaymentNote;
    private Button btnExportInvoice;
    private ListView lvDetailItems;
    private TextView tvSubtotalLabel;
    private TextView tvSubtotal;
    private View layoutDetailDiscount;
    private TextView tvDetailDiscountLabel;
    private TextView tvDetailDiscount;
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

    private SessionManager sessionManager;

    private Button btnPayment;
    private Order currentOrder;
    private long orderId = -1;
    private final List<OrderItem> orderItemList = new ArrayList<>();
    private OrderItemAdapter orderItemAdapter;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        if(!requireLogin()) return;
        vhu.edu.vn.databinding.ActivityOrderDetailBinding binding = vhu.edu.vn.databinding.ActivityOrderDetailBinding.inflate(getLayoutInflater());
        setContentView(binding.getRoot());

        sessionManager = new SessionManager(this);
        sessionManager.applyTheme();

        orderId = getIntent().getLongExtra("order_id", -1);

        initViews();
        loadOrderDetail();
        setupListeners();
        watch("orderWrite",true,(Boolean ok) -> loadOrderDetail());
    }

    private void initViews() {
        btnPayment=findViewById(R.id.btn_payment_action);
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
        tvPaymentMethod = findViewById(R.id.tv_payment_method);
        tvPaymentStatusBadge = findViewById(R.id.tv_payment_status_badge);
        tvPaymentNote = findViewById(R.id.tv_payment_note);
        btnExportInvoice = findViewById(R.id.btn_export_invoice);
        lvDetailItems = findViewById(R.id.lv_detail_items);
        tvSubtotalLabel = findViewById(R.id.tv_detail_subtotal_label);
        tvSubtotal = findViewById(R.id.tv_detail_subtotal);
        layoutDetailDiscount = findViewById(R.id.layout_detail_discount);
        tvDetailDiscountLabel = findViewById(R.id.tv_detail_discount_label);
        tvDetailDiscount = findViewById(R.id.tv_detail_discount);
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
        if (btnExportInvoice != null) {
            btnExportInvoice.setOnClickListener(v -> shareInvoice());
        }
        if (btnBackToMenu != null) {
            boolean isAdmin = sessionManager.isAdmin();
            if (isAdmin) {
                btnBackToMenu.setText(R.string.order_detail_back_admin);
            }
            btnBackToMenu.setOnClickListener(v -> {
                Class<?> target = sessionManager.isAdmin() ? ManageDrinkActivity.class : MainActivity.class;
                android.content.Intent intent = new android.content.Intent(this, target);
                intent.setFlags(android.content.Intent.FLAG_ACTIVITY_CLEAR_TOP | android.content.Intent.FLAG_ACTIVITY_SINGLE_TOP);
                startActivity(intent);
                finish();
            });
        }
    }

    private void loadOrderDetail() {
        long id=orderId, userId=sessionManager.getUserId();
        load("order", repo -> {
            Order order=repo.orders.getOrderById(id);
            vhu.edu.vn.models.User user=repo.users.getUserById(userId);
            if(order==null || user==null || (user.getRole()!=1 && order.getUserId()!=userId)) return null;
            return order;
        }, this::renderOrder);
    }
    private void renderOrder(Order order) {
        if(order==null) { message(getString(R.string.order_detail_not_found)); finish(); return; }
        currentOrder=order;
        boolean admin=sessionManager.isAdmin();
        boolean ended=order.getStatus()==Order.STATUS_COMPLETED || order.getStatus()==Order.STATUS_CANCELLED;
        boolean delivery=Order.DELIVERY.equals(order.getDeliveryMethod());
        tvOrderCodeDate.setText(order.getOrderCode()+" · "+order.getCreatedAt());
        tvAdminBadge.setVisibility(admin?View.VISIBLE:View.GONE);
        String statusText = LocaleHelper.orderStatusText(this, order);
        tvStatusBadge.setText(statusText); tvStatusTitle.setText(statusText);
        tvStatusDesc.setText(ended ? LocaleHelper.paymentStatusText(this, order)
                : getString(delivery ? R.string.order_detail_status_delivering_desc : R.string.order_detail_status_pickup_desc) + " · " + order.getPickupTime());
        imgStatusIcon.setImageResource(order.getStatus()==Order.STATUS_CANCELLED?R.drawable.ic_circle_x:order.getStatus()==Order.STATUS_COMPLETED?R.drawable.ic_check:R.drawable.ic_clock_3);
        ImageView[] icons={imgStep1Icon,imgStep2Icon,imgStep3Icon,imgStep4Icon};
        TextView[] titles={tvStep1Title,tvStep2Title,tvStep3Title,tvStep4Title};
        TextView[] times={tvStep1Time,tvStep2Time,tvStep3Time,tvStep4Time};
        String[] labels={
                getString(R.string.order_detail_step1_title),
                getString(R.string.order_detail_step2_title),
                getString(delivery ? R.string.order_detail_step3_delivering : R.string.order_detail_step3_pickup),
                getString(R.string.order_detail_step4_title)
        };
        java.text.DateFormat format=new java.text.SimpleDateFormat("dd/MM HH:mm",java.util.Locale.getDefault());
        for(int i=0;i<4;i++) {
            titles[i].setText(labels[i]);
            Long time=order.getStatusTimes().get(i);
            times[i].setText(time==null?getString(R.string.order_detail_no_timestamp):format.format(new java.util.Date(time)));
            setStepStyle(icons[i],titles[i],times[i],false,time!=null);
        }
        if(order.getStatus()==Order.STATUS_CANCELLED) {
            tvStep4Title.setText(R.string.order_detail_cancelled_title);
            Long time=order.getStatusTimes().get(Order.STATUS_CANCELLED);
            tvStep4Time.setText(time==null?getString(R.string.order_detail_no_timestamp):format.format(new java.util.Date(time)));
            setStepStyle(imgStep4Icon,tvStep4Title,tvStep4Time,true,true);
        }
        tvReceiverInfo.setText(order.getReceiverName()+" · "+order.getPhone());
        tvAddressInfo.setText(order.getAddress());
        tvPickupTimeInfo.setText(getString(delivery ? R.string.order_detail_pickup_delivery_label : R.string.order_detail_pickup_store_label)+"\n"+order.getPickupTime());
        tvPaymentMethod.setText(LocaleHelper.paymentMethodText(this, order.getPaymentMethod()));
        tvPaymentStatusBadge.setText(LocaleHelper.paymentStatusText(this, order));
        boolean paid=Order.PAID.equals(order.getPaymentStatus());
        int badgeColor,badgeBg;
        switch(order.getPaymentStatus()) {
            case Order.PAID: badgeColor=Color.parseColor("#FF0D9488"); badgeBg=Color.parseColor("#FFE1F5F2"); break;
            case Order.REPORTED: badgeColor=Color.parseColor("#FFB8860B"); badgeBg=Color.parseColor("#FFFBF0DD"); break;
            case Order.REFUNDED: badgeColor=Color.parseColor("#FFB84053"); badgeBg=Color.parseColor("#FFFFF0F2"); break;
            default: badgeColor=Color.parseColor("#FF667B84"); badgeBg=Color.parseColor("#FFF2F3F5");
        }
        tvPaymentStatusBadge.setTextColor(badgeColor);
        tvPaymentStatusBadge.getBackground().setTint(badgeBg);
        tvPaymentNote.setVisibility(View.GONE);
        btnExportInvoice.setVisibility(paid?View.VISIBLE:View.GONE);
        orderItemList.clear(); orderItemList.addAll(order.getOrderItems());
        orderItemAdapter.notifyDataSetChanged(); UIUtils.setListViewHeightBasedOnChildren(lvDetailItems);
        int count=0; for(OrderItem item:orderItemList) count+=item.getQuantity();
        int subtotalAmount = order.getTotalAmount() + order.getDiscountAmount();
        tvDetailItemCount.setText(getString(R.string.order_detail_items_count_fmt, count));
        tvSubtotalLabel.setText(getString(R.string.order_detail_subtotal_fmt, count));
        tvSubtotal.setText(MoneyFormatter.format(subtotalAmount));
        if (layoutDetailDiscount != null) {
            if (order.getDiscountAmount() > 0) {
                layoutDetailDiscount.setVisibility(View.VISIBLE);
                String codeSuffix = order.getVoucherCode().isEmpty() ? "" : " (" + order.getVoucherCode() + ")";
                tvDetailDiscountLabel.setText(getString(R.string.order_detail_discount_fmt, codeSuffix));
                tvDetailDiscount.setText("-" + MoneyFormatter.format(order.getDiscountAmount()));
            } else {
                layoutDetailDiscount.setVisibility(View.GONE);
            }
        }
        tvDetailTotal.setText(MoneyFormatter.format(order.getTotalAmount()));
        btnCancelOrder.setVisibility(!admin && order.getStatus()==Order.STATUS_PENDING?View.VISIBLE:View.GONE);
        layoutAdminPanel.setVisibility(admin && !ended?View.VISIBLE:View.GONE);
        tvAdminStatusDesc.setText(R.string.order_detail_admin_status_desc);
        rbStatusPreparing.setEnabled(order.getStatus()==0);
        rbStatusDelivering.setEnabled(order.getStatus()==1);
        rbStatusDelivering.setText(delivery ? R.string.order_status_delivering : R.string.order_status_ready_pickup);
        rbStatusCompleted.setEnabled(order.getStatus()==2);
        rbStatusCancelled.setEnabled(!ended);
        rgAdminStatus.check(order.getStatus()==0?R.id.rb_status_preparing:order.getStatus()==1?R.id.rb_status_delivering:R.id.rb_status_completed);
        boolean canPay=!ended && Order.TRANSFER.equals(order.getPaymentMethod()) &&
            (admin?Order.REPORTED.equals(order.getPaymentStatus()):Order.UNPAID.equals(order.getPaymentStatus()));
        btnPayment.setVisibility(canPay?View.VISIBLE:View.GONE);
        btnPayment.setText(admin ? R.string.order_detail_btn_confirm_paid : R.string.order_detail_btn_i_transferred);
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

    private void shareInvoice() {
        if (currentOrder == null) return;
        java.io.File pdfFile;
        try {
            pdfFile = vhu.edu.vn.utils.InvoicePdfGenerator.generate(this, currentOrder, orderItemList);
        } catch (java.io.IOException e) {
            message(getString(R.string.order_detail_pdf_err));
            return;
        }
        printPdf(pdfFile, getString(R.string.order_detail_invoice_job_fmt, currentOrder.getOrderCode()));
    }

    private void printPdf(java.io.File pdfFile, String jobName) {
        android.print.PrintManager printManager =
                (android.print.PrintManager) getSystemService(android.content.Context.PRINT_SERVICE);
        android.print.PrintDocumentAdapter adapter = new android.print.PrintDocumentAdapter() {
            @Override
            public void onLayout(android.print.PrintAttributes oldAttrs, android.print.PrintAttributes newAttrs,
                                  android.os.CancellationSignal cancellationSignal,
                                  LayoutResultCallback callback, android.os.Bundle extras) {
                if (cancellationSignal.isCanceled()) { callback.onLayoutCancelled(); return; }
                callback.onLayoutFinished(
                        new android.print.PrintDocumentInfo.Builder(jobName)
                                .setContentType(android.print.PrintDocumentInfo.CONTENT_TYPE_DOCUMENT)
                                .build(),
                        true);
            }

            @Override
            public void onWrite(android.print.PageRange[] pages, android.os.ParcelFileDescriptor destination,
                                 android.os.CancellationSignal cancellationSignal, WriteResultCallback callback) {
                try (java.io.InputStream in = new java.io.FileInputStream(pdfFile);
                     java.io.OutputStream out = new java.io.FileOutputStream(destination.getFileDescriptor())) {
                    byte[] buf = new byte[4096];
                    int len;
                    while ((len = in.read(buf)) > 0) out.write(buf, 0, len);
                    callback.onWriteFinished(new android.print.PageRange[]{android.print.PageRange.ALL_PAGES});
                } catch (java.io.IOException e) {
                    callback.onWriteFailed(e.getMessage());
                }
            }
        };
        printManager.print(jobName, adapter, null);
    }

    private void setupListeners() {
        btnCancelOrder.setOnClickListener(v -> {
            if(currentOrder==null) return;
            vhu.edu.vn.utils.DialogHelper.showConfirmDialog(this,R.drawable.ic_circle_x,
                getString(R.string.order_detail_cancel_title),
                getString(R.string.order_detail_cancel_msg),
                getString(R.string.order_detail_cancel_yes),
                getString(R.string.cart_keep_btn),true,
                () -> updateStatus(Order.STATUS_CANCELLED));
        });
        btnAdminUpdateStatus.setOnClickListener(v -> {
            int selected=rgAdminStatus.getCheckedRadioButtonId();
            int next=selected==R.id.rb_status_preparing?1:selected==R.id.rb_status_delivering?2:selected==R.id.rb_status_completed?3:4;
            if(next==4) {
                vhu.edu.vn.utils.DialogHelper.showConfirmDialog(this,R.drawable.ic_circle_x,
                    getString(R.string.order_detail_cancel_title),
                    getString(R.string.order_detail_cancel_msg),
                    getString(R.string.order_detail_cancel_yes),
                    getString(R.string.common_back),true,()->updateStatus(next));
            } else updateStatus(next);
        });
        btnPayment.setOnClickListener(v -> {
            if(currentOrder==null) return;
            long id=orderId, actor=sessionManager.getUserId(); boolean confirm=sessionManager.isAdmin();
            vhu.edu.vn.utils.DialogHelper.showConfirmDialog(this,R.drawable.ic_check,
                getString(confirm ? R.string.order_detail_confirm_paid_title : R.string.order_detail_report_transfer_title),
                getString(confirm ? R.string.order_detail_confirm_paid_msg : R.string.order_detail_report_transfer_msg),
                getString(R.string.common_confirm),
                getString(R.string.common_back),false,
                () -> action("orderWrite",btnPayment,repo -> repo.orders.updatePayment(id,actor,confirm),ok -> {
                    if(!ok) message(getString(R.string.order_detail_status_changed_err)); loadOrderDetail();
                }));
        });
    }
    private void updateStatus(int next) {
        long id=orderId, actor=sessionManager.getUserId();
        action("orderWrite",btnAdminUpdateStatus,repo -> repo.orders.updateOrderStatus(id,next,actor),ok -> {
            if(!ok) message(getString(R.string.order_detail_transition_err)); loadOrderDetail();
        });
    }
}
