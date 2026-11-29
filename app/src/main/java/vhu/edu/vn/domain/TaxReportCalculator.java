package vhu.edu.vn.domain;

import android.content.Context;

import java.util.ArrayList;
import java.util.List;

import vhu.edu.vn.R;
import vhu.edu.vn.models.Order;

/**
 * Tính toán các chỉ tiêu doanh thu & thuế phục vụ xuất báo cáo kê khai (Thông tư 40/2021/TT-BTC & VAT).
 */
public final class TaxReportCalculator {

    public enum TaxRegime {
        HOUSEHOLD_FB("Hộ KD đồ uống / ăn uống (GTGT 3% + TNCN 1,5%)", 0.03, 0.015, false),
        HOUSEHOLD_RETAIL("Hộ KD bán hàng mang đi (GTGT 1% + TNCN 0,5%)", 0.01, 0.005, false),
        ENTERPRISE_VAT_8("Doanh nghiệp - VAT 8% (đã gồm thuế)", 0.08, 0.0, true),
        ENTERPRISE_VAT_10("Doanh nghiệp - VAT 10% (đã gồm thuế)", 0.10, 0.0, true);

        private final String displayName;
        private final double vatRate;
        private final double pitRate;
        private final boolean vatInclusive;

        TaxRegime(String displayName, double vatRate, double pitRate, boolean vatInclusive) {
            this.displayName = displayName;
            this.vatRate = vatRate;
            this.pitRate = pitRate;
            this.vatInclusive = vatInclusive;
        }

        public String getDisplayName() { return displayName; }

        public String getDisplayName(Context context) {
            if (context == null) return displayName;
            switch (this) {
                case HOUSEHOLD_RETAIL:
                    return context.getString(R.string.tax_regime_household_retail);
                case ENTERPRISE_VAT_8:
                    return context.getString(R.string.tax_regime_enterprise_8);
                case ENTERPRISE_VAT_10:
                    return context.getString(R.string.tax_regime_enterprise_10);
                case HOUSEHOLD_FB:
                default:
                    return context.getString(R.string.tax_regime_household_fb);
            }
        }

        public double getVatRate() { return vatRate; }
        public double getPitRate() { return pitRate; }
        public boolean isVatInclusive() { return vatInclusive; }

        public static TaxRegime fromName(String name) {
            if (name == null) return HOUSEHOLD_FB;
            for (TaxRegime r : values()) {
                if (r.name().equals(name)) return r;
            }
            return HOUSEHOLD_FB;
        }
    }

    public static final class TaxOrderLine {
        public final Order order;
        public final long grossAmount;
        public final long discountAmount;
        public final long netAmount;
        public final long vatAmount;
        public final long pitAmount;

        public TaxOrderLine(Order order, long grossAmount, long discountAmount, long netAmount,
                            long vatAmount, long pitAmount) {
            this.order = order;
            this.grossAmount = grossAmount;
            this.discountAmount = discountAmount;
            this.netAmount = netAmount;
            this.vatAmount = vatAmount;
            this.pitAmount = pitAmount;
        }

        public long getTotalTax() {
            return vatAmount + pitAmount;
        }
    }

    public static final class TaxReportSummary {
        public final TaxRegime regime;
        public final boolean includePendingOrders;
        public final String periodLabel;
        public final int declaredOrderCount;
        public final int completedPaidCount;
        public final int pendingOrderCount;
        public final int cancelledOrderCount;
        public final long pendingOrderValue;
        public final long grossRevenue;
        public final long voucherDiscountTotal;
        public final long netTaxableRevenue;
        public final long preTaxRevenue;
        public final long cashRevenue;
        public final long transferRevenue;
        public final long vatAmount;
        public final long pitAmount;
        public final long totalTaxAmount;
        public final long netAfterTaxRevenue;
        public final List<TaxOrderLine> lines;

