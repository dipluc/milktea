package vhu.edu.vn.ui.common;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.DashPathEffect;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.RectF;
import android.util.AttributeSet;
import android.util.TypedValue;
import android.view.MotionEvent;
import android.view.View;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

import vhu.edu.vn.R;
import vhu.edu.vn.domain.RevenueAnalytics.RevenueBucket;

/**
 * Biểu đồ cột doanh thu theo kỳ (Ngày / Tuần / Tháng / Năm) với 2 lớp:
 * Đã thu (teal đậm) + Đang xử lý (teal nhạt), hỗ trợ chạm từng cột để xem chi tiết.
 */
public class RevenueBarChartView extends View {

    public interface OnBarSelectedListener {
        void onBarSelected(int index, RevenueBucket bucket);
    }

    private final List<RevenueBucket> buckets = new ArrayList<>();
    private final List<RectF> barTouchZones = new ArrayList<>();
    private int selectedIndex = -1;
    private OnBarSelectedListener listener;

    private final Paint gridPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint baseLinePaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint axisTextPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint xLabelPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint xLabelSelectedPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint valueTextPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint paidPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint pendingPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint emptyBarPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint selectedBgPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint selectedBorderPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Path gridPath = new Path();
    private final Path tempPath = new Path();
    private final RectF tempRect = new RectF();
    private final float[] topRadii = new float[8];

    public RevenueBarChartView(Context context) {
        super(context);
        init();
    }

    public RevenueBarChartView(Context context, @Nullable AttributeSet attrs) {
        super(context, attrs);
        init();
    }

    public RevenueBarChartView(Context context, @Nullable AttributeSet attrs, int defStyleAttr) {
        super(context, attrs, defStyleAttr);
        init();
    }

    private void init() {
        gridPaint.setColor(Color.parseColor("#FFE4ECEF"));
        gridPaint.setStrokeWidth(dp(1));
        gridPaint.setStyle(Paint.Style.STROKE);
        gridPaint.setPathEffect(new DashPathEffect(new float[]{dp(4), dp(4)}, 0));

        baseLinePaint.setColor(Color.parseColor("#FFE4ECEF"));
        baseLinePaint.setStrokeWidth(dp(1));
        baseLinePaint.setStyle(Paint.Style.STROKE);

        axisTextPaint.setColor(Color.parseColor("#FF7A8F98"));
        axisTextPaint.setTextSize(sp(10));
        axisTextPaint.setTextAlign(Paint.Align.RIGHT);

        xLabelPaint.setColor(Color.parseColor("#FF667B84"));
        xLabelPaint.setTextSize(sp(11));
        xLabelPaint.setTextAlign(Paint.Align.CENTER);

        xLabelSelectedPaint.setColor(Color.parseColor("#FF087F90"));
        xLabelSelectedPaint.setTextSize(sp(11));
        xLabelSelectedPaint.setFakeBoldText(true);
        xLabelSelectedPaint.setTextAlign(Paint.Align.CENTER);

        valueTextPaint.setColor(Color.parseColor("#FF182F38"));
        valueTextPaint.setTextSize(sp(10));
        valueTextPaint.setFakeBoldText(true);
        valueTextPaint.setTextAlign(Paint.Align.CENTER);

        paidPaint.setColor(Color.parseColor("#FF087F90"));
        paidPaint.setStyle(Paint.Style.FILL);

        pendingPaint.setColor(Color.parseColor("#FF99D3DC"));
        pendingPaint.setStyle(Paint.Style.FILL);

        emptyBarPaint.setColor(Color.parseColor("#FFF0F5F7"));
        emptyBarPaint.setStyle(Paint.Style.FILL);

        selectedBgPaint.setColor(Color.parseColor("#FFEAF6F8"));
        selectedBgPaint.setStyle(Paint.Style.FILL);

        selectedBorderPaint.setColor(Color.parseColor("#FF087F90"));
        selectedBorderPaint.setStrokeWidth(dp(1.2f));
        selectedBorderPaint.setStyle(Paint.Style.STROKE);
    }

