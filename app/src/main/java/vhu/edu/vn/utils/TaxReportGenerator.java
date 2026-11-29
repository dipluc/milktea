package vhu.edu.vn.utils;

import android.content.ContentResolver;
import android.content.ContentValues;
import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.Paint;
import android.graphics.pdf.PdfDocument;
import android.net.Uri;
import android.os.Environment;
import android.provider.MediaStore;

import java.io.File;
import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.io.IOException;
import java.io.OutputStream;
import java.nio.charset.StandardCharsets;
import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.Locale;

import vhu.edu.vn.domain.TaxReportCalculator.TaxOrderLine;
import vhu.edu.vn.domain.TaxReportCalculator.TaxReportSummary;
import vhu.edu.vn.models.Order;

/**
 * Xuất báo cáo doanh thu phục vụ kê khai thuế (PDF khổ A4 nhiều trang & CSV chuẩn Excel UTF-8).
 */
public final class TaxReportGenerator {

    private static final int PAGE_WIDTH = 595;
    private static final int PAGE_HEIGHT = 842;
    private static final int MARGIN = 38;
    private static final int CONTENT_WIDTH = PAGE_WIDTH - MARGIN * 2;

    public static final class ExportResult {
        public final File cacheFile;
        public final boolean savedToDownloads;
        public final String displayFileName;

        public ExportResult(File cacheFile, boolean savedToDownloads, String displayFileName) {
            this.cacheFile = cacheFile;
            this.savedToDownloads = savedToDownloads;
            this.displayFileName = displayFileName;
        }
    }

    private TaxReportGenerator() {}

