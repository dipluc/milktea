package vhu.edu.vn.utils;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.Paint;
import android.graphics.pdf.PdfDocument;

import java.io.File;
import java.io.FileOutputStream;
import java.io.IOException;
import java.util.List;

import vhu.edu.vn.R;
import vhu.edu.vn.models.Order;
import vhu.edu.vn.models.OrderItem;

/** Tạo file hóa đơn PDF đơn giản (khổ A4) từ một đơn hàng để in hoặc chia sẻ. */
public class InvoicePdfGenerator {

    private static final int PAGE_WIDTH = 595;  // A4 @72dpi
    private static final int PAGE_HEIGHT = 842;
    private static final int MARGIN = 48;

    public static File generate(Context context, Order order, List<OrderItem> items) throws IOException {
        PdfDocument document = new PdfDocument();
        PdfDocument.PageInfo pageInfo = new PdfDocument.PageInfo.Builder(PAGE_WIDTH, PAGE_HEIGHT, 1).create();
        PdfDocument.Page page = document.startPage(pageInfo);
        Canvas canvas = page.getCanvas();

        Paint title = new Paint();
        title.setColor(Color.parseColor("#FF182F38"));
        title.setTextSize(22f);
        title.setFakeBoldText(true);

        Paint subtitle = new Paint();
        subtitle.setColor(Color.parseColor("#FF667B84"));
        subtitle.setTextSize(11f);

        Paint label = new Paint();
        label.setColor(Color.parseColor("#FF667B84"));
        label.setTextSize(11f);

        Paint value = new Paint();
        value.setColor(Color.parseColor("#FF182F38"));
        value.setTextSize(11f);

        Paint bold = new Paint();
        bold.setColor(Color.parseColor("#FF182F38"));
        bold.setTextSize(13f);
        bold.setFakeBoldText(true);

        Paint accent = new Paint();
        accent.setColor(Color.parseColor("#FF087F90"));
        accent.setTextSize(16f);
        accent.setFakeBoldText(true);

        Paint line = new Paint();
        line.setColor(Color.parseColor("#FFE0E9ED"));
        line.setStrokeWidth(1f);

        int y = MARGIN;
        canvas.drawText(context.getString(R.string.invoice_brand_upper), MARGIN, y, title);
        y += 18;
        canvas.drawText(context.getString(R.string.invoice_store_address), MARGIN, y, subtitle);
        y += 30;

        canvas.drawText(context.getString(R.string.invoice_heading), MARGIN, y, bold);
        y += 20;
        canvas.drawText(order.getOrderCode() + "  ·  " + order.getCreatedAt(), MARGIN, y, label);
        y += 24;
        canvas.drawLine(MARGIN, y, PAGE_WIDTH - MARGIN, y, line);
        y += 24;

        canvas.drawText(context.getString(R.string.invoice_customer_fmt, order.getReceiverName(), order.getPhone()), MARGIN, y, value);
        y += 16;
        canvas.drawText(context.getString(R.string.invoice_address_fmt, nullToDash(order.getAddress())), MARGIN, y, value);
        y += 16;
        canvas.drawText(context.getString(R.string.invoice_pickup_fmt, order.getPickupTime()), MARGIN, y, value);
        y += 16;
        canvas.drawText(context.getString(R.string.invoice_payment_fmt,
                LocaleHelper.paymentMethodText(context, order.getPaymentMethod()),
                LocaleHelper.paymentStatusText(context, order)), MARGIN, y, value);
        y += 24;
        canvas.drawLine(MARGIN, y, PAGE_WIDTH - MARGIN, y, line);
        y += 20;

        canvas.drawText(context.getString(R.string.invoice_col_item), MARGIN, y, bold);
        canvas.drawText(context.getString(R.string.invoice_col_qty), PAGE_WIDTH - MARGIN - 160, y, bold);
        canvas.drawText(context.getString(R.string.invoice_col_amount), PAGE_WIDTH - MARGIN - 100, y, bold);
        y += 14;
        canvas.drawLine(MARGIN, y, PAGE_WIDTH - MARGIN, y, line);
        y += 18;

        for (OrderItem item : items) {
            canvas.drawText(LocaleHelper.translateDrinkName(context, item.getDrinkName()), MARGIN, y, value);
            canvas.drawText("x" + item.getQuantity(), PAGE_WIDTH - MARGIN - 160, y, value);
            canvas.drawText(MoneyFormatter.format(item.getUnitPrice() * item.getQuantity()), PAGE_WIDTH - MARGIN - 100, y, value);
            y += 16;
            String optionLine = item.getOptionsSummary(context);
            if (optionLine != null && !optionLine.isEmpty()) {
                canvas.drawText(optionLine, MARGIN, y, subtitle);
                y += 16;
            }
        }

        y += 8;
        canvas.drawLine(MARGIN, y, PAGE_WIDTH - MARGIN, y, line);
        y += 22;

        if (order.getDiscountAmount() > 0) {
            String codePart = order.getVoucherCode().isEmpty() ? "" : " (" + order.getVoucherCode() + ")";
            canvas.drawText(context.getString(R.string.invoice_subtotal), MARGIN, y, value);
            canvas.drawText(MoneyFormatter.format(order.getTotalAmount() + order.getDiscountAmount()), PAGE_WIDTH - MARGIN - 110, y, value);
            y += 18;
            canvas.drawText(context.getString(R.string.invoice_discount_fmt, codePart), MARGIN, y, value);
            canvas.drawText("-" + MoneyFormatter.format(order.getDiscountAmount()), PAGE_WIDTH - MARGIN - 110, y, value);
            y += 20;
        }

        canvas.drawText(context.getString(R.string.invoice_total), MARGIN, y, bold);
        canvas.drawText(MoneyFormatter.format(order.getTotalAmount()), PAGE_WIDTH - MARGIN - 110, y, accent);
        y += 40;

        canvas.drawText(context.getString(R.string.invoice_thanks), MARGIN, y, subtitle);

        document.finishPage(page);

        File dir = new File(context.getCacheDir(), "invoices");
        if (!dir.exists()) dir.mkdirs();
        File file = new File(dir, "hoa-don-" + order.getOrderCode().replace("#", "") + ".pdf");
        try (FileOutputStream out = new FileOutputStream(file)) {
            document.writeTo(out);
        } finally {
            document.close();
        }
        return file;
    }

    private static String nullToDash(String s) {
        return s == null || s.trim().isEmpty() ? "—" : s;
    }
}
