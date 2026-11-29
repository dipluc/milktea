package vhu.edu.vn.domain;
import org.junit.Test;
import static org.junit.Assert.*;
import vhu.edu.vn.models.CartItem;
import vhu.edu.vn.models.Order;
public class BusinessRulesTest {
    @Test public void priceIncludesSizeToppingsAndQuantity() { assertEquals(100000,Pricing.lineTotal(Pricing.unitPrice(35000,"L",5000),2)); }
    @Test(expected=IllegalArgumentException.class) public void quantityOverTwentyRejected() { Pricing.requireQuantity(21); }
    @Test(expected=IllegalArgumentException.class) public void invalidSizeRejected() { Pricing.sizeExtra("XL"); }
    @Test(expected=ArithmeticException.class) public void overflowRejected() { Pricing.unitPrice(Integer.MAX_VALUE,"L",1); }
    @Test public void toppingsAreCanonical() { assertEquals("1,2,10",CartRules.normalizeToppings("10,2,1,2")); }
    @Test public void noteWhitespaceNormalized() { assertEquals("ít ngọt",CartRules.note(" ít ngọt ")); }
    @Test public void customerOnlyCancelsPending() {
        assertTrue(OrderRules.canTransition(0,4,false));
        assertFalse(OrderRules.canTransition(1,4,false));
        assertFalse(OrderRules.canTransition(0,1,false));
    }
    @Test public void adminCannotSkipOrReopen() {
        assertTrue(OrderRules.canTransition(0,1,true));
        assertFalse(OrderRules.canTransition(0,3,true));
        assertFalse(OrderRules.canTransition(3,1,true));
        assertFalse(OrderRules.canTransition(4,1,true));
    }
    @Test public void pickupMustBeAtLeastFifteenMinutesAway() {
        assertFalse(OrderRules.validPickup(900000,1));
        assertTrue(OrderRules.validPickup(900001,1));
    }
    @Test public void storeHoursCheckRejectsClosedTimesAndSupportsOvernight() {
        assertFalse(OrderRules.isWithinStoreHours(7, 38, 8, 0, 22, 0));
        assertTrue(OrderRules.isWithinStoreHours(8, 0, 8, 0, 22, 0));
        assertTrue(OrderRules.isWithinStoreHours(21, 59, 8, 0, 22, 0));
        assertFalse(OrderRules.isWithinStoreHours(22, 0, 8, 0, 22, 0));
        assertTrue(OrderRules.isWithinStoreHours(3, 0, 0, 0, 0, 0));
        assertTrue(OrderRules.isWithinStoreHours(23, 30, 20, 0, 2, 0));
        assertTrue(OrderRules.isWithinStoreHours(1, 59, 20, 0, 2, 0));
        assertFalse(OrderRules.isWithinStoreHours(2, 0, 20, 0, 2, 0));
    }
    @Test public void otpExpiresAndIsConsumed() {
        OtpChallenge otp=new OtpChallenge();
        String code=otp.issue(1,1000); otp.delivered();
        assertFalse(otp.verify(2,code,1001));
        assertFalse(otp.verify(1,code,301000));
        code=otp.issue(1,400000); otp.delivered();
        assertTrue(otp.verify(1,code,400001));
        otp.consume(); assertFalse(otp.verify(1,code,400002));
    }
    @Test public void otpLocksAfterFiveWrongAttempts() {
        OtpChallenge otp=new OtpChallenge(); String code=otp.issue(1,0); otp.delivered();
        for(int i=0;i<5;i++) assertFalse(otp.verify(1,"wrong",1));
        assertFalse(otp.verify(1,code,2));
    }
    @Test(expected=IllegalStateException.class) public void otpResendHasCooldown() {
        OtpChallenge otp=new OtpChallenge(); otp.issue(1,0); otp.issue(1,59999);
    }
    @Test public void resendInvalidatesPreviousAndSendFailureDisablesChallenge() {
        OtpChallenge otp=new OtpChallenge(); String first=otp.issue(1,0); otp.delivered();
        String second=otp.issue(1,60000);
        assertFalse(otp.verify(1,second,60001));
        otp.delivered(); assertTrue(otp.verify(1,second,60002));
        otp.failed(); assertFalse(otp.verify(1,second,60003));
    }
    @Test public void pickupSuggestionRespectsStoreHours() {
        java.util.Calendar cal = java.util.Calendar.getInstance();
        cal.set(2026, java.util.Calendar.NOVEMBER, 29, 10, 0, 0);
        cal.set(java.util.Calendar.MILLISECOND, 0);
        long midDay = cal.getTimeInMillis();
        long suggestedMid = OrderRules.suggestPickupTimeMillis(midDay, 8, 0, 22, 0);
        assertEquals(midDay + 20 * 60_000L, suggestedMid);

        cal.set(java.util.Calendar.HOUR_OF_DAY, 21);
        cal.set(java.util.Calendar.MINUTE, 42);
        long nearClose = cal.getTimeInMillis();
        long clamped = OrderRules.suggestPickupTimeMillis(nearClose, 8, 0, 22, 0);
        java.util.Calendar out = java.util.Calendar.getInstance();
        out.setTimeInMillis(clamped);
        assertEquals(21, out.get(java.util.Calendar.HOUR_OF_DAY));
        assertEquals(59, out.get(java.util.Calendar.MINUTE));

        cal.set(java.util.Calendar.HOUR_OF_DAY, 21);
        cal.set(java.util.Calendar.MINUTE, 50);
        long tooLate = cal.getTimeInMillis();
        long nextDay = OrderRules.suggestPickupTimeMillis(tooLate, 8, 0, 22, 0);
        out.setTimeInMillis(nextDay);
        assertEquals(30, out.get(java.util.Calendar.DAY_OF_MONTH));
        assertEquals(8, out.get(java.util.Calendar.HOUR_OF_DAY));
        assertEquals(0, out.get(java.util.Calendar.MINUTE));
    }
    @Test public void voucherDiscountAppliesPercentCapAndMinimumOrder() {
        vhu.edu.vn.models.Voucher percent = new vhu.edu.vn.models.Voucher(
                1, "sale15", "Giảm 15%", "", vhu.edu.vn.models.Voucher.TYPE_PERCENT, 15, 20000, 60000, 10, 0, 1);
        assertFalse(VoucherRules.isEligible(percent, 50000));
        assertEquals(0, VoucherRules.calculateDiscount(percent, 50000));
        assertEquals(15000, VoucherRules.calculateDiscount(percent, 100000));
        assertEquals(20000, VoucherRules.calculateDiscount(percent, 200000));

        vhu.edu.vn.models.Voucher fixed = new vhu.edu.vn.models.Voucher(
                2, "flat50", "Giảm 50k", "", vhu.edu.vn.models.Voucher.TYPE_FIXED, 50000, 0, 0, 1, 1, 1);
        assertFalse(VoucherRules.isEligible(fixed, 80000));
        fixed.setUsedCount(0);
        assertEquals(40000, VoucherRules.calculateDiscount(fixed, 40000));
    }