    public static ExportResult generatePdf(Context context,
                                           TaxReportSummary summary,
                                           String businessName,
                                           String taxCode,
                                           String preparedBy) throws IOException {
        PdfDocument document = new PdfDocument();

        Paint titlePaint = new Paint(Paint.ANTI_ALIAS_FLAG);
        titlePaint.setColor(Color.parseColor("#FF182F38"));
        titlePaint.setTextSize(16f);
        titlePaint.setFakeBoldText(true);

        Paint subPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
        subPaint.setColor(Color.parseColor("#FF667B84"));
        subPaint.setTextSize(9.5f);

        Paint sectionPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
        sectionPaint.setColor(Color.parseColor("#FF087F90"));
        sectionPaint.setTextSize(10.5f);
        sectionPaint.setFakeBoldText(true);

        Paint textPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
        textPaint.setColor(Color.parseColor("#FF182F38"));
        textPaint.setTextSize(9.5f);

        Paint boldPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
        boldPaint.setColor(Color.parseColor("#FF182F38"));
        boldPaint.setTextSize(9.5f);
        boldPaint.setFakeBoldText(true);

        Paint smallPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
        smallPaint.setColor(Color.parseColor("#FF182F38"));
        smallPaint.setTextSize(8.2f);

        Paint smallBoldPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
        smallBoldPaint.setColor(Color.parseColor("#FF182F38"));
        smallBoldPaint.setTextSize(8.2f);
        smallBoldPaint.setFakeBoldText(true);

        Paint rightSmallPaint = new Paint(smallPaint);
        rightSmallPaint.setTextAlign(Paint.Align.RIGHT);

        Paint rightSmallBoldPaint = new Paint(smallBoldPaint);
        rightSmallBoldPaint.setTextAlign(Paint.Align.RIGHT);

        Paint rightBoldPaint = new Paint(boldPaint);
        rightBoldPaint.setTextAlign(Paint.Align.RIGHT);

        Paint accentRightPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
        accentRightPaint.setColor(Color.parseColor("#FF087F90"));
        accentRightPaint.setTextSize(11f);
        accentRightPaint.setFakeBoldText(true);
        accentRightPaint.setTextAlign(Paint.Align.RIGHT);

        Paint linePaint = new Paint();
        linePaint.setColor(Color.parseColor("#FFDCE6EA"));
        linePaint.setStrokeWidth(1f);

        Paint boxFillPaint = new Paint();
        boxFillPaint.setColor(Color.parseColor("#FFF4F9FB"));
        boxFillPaint.setStyle(Paint.Style.FILL);

        Paint headerFillPaint = new Paint();
        headerFillPaint.setColor(Color.parseColor("#FFE7F4F6"));
        headerFillPaint.setStyle(Paint.Style.FILL);

        int pageNumber = 1;
        PdfDocument.Page page = document.startPage(new PdfDocument.PageInfo.Builder(PAGE_WIDTH, PAGE_HEIGHT, pageNumber).create());
        Canvas canvas = page.getCanvas();
        int y = MARGIN;

        // Business Header
        String biz = safe(businessName, "Hộ kinh doanh Trà Chưa · Nguyễn Trãi");
        String mst = safe(taxCode, "Chưa khai báo");
        String nowStr = new SimpleDateFormat("dd/MM/yyyy HH:mm", Locale.US).format(new Date());

        canvas.drawText(biz.toUpperCase(Locale.ROOT), MARGIN, y, titlePaint);
        y += 15;
        canvas.drawText("Địa chỉ: 120 Nguyễn Trãi, Quận 5, TP. Hồ Chí Minh  ·  Mã số thuế (MST): " + mst, MARGIN, y, subPaint);
        y += 22;
        canvas.drawLine(MARGIN, y, PAGE_WIDTH - MARGIN, y, linePaint);
        y += 18;

        canvas.drawText("BÁO CÁO DOANH THU & KÊ KHAI THUẾ BÁN HÀNG", MARGIN, y, sectionPaint);
        y += 15;
        canvas.drawText("Kỳ báo cáo: " + summary.periodLabel + "   |   Chế độ thuế: " + summary.regime.getDisplayName(), MARGIN, y, textPaint);
        y += 13;
        String scopeText = summary.includePendingOrders
                ? "Phạm vi: Đơn hoàn thành đã thu + Đơn đang xử lý (dự kiến, trừ đơn hủy)"
                : "Phạm vi: Chỉ đơn đã hoàn thành & đã thu tiền (đủ điều kiện kê khai)";
        canvas.drawText(scopeText, MARGIN, y, subPaint);
        y += 13;
        canvas.drawText("Ngày lập: " + nowStr + "   |   Người lập: @" + safe(preparedBy, "admin"), MARGIN, y, subPaint);
        y += 16;

        // Summary Box
        int boxTop = y;
        int boxHeight = summary.regime.isVatInclusive() ? 148 : 162;
        canvas.drawRect(MARGIN, boxTop, PAGE_WIDTH - MARGIN, boxTop + boxHeight, boxFillPaint);
        canvas.drawRect(MARGIN, boxTop, PAGE_WIDTH - MARGIN, boxTop + boxHeight, linePaint);

        int sy = boxTop + 18;
        int labelX = MARGIN + 12;
        int valX = PAGE_WIDTH - MARGIN - 12;

        canvas.drawText("I. TỔNG HỢP DOANH THU & NGHĨA VỤ THUẾ TẠM TÍNH", labelX, sy, sectionPaint);
        sy += 16;
        drawKeyValueRow(canvas, "Số đơn kê khai / Đã thu / Đang xử lý / Đã hủy:",
                summary.declaredOrderCount + " / " + summary.completedPaidCount + " / "
                        + summary.pendingOrderCount + " / " + summary.cancelledOrderCount + " đơn",
                labelX, valX, sy, textPaint, rightSmallBoldPaint);
        sy += 15;
        drawKeyValueRow(canvas, "Tổng doanh thu bán hàng (trước giảm giá):",
                formatMoney(summary.grossRevenue), labelX, valX, sy, textPaint, rightBoldPaint);
        sy += 15;
        drawKeyValueRow(canvas, "Giảm trừ doanh thu (Voucher khuyến mãi):",
                "-" + formatMoney(summary.voucherDiscountTotal), labelX, valX, sy, textPaint, rightBoldPaint);
        sy += 15;
        drawKeyValueRow(canvas, "Doanh thu thuần thực thu (tính thuế):",
                formatMoney(summary.netTaxableRevenue), labelX, valX, sy, boldPaint, accentRightPaint);
        sy += 15;
        drawKeyValueRow(canvas, "Đối soát kênh thu (Tiền mặt COD / Chuyển khoản):",
                formatMoney(summary.cashRevenue) + "  /  " + formatMoney(summary.transferRevenue),
                labelX, valX, sy, subPaint, rightSmallPaint);
        sy += 15;

        if (summary.regime.isVatInclusive()) {
            drawKeyValueRow(canvas, "Doanh thu chưa thuế GTGT:",
                    formatMoney(summary.preTaxRevenue), labelX, valX, sy, textPaint, rightBoldPaint);
            sy += 15;
            drawKeyValueRow(canvas, String.format(Locale.US, "Thuế GTGT (%.0f%%) trong giá bán:",
                    summary.regime.getVatRate() * 100),
                    formatMoney(summary.vatAmount), labelX, valX, sy, boldPaint, rightBoldPaint);
            sy += 15;
        } else {
            drawKeyValueRow(canvas, String.format(Locale.US, "Thuế GTGT (%.1f%%) + Thuế TNCN (%.1f%%):",
                    summary.regime.getVatRate() * 100, summary.regime.getPitRate() * 100),
                    formatMoney(summary.vatAmount) + "  +  " + formatMoney(summary.pitAmount),
                    labelX, valX, sy, textPaint, rightBoldPaint);
            sy += 15;
            drawKeyValueRow(canvas, "Tổng thuế phải nộp dự kiến:",
                    formatMoney(summary.totalTaxAmount), labelX, valX, sy, boldPaint, rightBoldPaint);
            sy += 15;
        }
        drawKeyValueRow(canvas, "Doanh thu còn lại sau thuế:",
                formatMoney(summary.netAfterTaxRevenue), labelX, valX, sy, boldPaint, accentRightPaint);

        y = boxTop + boxHeight + 18;
        if (!summary.includePendingOrders && summary.pendingOrderCount > 0) {
            canvas.drawText("Lưu ý: Có " + summary.pendingOrderCount + " đơn đang xử lý (giá trị "
                    + formatMoney(summary.pendingOrderValue) + ") chưa đưa vào doanh thu kê khai kỳ này.",
                    MARGIN, y, subPaint);
            y += 16;
        }

        // Itemized Ledger Header
        canvas.drawText("II. BẢNG KÊ CHI TIẾT HÓA ĐƠN BÁN HÀNG", MARGIN, y, sectionPaint);
        y += 10;

        y = drawTableHeader(canvas, y, headerFillPaint, linePaint, smallBoldPaint, rightSmallBoldPaint);

        if (summary.lines.isEmpty()) {
            y += 20;
            canvas.drawText("Không có đơn hàng đủ điều kiện kê khai trong kỳ báo cáo này.", MARGIN + 8, y, subPaint);
            y += 20;
        } else {
            int rowNo = 1;
            for (TaxOrderLine line : summary.lines) {
                if (y + 24 > PAGE_HEIGHT - MARGIN - 45) {
                    drawFooter(canvas, pageNumber, subPaint);
                    document.finishPage(page);
                    pageNumber++;
                    page = document.startPage(new PdfDocument.PageInfo.Builder(PAGE_WIDTH, PAGE_HEIGHT, pageNumber).create());
                    canvas = page.getCanvas();
                    y = MARGIN;
                    canvas.drawText("BÁO CÁO DOANH THU & KÊ KHAI THUẾ (tiếp theo)", MARGIN, y, sectionPaint);
                    y += 10;
                    y = drawTableHeader(canvas, y, headerFillPaint, linePaint, smallBoldPaint, rightSmallBoldPaint);
                }

                Order o = line.order;
                int rowTop = y;
                int rowBottom = y + 20;
                int textY = rowTop + 13;

                // Columns: STT(24) | Mã(58) | Ngày(72) | Khách(102) | PTTT(44) | Hàng(56) | Giảm(48) | Thực thu(60) | Thuế(55)
                int x = MARGIN + 4;
                canvas.drawText(String.valueOf(rowNo++), x, textY, smallPaint);
                x += 24;
                canvas.drawText(truncate(o.getOrderCode(), 10), x, textY, smallBoldPaint);
                x += 58;
                canvas.drawText(truncate(o.getCreatedAt(), 16), x, textY, smallPaint);
                x += 78;
                canvas.drawText(truncate(o.getReceiverName(), 16), x, textY, smallPaint);
                x += 96;
                String payShort = Order.TRANSFER.equals(o.getPaymentMethod()) ? "CK" : "TM";
                canvas.drawText(payShort, x, textY, smallPaint);

                canvas.drawText(formatNumber(line.grossAmount), MARGIN + 356, textY, rightSmallPaint);
                canvas.drawText(line.discountAmount > 0 ? ("-" + formatNumber(line.discountAmount)) : "0",
                        MARGIN + 408, textY, rightSmallPaint);
                canvas.drawText(formatNumber(line.netAmount), MARGIN + 466, textY, rightSmallBoldPaint);
                canvas.drawText(formatNumber(line.getTotalTax()), MARGIN + CONTENT_WIDTH - 4, textY, rightSmallPaint);

                canvas.drawLine(MARGIN, rowBottom, PAGE_WIDTH - MARGIN, rowBottom, linePaint);
                y = rowBottom;
            }
        }

        // Signature block if space remains else next page
        if (y + 85 > PAGE_HEIGHT - MARGIN) {
            drawFooter(canvas, pageNumber, subPaint);
            document.finishPage(page);
            pageNumber++;
            page = document.startPage(new PdfDocument.PageInfo.Builder(PAGE_WIDTH, PAGE_HEIGHT, pageNumber).create());
            canvas = page.getCanvas();
            y = MARGIN;
        } else {
            y += 26;
        }

        canvas.drawText("Đơn vị tiền tệ: VNĐ. Số liệu xuất từ hệ thống quản lý bán hàng Trà Chưa.", MARGIN, y, subPaint);
        y += 22;
        canvas.drawText("Người lập biểu", MARGIN + 55, y, boldPaint);
        canvas.drawText("Đại diện cơ sở kinh doanh", PAGE_WIDTH - MARGIN - 165, y, boldPaint);
        y += 14;
        canvas.drawText("(Ký, ghi rõ họ tên)", MARGIN + 52, y, subPaint);
        canvas.drawText("(Ký, đóng dấu nếu có)", PAGE_WIDTH - MARGIN - 155, y, subPaint);

        drawFooter(canvas, pageNumber, subPaint);
        document.finishPage(page);

        File dir = new File(context.getCacheDir(), "reports");
        if (!dir.exists()) dir.mkdirs();
        String fileName = "TraChua_BaoCaoThue_" + fileStamp() + ".pdf";
        File cacheFile = new File(dir, fileName);
        try (FileOutputStream out = new FileOutputStream(cacheFile)) {
            document.writeTo(out);
        } finally {
            document.close();
        }

        boolean saved = copyToPublicDownloads(context, cacheFile, fileName, "application/pdf");
        return new ExportResult(cacheFile, saved, fileName);
    }