    public void setOnBarSelectedListener(OnBarSelectedListener listener) {
        this.listener = listener;
    }

    public void setData(List<RevenueBucket> data) {
        buckets.clear();
        if (data != null) {
            buckets.addAll(data);
        }
        selectedIndex = -1;
        for (int i = buckets.size() - 1; i >= 0; i--) {
            if (buckets.get(i).getTotalValue() > 0) {
                selectedIndex = i;
                break;
            }
        }
        if (selectedIndex < 0 && !buckets.isEmpty()) {
            selectedIndex = buckets.size() - 1;
        }
        invalidate();
        if (listener != null && selectedIndex >= 0 && selectedIndex < buckets.size()) {
            listener.onBarSelected(selectedIndex, buckets.get(selectedIndex));
        }
    }

    public int getSelectedIndex() {
        return selectedIndex;
    }

    @Override
    public boolean onTouchEvent(MotionEvent event) {
        if (buckets.isEmpty()) return super.onTouchEvent(event);
        if (event.getAction() == MotionEvent.ACTION_DOWN) {
            return true;
        }
        if (event.getAction() == MotionEvent.ACTION_UP) {
            float x = event.getX();
            for (int i = 0; i < barTouchZones.size(); i++) {
                RectF zone = barTouchZones.get(i);
                if (x >= zone.left && x <= zone.right) {
                    selectedIndex = i;
                    invalidate();
                    if (listener != null) {
                        listener.onBarSelected(i, buckets.get(i));
                    }
                    performClick();
                    return true;
                }
            }
        }
        return super.onTouchEvent(event);
    }

    @Override
    public boolean performClick() {
        return super.performClick();
    }

    @Override
    protected void onDraw(@NonNull Canvas canvas) {
        super.onDraw(canvas);
        barTouchZones.clear();
        if (buckets.isEmpty()) return;

        float width = getWidth();
        float height = getHeight();
        float leftPad = dp(42);
        float rightPad = dp(10);
        float topPad = dp(24);
        float bottomPad = dp(28);

        float chartWidth = Math.max(1f, width - leftPad - rightPad);
        float chartHeight = Math.max(1f, height - topPad - bottomPad);
        float baseLineY = topPad + chartHeight;

        long maxVal = 0;
        for (RevenueBucket b : buckets) {
            maxVal = Math.max(maxVal, b.getTotalValue());
        }
        long scaleMax = niceMax(maxVal);

        // Grid lines + Y-axis labels (0, mid, max)
        for (int step = 0; step <= 2; step++) {
            float ratio = step / 2f;
            float y = baseLineY - chartHeight * ratio;
            if (step == 0) {
                canvas.drawLine(leftPad, y, width - rightPad, y, baseLinePaint);
            } else {
                gridPath.reset();
                gridPath.moveTo(leftPad, y);
                gridPath.lineTo(width - rightPad, y);
                canvas.drawPath(gridPath, gridPaint);
            }
            long tickVal = Math.round(scaleMax * ratio);
            canvas.drawText(formatCompactMoney(tickVal), leftPad - dp(6), y + dp(3.5f), axisTextPaint);
        }

        int n = buckets.size();
        float slotWidth = chartWidth / n;
        float barWidth = Math.min(dp(28), slotWidth * 0.56f);
        float radius = dp(6);

        for (int i = 0; i < n; i++) {
            RevenueBucket b = buckets.get(i);
            float slotLeft = leftPad + i * slotWidth;
            float slotRight = slotLeft + slotWidth;
            barTouchZones.add(new RectF(slotLeft, 0, slotRight, height));

            float cx = (slotLeft + slotRight) / 2f;
            float barLeft = cx - barWidth / 2f;
            float barRight = cx + barWidth / 2f;

            boolean isSelected = (i == selectedIndex);
            if (isSelected) {
                tempRect.set(
                        cx - Math.min(slotWidth * 0.44f, barWidth * 0.95f),
                        topPad - dp(4),
                        cx + Math.min(slotWidth * 0.44f, barWidth * 0.95f),
                        height - dp(2)
                );
                canvas.drawRoundRect(tempRect, dp(10), dp(10), selectedBgPaint);
            }

            long total = b.getTotalValue();
            if (total <= 0) {
                float emptyTop = baseLineY - dp(4);
                drawTopRoundedRect(canvas, barLeft, emptyTop, barRight, baseLineY, dp(2), emptyBarPaint);
            } else {
                float totalH = Math.max(dp(5), (total / (float) scaleMax) * chartHeight);
                float totalTop = baseLineY - totalH;

                float paidH = (b.paidRevenue / (float) total) * totalH;
                float pendingH = totalH - paidH;

                if (pendingH > 0.5f && paidH > 0.5f) {
                    float splitY = baseLineY - paidH;
                    canvas.drawRect(barLeft, splitY, barRight, baseLineY, paidPaint);
                    drawTopRoundedRect(canvas, barLeft, totalTop, barRight, splitY, radius, pendingPaint);
                } else if (paidH >= pendingH) {
                    drawTopRoundedRect(canvas, barLeft, totalTop, barRight, baseLineY, radius, paidPaint);
                } else {
                    drawTopRoundedRect(canvas, barLeft, totalTop, barRight, baseLineY, radius, pendingPaint);
                }

                if (isSelected) {
                    Path outlinePath = topRoundedPath(barLeft, totalTop, barRight, baseLineY, radius);
                    canvas.drawPath(outlinePath, selectedBorderPaint);
                    String valLabel = formatCompactMoney(total);
                    canvas.drawText(valLabel, cx, Math.max(dp(12), totalTop - dp(6)), valueTextPaint);
                }
            }

            canvas.drawText(
                    b.shortLabel,
                    cx,
                    height - dp(9),
                    isSelected ? xLabelSelectedPaint : xLabelPaint
            );
        }
    }

