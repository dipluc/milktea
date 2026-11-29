package vhu.edu.vn.domain;

import android.content.Context;

import java.text.ParseException;
import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Calendar;
import java.util.Date;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

import vhu.edu.vn.R;
import vhu.edu.vn.models.Order;
import vhu.edu.vn.models.OrderItem;

/**
 * Logic phân tích & gom nhóm doanh thu theo Ngày / Tuần / Tháng / Năm (pure Java, có unit test).
 */
public final class RevenueAnalytics {

    public enum Period {
        DAY("Ngày"),
        WEEK("Tuần"),
        MONTH("Tháng"),
        YEAR("Năm"),
        ALL("Tất cả");

        private final String label;

        Period(String label) {
            this.label = label;
        }

        public String getLabel() {
            return label;
        }
    }

    public static final class RevenueBucket {
        public final String key;
        public final String shortLabel;
        public final String fullLabel;
        public long paidRevenue;
        public long pendingValue;
        public long grossSubtotal;
        public long discountTotal;
        public int orderCount;
        public int paidOrderCount;
        public int cupCount;

        public RevenueBucket(String key, String shortLabel, String fullLabel) {
            this.key = key;
            this.shortLabel = shortLabel;
            this.fullLabel = fullLabel;
        }

        public long getTotalValue() {
            return paidRevenue + pendingValue;
        }
    }

    public static final class RevenueReport {
        public final Period period;
        public final String rangeLabel;
        public final List<RevenueBucket> buckets;
        public final long totalPaidRevenue;
        public final long totalPendingValue;
        public final long totalGrossSubtotal;
        public final long totalDiscount;
        public final int totalOrders;
        public final int totalPaidOrders;
        public final int totalCups;

        public RevenueReport(Period period, String rangeLabel, List<RevenueBucket> buckets,
                             long totalPaidRevenue, long totalPendingValue,
                             long totalGrossSubtotal, long totalDiscount,
                             int totalOrders, int totalPaidOrders, int totalCups) {
            this.period = period;
            this.rangeLabel = rangeLabel;
            this.buckets = buckets;
            this.totalPaidRevenue = totalPaidRevenue;
            this.totalPendingValue = totalPendingValue;
            this.totalGrossSubtotal = totalGrossSubtotal;
            this.totalDiscount = totalDiscount;
            this.totalOrders = totalOrders;
            this.totalPaidOrders = totalPaidOrders;
            this.totalCups = totalCups;
        }

        public long getTotalValidOrderValue() {
            return totalPaidRevenue + totalPendingValue;
        }
    }

    private RevenueAnalytics() {}

    public static long parseOrderDateMillis(String createdAt) {
        if (createdAt == null) return -1L;
        String trimmed = createdAt.trim();
        if (trimmed.isEmpty()) return -1L;
        String[] patterns = {"dd/MM/yyyy HH:mm", "dd/MM/yyyy", "yyyy-MM-dd HH:mm:ss", "yyyy-MM-dd"};
        for (String pattern : patterns) {
            try {
                SimpleDateFormat sdf = new SimpleDateFormat(pattern, Locale.US);
                sdf.setLenient(false);
                Date parsed = sdf.parse(trimmed);
                if (parsed != null) return parsed.getTime();
            } catch (ParseException ignored) {
            }
        }
        return -1L;
    }

    public static RevenueReport buildChartReport(List<Order> allOrders, Period period, long nowMillis) {
        return buildChartReport(null, allOrders, period, nowMillis);
    }

    public static RevenueReport buildChartReport(Context context, List<Order> allOrders, Period period, long nowMillis) {
        Period chartPeriod = (period == null || period == Period.ALL) ? Period.DAY : period;
        Map<String, RevenueBucket> bucketMap = new LinkedHashMap<>();
        String rangeLabel = initBuckets(context, chartPeriod, nowMillis, bucketMap);

        if (allOrders != null) {
            for (Order o : allOrders) {
                if (o == null || o.getStatus() == Order.STATUS_CANCELLED) continue;
                long orderMillis = parseOrderDateMillis(o.getCreatedAt());
                if (orderMillis < 0) continue;
                String key = bucketKeyFor(chartPeriod, orderMillis);
                RevenueBucket bucket = bucketMap.get(key);
                if (bucket == null) continue;

                boolean isPaidCompleted = o.getStatus() == Order.STATUS_COMPLETED
                        && Order.PAID.equals(o.getPaymentStatus());
                long amount = Math.max(0L, o.getTotalAmount());
                long discount = Math.max(0L, o.getDiscountAmount());
                long subtotal = amount + discount;
                int cups = countCups(o);

                bucket.orderCount++;
                bucket.cupCount += cups;
                bucket.grossSubtotal += subtotal;
                bucket.discountTotal += discount;
                if (isPaidCompleted) {
                    bucket.paidOrderCount++;
                    bucket.paidRevenue += amount;
                } else {
                    bucket.pendingValue += amount;
                }
            }
        }

        List<RevenueBucket> buckets = new ArrayList<>(bucketMap.values());
        long totalPaid = 0;
        long totalPending = 0;
        long totalGross = 0;
        long totalDiscount = 0;
        int totalOrders = 0;
        int totalPaidOrders = 0;
        int totalCups = 0;

        for (RevenueBucket b : buckets) {
            totalPaid += b.paidRevenue;
            totalPending += b.pendingValue;
            totalGross += b.grossSubtotal;
            totalDiscount += b.discountTotal;
            totalOrders += b.orderCount;
            totalPaidOrders += b.paidOrderCount;
            totalCups += b.cupCount;
        }

        return new RevenueReport(
                chartPeriod, rangeLabel, buckets,
                totalPaid, totalPending, totalGross, totalDiscount,
                totalOrders, totalPaidOrders, totalCups
        );
    }