    public static ExportResult generateCsv(Context context,
                                           TaxReportSummary summary,
                                           String businessName,
                                           String taxCode,
                                           String preparedBy) throws IOException {
        StringBuilder sb = new StringBuilder();
        String biz = safe(businessName, "Hộ kinh doanh Trà Chưa · Nguyễn Trãi");
        String mst = safe(taxCode, "Chưa khai báo");
        String nowStr = new SimpleDateFormat("dd/MM/yyyy HH:mm", Locale.US).format(new Date());

        sb.append("BAO CAO DOANH THU & KE KHAI THUE\n");
        sb.append("Co so kinh doanh,").append(csvCell(biz)).append('\n');
        sb.append("Ma so thue (MST),").append(csvCell(mst)).append('\n');
        sb.append("Ky bao cao,").append(csvCell(summary.periodLabel)).append('\n');
        sb.append("Che do thue,").append(csvCell(summary.regime.getDisplayName())).append('\n');
        sb.append("Ngay lap,").append(csvCell(nowStr)).append(",Nguoi lap,").append(csvCell("@" + safe(preparedBy, "admin"))).append('\n');
        sb.append('\n');

        sb.append("Chi tieu tong hop,Gia tri (VND)\n");
        sb.append("So don ke khai,").append(summary.declaredOrderCount).append('\n');
        sb.append("So don hoan thanh da thu,").append(summary.completedPaidCount).append('\n');
        sb.append("So don dang xu ly,").append(summary.pendingOrderCount).append('\n');
        sb.append("So don da huy,").append(summary.cancelledOrderCount).append('\n');
        sb.append("Doanh thu gop (truoc giam gia),").append(summary.grossRevenue).append('\n');
        sb.append("Giam tru doanh thu (Voucher),").append(summary.voucherDiscountTotal).append('\n');
        sb.append("Doanh thu thuan tinh thue,").append(summary.netTaxableRevenue).append('\n');
        sb.append("Doanh thu tien mat (COD),").append(summary.cashRevenue).append('\n');
        sb.append("Doanh thu chuyen khoan,").append(summary.transferRevenue).append('\n');
        if (summary.regime.isVatInclusive()) {
            sb.append("Doanh thu chua VAT,").append(summary.preTaxRevenue).append('\n');
        }
        sb.append("Thue GTGT,").append(summary.vatAmount).append('\n');
        sb.append("Thue TNCN,").append(summary.pitAmount).append('\n');
        sb.append("Tong nghia vu thue,").append(summary.totalTaxAmount).append('\n');
        sb.append("Doanh thu sau thue,").append(summary.netAfterTaxRevenue).append('\n');
        sb.append('\n');

        sb.append("STT,MaDonHang,NgayLap,KhachHang,SoDienThoai,HinhThucNhan,PhuongThucTT,TrangThaiDon,TrangThaiTT,MaVoucher,TienHang,GiamGiaVoucher,DoanhThuThuan,ThueGTGT,ThueTNCN,TongThue\n");
        int idx = 1;
        for (TaxOrderLine line : summary.lines) {
            Order o = line.order;
            sb.append(idx++).append(',')
                    .append(csvCell(o.getOrderCode())).append(',')
                    .append(csvCell(o.getCreatedAt())).append(',')
                    .append(csvCell(o.getReceiverName())).append(',')
                    .append(csvCell(o.getPhone())).append(',')
                    .append(csvCell(Order.DELIVERY.equals(o.getDeliveryMethod()) ? "Giao tận nơi" : "Nhận tại quầy")).append(',')
                    .append(csvCell(o.getPaymentMethodText())).append(',')
                    .append(csvCell(o.getStatusText())).append(',')
                    .append(csvCell(o.getPaymentStatusText())).append(',')
                    .append(csvCell(o.getVoucherCode())).append(',')
                    .append(line.grossAmount).append(',')
                    .append(line.discountAmount).append(',')
                    .append(line.netAmount).append(',')
                    .append(line.vatAmount).append(',')
                    .append(line.pitAmount).append(',')
                    .append(line.getTotalTax()).append('\n');
        }
        sb.append("TONG CONG,,,,,,,,,,")
                .append(summary.grossRevenue).append(',')
                .append(summary.voucherDiscountTotal).append(',')
                .append(summary.netTaxableRevenue).append(',')
                .append(summary.vatAmount).append(',')
                .append(summary.pitAmount).append(',')
                .append(summary.totalTaxAmount).append('\n');

        File dir = new File(context.getCacheDir(), "reports");
        if (!dir.exists()) dir.mkdirs();
        String fileName = "TraChua_BaoCaoThue_" + fileStamp() + ".csv";
        File cacheFile = new File(dir, fileName);
        try (FileOutputStream out = new FileOutputStream(cacheFile)) {
            // UTF-8 BOM để mở trực tiếp bằng Excel không lỗi tiếng Việt
            out.write(0xEF);
            out.write(0xBB);
            out.write(0xBF);
            out.write(sb.toString().getBytes(StandardCharsets.UTF_8));
        }

        boolean saved = copyToPublicDownloads(context, cacheFile, fileName, "text/csv");
        return new ExportResult(cacheFile, saved, fileName);
    }