    private void drawTopRoundedRect(Canvas canvas, float left, float top, float right, float bottom, float r, Paint paint) {
        canvas.drawPath(topRoundedPath(left, top, right, bottom, r), paint);
    }

    private Path topRoundedPath(float left, float top, float right, float bottom, float r) {
        float cr = Math.min(r, Math.min((right - left) / 2f, (bottom - top)));
        tempPath.reset();
        tempRect.set(left, top, right, bottom);
        topRadii[0] = cr;
        topRadii[1] = cr;
        topRadii[2] = cr;
        topRadii[3] = cr;
        topRadii[4] = 0f;
        topRadii[5] = 0f;
        topRadii[6] = 0f;
        topRadii[7] = 0f;
        tempPath.addRoundRect(tempRect, topRadii, Path.Direction.CW);
        return tempPath;
    }

    private static long niceMax(long rawMax) {
        if (rawMax <= 0) return 100_000L;
        long step;
        if (rawMax <= 100_000L) step = 20_000L;
        else if (rawMax <= 500_000L) step = 100_000L;
        else if (rawMax <= 2_000_000L) step = 250_000L;
        else if (rawMax <= 10_000_000L) step = 1_000_000L;
        else step = 5_000_000L;
        return ((rawMax + step - 1) / step) * step;
    }

    private String formatCompactMoney(long amount) {
        if (amount <= 0) return "0";
        if (amount >= 1_000_000L) {
            double m = amount / 1_000_000.0;
            String suffix = getContext().getString(R.string.chart_million_suffix);
            if (Math.abs(m - Math.round(m)) < 0.05) {
                return Math.round(m) + suffix;
            }
            return String.format(Locale.US, "%.1f%s", m, suffix);
        }
        if (amount >= 1_000L) {
            return (amount / 1_000L) + getContext().getString(R.string.chart_thousand_suffix);
        }
        return String.valueOf(amount);
    }

    private float dp(float v) {
        return v * getResources().getDisplayMetrics().density;
    }

    private float sp(float v) {
        return TypedValue.applyDimension(TypedValue.COMPLEX_UNIT_SP, v, getResources().getDisplayMetrics());
    }
}