    @Test public void revenueAnalyticsBucketsDayWeekMonthYear() {
        java.util.Calendar now = java.util.Calendar.getInstance(java.util.Locale.US);
        now.set(2026, java.util.Calendar.NOVEMBER, 29, 10, 0, 0);
        now.set(java.util.Calendar.MILLISECOND, 0);

        Order paidToday = new Order(1, 2, "29/11/2026 08:30", "29/11/2026 09:00", "A", "0901", "Q5", Order.CASH, Order.STATUS_COMPLETED, 100000);
        paidToday.setPaymentStatus(Order.PAID);
        paidToday.setDiscountAmount(10000);
        paidToday.setOrderItems(java.util.Collections.singletonList(new vhu.edu.vn.models.OrderItem(1, 1, 1, "Tea", "M", 50, 50, "", 55000, 2)));

        Order pendingPrevMonth = new Order(2, 2, "08/10/2026 11:00", "08/10/2026 11:30", "B", "0902", "Q5", Order.TRANSFER, Order.STATUS_PENDING, 60000);
        pendingPrevMonth.setPaymentStatus(Order.UNPAID);

        Order cancelledToday = new Order(3, 2, "29/11/2026 09:00", "29/11/2026 09:30", "C", "0903", "Q5", Order.CASH, Order.STATUS_CANCELLED, 50000);

        java.util.List<Order> orders = java.util.Arrays.asList(paidToday, pendingPrevMonth, cancelledToday);

        RevenueAnalytics.RevenueReport dayReport = RevenueAnalytics.buildChartReport(orders, RevenueAnalytics.Period.DAY, now.getTimeInMillis());
        assertEquals(7, dayReport.buckets.size());
        assertEquals(100000, dayReport.totalPaidRevenue);
        assertEquals(0, dayReport.totalPendingValue);
        assertEquals(2, dayReport.totalCups);

        RevenueAnalytics.RevenueReport weekReport = RevenueAnalytics.buildChartReport(orders, RevenueAnalytics.Period.WEEK, now.getTimeInMillis());
        assertEquals(6, weekReport.buckets.size());

        RevenueAnalytics.RevenueReport monthReport = RevenueAnalytics.buildChartReport(orders, RevenueAnalytics.Period.MONTH, now.getTimeInMillis());
        assertEquals(6, monthReport.buckets.size());
        assertEquals(100000, monthReport.totalPaidRevenue);
        assertEquals(60000, monthReport.totalPendingValue);

        RevenueAnalytics.RevenueReport yearReport = RevenueAnalytics.buildChartReport(orders, RevenueAnalytics.Period.YEAR, now.getTimeInMillis());
        assertEquals(4, yearReport.buckets.size());
        assertEquals(160000, yearReport.getTotalValidOrderValue());
    }