    private static int drawTableHeader(Canvas canvas, int y, Paint headerFill, Paint linePaint,
                                       Paint leftBold, Paint rightBold) {
        int bottom = y + 20;
        canvas.drawRect(MARGIN, y, PAGE_WIDTH - MARGIN, bottom, headerFill);
        canvas.drawLine(MARGIN, y, PAGE_WIDTH - MARGIN, y, linePaint);
        canvas.drawLine(MARGIN, bottom, PAGE_WIDTH - MARGIN, bottom, linePaint);

        int ty = y + 13;
        int x = MARGIN + 4;
        canvas.drawText("STT", x, ty, leftBold);
        x += 24;
        canvas.drawText("Mã đơn", x, ty, leftBold);
        x += 58;
        canvas.drawText("Ngày lập", x, ty, leftBold);
        x += 78;
        canvas.drawText("Khách hàng", x, ty, leftBold);
        x += 96;
        canvas.drawText("PTTT", x, ty, leftBold);

        canvas.drawText("Tiền hàng", MARGIN + 356, ty, rightBold);
        canvas.drawText("Giảm", MARGIN + 408, ty, rightBold);
        canvas.drawText("Thực thu", MARGIN + 466, ty, rightBold);
        canvas.drawText("Thuế", MARGIN + CONTENT_WIDTH - 4, ty, rightBold);
        return bottom;
    }