    public static List<Order> filterOrdersForPeriod(List<Order> allOrders, Period period, long nowMillis) {
        List<Order> result = new ArrayList<>();
        if (allOrders == null) return result;
        if (period == null || period == Period.ALL) {
            result.addAll(allOrders);
            return result;
        }
        String targetKey = bucketKeyFor(period, nowMillis);
        for (Order o : allOrders) {
            if (o == null) continue;
            long orderMillis = parseOrderDateMillis(o.getCreatedAt());
            if (orderMillis < 0) continue;
            if (targetKey.equals(bucketKeyFor(period, orderMillis))) {
                result.add(o);
            }
        }
        return result;
    }

    public static String getPeriodRangeDescription(Period period, long nowMillis) {
        return getPeriodRangeDescription(null, period, nowMillis);
    }

    public static String getPeriodRangeDescription(Context context, Period period, long nowMillis) {
        if (period == null || period == Period.ALL) {
            return context != null ? context.getString(R.string.tax_period_all) : "Toàn bộ thời gian";
        }
        Calendar cal = newVnCalendar(nowMillis);
        SimpleDateFormat dayFmt = new SimpleDateFormat("dd/MM/yyyy", Locale.US);
        SimpleDateFormat shortDayFmt = new SimpleDateFormat("dd/MM", Locale.US);
        switch (period) {
            case DAY: {
                String val = dayFmt.format(cal.getTime());
                return context != null ? context.getString(R.string.admin_chart_day_prefix_fmt, val) : ("Ngày " + val);
            }
            case WEEK: {
                Calendar start = (Calendar) cal.clone();
                start.set(Calendar.DAY_OF_WEEK, Calendar.MONDAY);
                Calendar end = (Calendar) start.clone();
                end.add(Calendar.DAY_OF_MONTH, 6);
                String val = shortDayFmt.format(start.getTime()) + " – " + dayFmt.format(end.getTime());
                return context != null ? context.getString(R.string.admin_chart_week_prefix_fmt, val) : ("Tuần " + val);
            }
            case MONTH: {
                String val = String.format(Locale.US, "%02d/%04d",
                        cal.get(Calendar.MONTH) + 1, cal.get(Calendar.YEAR));
                return context != null ? context.getString(R.string.admin_chart_month_prefix_fmt, val) : ("Tháng " + val);
            }
            case YEAR: {
                String val = String.valueOf(cal.get(Calendar.YEAR));
                return context != null ? context.getString(R.string.admin_chart_year_prefix_fmt, val) : ("Năm " + val);
            }
            default:
                return context != null ? context.getString(R.string.tax_period_all) : "Toàn bộ thời gian";
        }
    }