    @Test public void taxReportCalculatorComputesHouseholdAndEnterpriseVat() {
        Order completedCash = new Order(1, 2, "29/11/2026 08:30", "29/11/2026 09:00", "A", "0901", "Q5", Order.CASH, Order.STATUS_COMPLETED, 100000);
        completedCash.setPaymentStatus(Order.PAID);
        completedCash.setDiscountAmount(10000);

        Order completedTransfer = new Order(2, 2, "29/11/2026 09:00", "29/11/2026 09:30", "B", "0902", "Q5", Order.TRANSFER, Order.STATUS_COMPLETED, 100000);
        completedTransfer.setPaymentStatus(Order.PAID);

        Order pendingOrder = new Order(3, 2, "29/11/2026 09:30", "29/11/2026 10:00", "C", "0903", "Q5", Order.CASH, Order.STATUS_PENDING, 50000);
        Order cancelledOrder = new Order(4, 2, "29/11/2026 10:00", "29/11/2026 10:30", "D", "0904", "Q5", Order.CASH, Order.STATUS_CANCELLED, 80000);

        java.util.List<Order> orders = java.util.Arrays.asList(completedCash, completedTransfer, pendingOrder, cancelledOrder);

        TaxReportCalculator.TaxReportSummary official = TaxReportCalculator.calculate(
                orders, TaxReportCalculator.TaxRegime.HOUSEHOLD_FB, false, "Tháng 11/2026");
        assertEquals(2, official.declaredOrderCount);
        assertEquals(1, official.pendingOrderCount);
        assertEquals(1, official.cancelledOrderCount);
        assertEquals(210000, official.grossRevenue);
        assertEquals(10000, official.voucherDiscountTotal);
        assertEquals(200000, official.netTaxableRevenue);
        assertEquals(100000, official.cashRevenue);
        assertEquals(100000, official.transferRevenue);
        assertEquals(6000, official.vatAmount); // 3% of 200,000
        assertEquals(3000, official.pitAmount); // 1.5% of 200,000
        assertEquals(9000, official.totalTaxAmount);
        assertEquals(191000, official.netAfterTaxRevenue);

        TaxReportCalculator.TaxReportSummary withPendingVat = TaxReportCalculator.calculate(
                orders, TaxReportCalculator.TaxRegime.ENTERPRISE_VAT_10, true, "Tháng 11/2026");
        assertEquals(3, withPendingVat.declaredOrderCount);
        assertEquals(250000, withPendingVat.netTaxableRevenue);
        assertEquals(22727, withPendingVat.vatAmount); // 250000 - round(250000/1.1)
        assertEquals(0, withPendingVat.pitAmount);
    }

    @Test public void drinkDealHotDiscountCalculates10To50And100Percent() {
        assertEquals(35000, Pricing.discountedBasePrice(35000, 0));
        assertEquals(31500, Pricing.discountedBasePrice(35000, 10));
        assertEquals(17500, Pricing.discountedBasePrice(35000, 50));
        assertEquals(0, Pricing.discountedBasePrice(35000, 100));
        assertEquals(0, Pricing.unitPrice(Pricing.discountedBasePrice(35000, 100), "S", 0));
        assertEquals(11000, Pricing.unitPrice(Pricing.discountedBasePrice(35000, 100), "M", 5000));
    }

    @Test(expected = IllegalArgumentException.class)
    public void drinkDiscountAbove100Rejected() {
        Pricing.normalizeDiscountPercent(101);
    }

    @Test(expected = IllegalArgumentException.class)
    public void drinkDiscountBelow0Rejected() {
        Pricing.normalizeDiscountPercent(-1);
    }
}