    private static void drawKeyValueRow(Canvas canvas, String label, String val,
                                        int xLeft, int xRight, int y, Paint lp, Paint vp) {
        canvas.drawText(label, xLeft, y, lp);
        canvas.drawText(val, xRight, y, vp);
    }

    private static void drawFooter(Canvas canvas, int pageNumber, Paint paint) {
        canvas.drawText("Trang " + pageNumber + " · Trà Chưa (Báo cáo doanh thu & thuế)",
                MARGIN, PAGE_HEIGHT - 20, paint);
    }

    private static boolean copyToPublicDownloads(Context context, File source, String fileName, String mimeType) {
        try {
            ContentResolver resolver = context.getContentResolver();
            ContentValues values = new ContentValues();
            values.put(MediaStore.Downloads.DISPLAY_NAME, fileName);
            values.put(MediaStore.Downloads.MIME_TYPE, mimeType);
            values.put(MediaStore.Downloads.RELATIVE_PATH, Environment.DIRECTORY_DOWNLOADS + "/TraChua");
            Uri uri = resolver.insert(MediaStore.Downloads.EXTERNAL_CONTENT_URI, values);
            if (uri == null) return false;
            try (FileInputStream in = new FileInputStream(source);
                 OutputStream out = resolver.openOutputStream(uri)) {
                if (out == null) return false;
                byte[] buf = new byte[4096];
                int len;
                while ((len = in.read(buf)) > 0) {
                    out.write(buf, 0, len);
                }
            }
            return true;
        } catch (Exception ignored) {
            return false;
        }
    }

    private static String csvCell(String raw) {
        String s = raw == null ? "" : raw;
        if (s.contains(",") || s.contains("\"") || s.contains("\n")) {
            return "\"" + s.replace("\"", "\"\"") + "\"";
        }
        return s;
    }

    private static String safe(String s, String fallback) {
        return s == null || s.trim().isEmpty() ? fallback : s.trim();
    }

    private static String truncate(String s, int max) {
        if (s == null) return "";
        return s.length() <= max ? s : s.substring(0, Math.max(0, max - 1)) + "…";
    }

    private static String formatMoney(long amount) {
        return MoneyFormatter.format((int) Math.min(Integer.MAX_VALUE, Math.max(0L, amount)));
    }

    private static String formatNumber(long amount) {
        return String.format(Locale.US, "%,d", amount).replace(',', '.');
    }

    private static String fileStamp() {
        return new SimpleDateFormat("yyyyMMdd_HHmmss", Locale.US).format(new Date());
    }
}