    private static String initBuckets(Context context, Period period, long nowMillis, Map<String, RevenueBucket> out) {
        Calendar base = newVnCalendar(nowMillis);
        SimpleDateFormat dayShortFmt = new SimpleDateFormat("dd/MM", Locale.US);
        SimpleDateFormat dayFullFmt = new SimpleDateFormat("dd/MM/yyyy", Locale.US);

        switch (period) {
            case DAY: {
                for (int offset = -6; offset <= 0; offset++) {
                    Calendar c = (Calendar) base.clone();
                    c.add(Calendar.DAY_OF_MONTH, offset);
                    String key = bucketKeyFor(Period.DAY, c.getTimeInMillis());
                    String shortLabel = dayShortFmt.format(c.getTime());
                    String dayVal = dayFullFmt.format(c.getTime());
                    String fullLabel = context != null
                            ? context.getString(R.string.admin_chart_day_prefix_fmt, dayVal)
                            : ("Ngày " + dayVal);
                    out.put(key, new RevenueBucket(key, shortLabel, fullLabel));
                }
                return context != null ? context.getString(R.string.admin_chart_range_7d) : "7 ngày gần nhất";
            }
            case WEEK: {
                base.set(Calendar.DAY_OF_WEEK, Calendar.MONDAY);
                for (int offset = -5; offset <= 0; offset++) {
                    Calendar start = (Calendar) base.clone();
                    start.add(Calendar.WEEK_OF_YEAR, offset);
                    Calendar end = (Calendar) start.clone();
                    end.add(Calendar.DAY_OF_MONTH, 6);
                    String key = bucketKeyFor(Period.WEEK, start.getTimeInMillis());
                    int weekNum = start.get(Calendar.WEEK_OF_YEAR);
                    String shortLabel = context != null
                            ? context.getString(R.string.admin_chart_week_short_fmt, weekNum)
                            : ("T" + weekNum);
                    String rangeVal = dayShortFmt.format(start.getTime()) + " – " + dayFullFmt.format(end.getTime());
                    String fullLabel = context != null
                            ? context.getString(R.string.admin_chart_week_prefix_fmt, rangeVal)
                            : ("Tuần " + rangeVal);
                    out.put(key, new RevenueBucket(key, shortLabel, fullLabel));
                }
                return context != null ? context.getString(R.string.admin_chart_range_6w) : "6 tuần gần nhất";
            }
            case MONTH: {
                base.set(Calendar.DAY_OF_MONTH, 1);
                for (int offset = -5; offset <= 0; offset++) {
                    Calendar c = (Calendar) base.clone();
                    c.add(Calendar.MONTH, offset);
                    int month = c.get(Calendar.MONTH) + 1;
                    int year = c.get(Calendar.YEAR);
                    String key = bucketKeyFor(Period.MONTH, c.getTimeInMillis());
                    String shortLabel = String.format(Locale.US, "%02d/%02d", month, year % 100);
                    String monthVal = String.format(Locale.US, "%02d/%04d", month, year);
                    String fullLabel = context != null
                            ? context.getString(R.string.admin_chart_month_prefix_fmt, monthVal)
                            : ("Tháng " + monthVal);
                    out.put(key, new RevenueBucket(key, shortLabel, fullLabel));
                }
                return context != null ? context.getString(R.string.admin_chart_range_6m) : "6 tháng gần nhất";
            }
            case YEAR:
            default: {
                for (int offset = -3; offset <= 0; offset++) {
                    Calendar c = (Calendar) base.clone();
                    c.add(Calendar.YEAR, offset);
                    int year = c.get(Calendar.YEAR);
                    String key = String.valueOf(year);
                    String fullLabel = context != null
                            ? context.getString(R.string.admin_chart_year_prefix_fmt, key)
                            : ("Năm " + year);
                    out.put(key, new RevenueBucket(key, key, fullLabel));
                }
                return context != null ? context.getString(R.string.admin_chart_range_4y) : "4 năm gần nhất";
            }
        }
    }

    private static String bucketKeyFor(Period period, long millis) {
        Calendar c = newVnCalendar(millis);
        switch (period) {
            case DAY:
                return String.format(Locale.US, "%04d-%02d-%02d",
                        c.get(Calendar.YEAR), c.get(Calendar.MONTH) + 1, c.get(Calendar.DAY_OF_MONTH));
            case WEEK: {
                c.set(Calendar.DAY_OF_WEEK, Calendar.MONDAY);
                return String.format(Locale.US, "W-%04d-%02d-%02d",
                        c.get(Calendar.YEAR), c.get(Calendar.MONTH) + 1, c.get(Calendar.DAY_OF_MONTH));
            }
            case MONTH:
                return String.format(Locale.US, "%04d-%02d",
                        c.get(Calendar.YEAR), c.get(Calendar.MONTH) + 1);
            case YEAR:
                return String.valueOf(c.get(Calendar.YEAR));
            default:
                return "ALL";
        }
    }

    private static Calendar newVnCalendar(long millis) {
        Calendar c = Calendar.getInstance(Locale.US);
        c.setFirstDayOfWeek(Calendar.MONDAY);
        c.setMinimalDaysInFirstWeek(4);
        c.setTimeInMillis(millis);
        return c;
    }

    private static int countCups(Order order) {
        List<OrderItem> items = order.getOrderItems();
        if (items == null || items.isEmpty()) return 0;
        int sum = 0;
        for (OrderItem item : items) {
            sum += Math.max(0, item.getQuantity());
        }
        return sum;
    }
}