        public TaxReportSummary(TaxRegime regime, boolean includePendingOrders, String periodLabel,
                                int declaredOrderCount, int completedPaidCount,
                                int pendingOrderCount, int cancelledOrderCount, long pendingOrderValue,
                                long grossRevenue, long voucherDiscountTotal, long netTaxableRevenue,
                                long preTaxRevenue, long cashRevenue, long transferRevenue,
                                long vatAmount, long pitAmount, long totalTaxAmount,
                                long netAfterTaxRevenue, List<TaxOrderLine> lines) {
            this.regime = regime;
            this.includePendingOrders = includePendingOrders;
            this.periodLabel = periodLabel;
            this.declaredOrderCount = declaredOrderCount;
            this.completedPaidCount = completedPaidCount;
            this.pendingOrderCount = pendingOrderCount;
            this.cancelledOrderCount = cancelledOrderCount;
            this.pendingOrderValue = pendingOrderValue;
            this.grossRevenue = grossRevenue;
            this.voucherDiscountTotal = voucherDiscountTotal;
            this.netTaxableRevenue = netTaxableRevenue;
            this.preTaxRevenue = preTaxRevenue;
            this.cashRevenue = cashRevenue;
            this.transferRevenue = transferRevenue;
            this.vatAmount = vatAmount;
            this.pitAmount = pitAmount;
            this.totalTaxAmount = totalTaxAmount;
            this.netAfterTaxRevenue = netAfterTaxRevenue;
            this.lines = lines;
        }
    }

    private TaxReportCalculator() {}

    public static TaxReportSummary calculate(List<Order> periodOrders, TaxRegime regime,
                                             boolean includePendingOrders, String periodLabel) {
        TaxRegime effectiveRegime = regime == null ? TaxRegime.HOUSEHOLD_FB : regime;
        List<TaxOrderLine> lines = new ArrayList<>();

        int declaredCount = 0;
        int completedPaidCount = 0;
        int pendingCount = 0;
        int cancelledCount = 0;
        long pendingValue = 0L;

        long grossSum = 0L;
        long discountSum = 0L;
        long netSum = 0L;
        long cashSum = 0L;
        long transferSum = 0L;

        if (periodOrders != null) {
            for (Order o : periodOrders) {
                if (o == null) continue;
                if (o.getStatus() == Order.STATUS_CANCELLED) {
                    cancelledCount++;
                    continue;
                }
                boolean isCompletedPaid = o.getStatus() == Order.STATUS_COMPLETED
                        && Order.PAID.equals(o.getPaymentStatus());
                if (isCompletedPaid) {
                    completedPaidCount++;
                } else {
                    pendingCount++;
                    pendingValue += Math.max(0L, o.getTotalAmount());
                }

                if (!isCompletedPaid && !includePendingOrders) {
                    continue;
                }

                long net = Math.max(0L, o.getTotalAmount());
                long discount = Math.max(0L, o.getDiscountAmount());
                long gross = net + discount;

                long lineVat = computeVat(net, effectiveRegime);
                long linePit = computePit(net, effectiveRegime);

                declaredCount++;
                grossSum += gross;
                discountSum += discount;
                netSum += net;
                if (Order.TRANSFER.equals(o.getPaymentMethod())) {
                    transferSum += net;
                } else {
                    cashSum += net;
                }

                lines.add(new TaxOrderLine(o, gross, discount, net, lineVat, linePit));
            }
        }

        long vatTotal = computeVat(netSum, effectiveRegime);
        long pitTotal = computePit(netSum, effectiveRegime);
        long preTax = effectiveRegime.isVatInclusive() ? (netSum - vatTotal) : netSum;
        long totalTax = vatTotal + pitTotal;
        long afterTax = Math.max(0L, netSum - totalTax);

        return new TaxReportSummary(
                effectiveRegime, includePendingOrders,
                periodLabel == null ? "" : periodLabel,
                declaredCount, completedPaidCount,
                pendingCount, cancelledCount, pendingValue,
                grossSum, discountSum, netSum,
                preTax, cashSum, transferSum,
                vatTotal, pitTotal, totalTax,
                afterTax, lines
        );
    }

    public static long computeVat(long netRevenue, TaxRegime regime) {
        if (netRevenue <= 0 || regime == null) return 0L;
        if (regime.isVatInclusive()) {
            long preTax = Math.round(netRevenue / (1.0 + regime.getVatRate()));
            return Math.max(0L, netRevenue - preTax);
        }
        return Math.round(netRevenue * regime.getVatRate());
    }

    public static long computePit(long netRevenue, TaxRegime regime) {
        if (netRevenue <= 0 || regime == null || regime.isVatInclusive()) return 0L;
        return Math.round(netRevenue * regime.getPitRate());
    }
}
