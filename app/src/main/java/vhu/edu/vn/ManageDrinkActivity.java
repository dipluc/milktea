package vhu.edu.vn;

import android.content.Context;
import android.content.Intent;
import android.graphics.Color;
import android.graphics.drawable.ColorDrawable;
import android.net.Uri;
import android.os.Bundle;
import android.os.CancellationSignal;
import android.os.ParcelFileDescriptor;
import android.print.PageRange;
import android.print.PrintAttributes;
import android.print.PrintDocumentAdapter;
import android.print.PrintDocumentInfo;
import android.print.PrintManager;
import android.text.Editable;
import android.text.TextWatcher;
import android.view.View;
import android.widget.AdapterView;
import android.widget.ArrayAdapter;
import android.widget.Button;
import android.widget.CheckBox;
import android.widget.EditText;
import android.widget.ListView;
import android.widget.Spinner;
import android.widget.TextView;
import android.widget.Toast;

import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.appcompat.app.AlertDialog;
import androidx.core.content.ContextCompat;
import androidx.core.content.FileProvider;

import java.io.File;
import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.util.ArrayList;
import java.util.List;

import vhu.edu.vn.adapters.AdminDrinkAdapter;
import vhu.edu.vn.domain.RevenueAnalytics;
import vhu.edu.vn.domain.RevenueAnalytics.Period;
import vhu.edu.vn.domain.RevenueAnalytics.RevenueBucket;
import vhu.edu.vn.domain.RevenueAnalytics.RevenueReport;
import vhu.edu.vn.domain.TaxReportCalculator;
import vhu.edu.vn.domain.TaxReportCalculator.TaxRegime;
import vhu.edu.vn.domain.TaxReportCalculator.TaxReportSummary;
import vhu.edu.vn.models.Drink;
import vhu.edu.vn.models.DrinkStats;
import vhu.edu.vn.models.Order;
import vhu.edu.vn.ui.common.BottomNavController;
import vhu.edu.vn.ui.common.RevenueBarChartView;
import vhu.edu.vn.utils.DialogHelper;
import vhu.edu.vn.utils.LocaleHelper;
import vhu.edu.vn.utils.MenuDialogHelper;
import vhu.edu.vn.utils.MoneyFormatter;
import vhu.edu.vn.utils.SessionManager;
import vhu.edu.vn.utils.StoreHoursManager;
import vhu.edu.vn.utils.TaxReportGenerator;
import vhu.edu.vn.utils.UIUtils;

public class ManageDrinkActivity extends vhu.edu.vn.ui.common.BaseActivity {

    private TextView tvSubtitle;
    private TextView tvStatCupsSold;
    private TextView tvStatMenuStatus;
    private TextView tvStatRevenue;
    private TextView tvStatPaidRevenue;
    private TextView tvStatTopDrink;
    private TextView tvStatTopDrinkSold;

    private TextView tvChartRangeSubtitle;
    private TextView tvChartPeriodPaid;
    private TextView tvChartPeriodPending;
    private TextView tvChartSelectedDetail;
    private TextView chipPeriodDay;
    private TextView chipPeriodWeek;
    private TextView chipPeriodMonth;
    private TextView chipPeriodYear;
    private RevenueBarChartView revenueBarChart;
    private Button btnExportTaxReport;

    private Button btnAddDrink;
    private EditText etAdminSearch;
    private ListView lvAdminDrinks;

    private SessionManager sessionManager;
    private StoreHoursManager storeHoursManager;

    private AdminDrinkAdapter adminDrinkAdapter;
    private final List<Drink> drinkList = new ArrayList<>();
    private final List<Order> cachedAllOrders = new ArrayList<>();
    private Period selectedChartPeriod = Period.DAY;
    private String currentQuery = "";

    private final ActivityResultLauncher<Intent> drinkLauncher = registerForActivityResult(
            new ActivityResultContracts.StartActivityForResult(),
            result -> {
                if (result.getResultCode() == RESULT_OK) {
                    loadDrinks();
                }
            }
    );

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);

        sessionManager = new SessionManager(this);
        sessionManager.applyTheme();
        storeHoursManager = new StoreHoursManager(this);

        if (!sessionManager.isAdmin()) {
            Toast.makeText(this, R.string.error_admin_only, Toast.LENGTH_SHORT).show();
            finish();
            return;
        }

        vhu.edu.vn.databinding.ActivityManageDrinkBinding binding = vhu.edu.vn.databinding.ActivityManageDrinkBinding.inflate(getLayoutInflater());
        setContentView(binding.getRoot());

        initViews();
        setupListeners();
        setupBottomNav();
        watch("adminWrite", true, (Boolean ok) -> loadDrinks());
        loadDrinks();
    }

    private void initViews() {
        tvSubtitle = findViewById(R.id.tv_admin_drink_subtitle);
        tvStatCupsSold = findViewById(R.id.tv_stat_cups_sold);
        tvStatMenuStatus = findViewById(R.id.tv_stat_menu_status);
        tvStatRevenue = findViewById(R.id.tv_stat_revenue);
        tvStatPaidRevenue = findViewById(R.id.tv_stat_paid_revenue);
        tvStatTopDrink = findViewById(R.id.tv_stat_top_drink);
        tvStatTopDrinkSold = findViewById(R.id.tv_stat_top_drink_sold);

        tvChartRangeSubtitle = findViewById(R.id.tv_chart_range_subtitle);
        tvChartPeriodPaid = findViewById(R.id.tv_chart_period_paid);
        tvChartPeriodPending = findViewById(R.id.tv_chart_period_pending);
        tvChartSelectedDetail = findViewById(R.id.tv_chart_selected_detail);
        chipPeriodDay = findViewById(R.id.chip_period_day);
        chipPeriodWeek = findViewById(R.id.chip_period_week);
        chipPeriodMonth = findViewById(R.id.chip_period_month);
        chipPeriodYear = findViewById(R.id.chip_period_year);
        revenueBarChart = findViewById(R.id.revenue_bar_chart);
        btnExportTaxReport = findViewById(R.id.btn_export_tax_report);

        btnAddDrink = findViewById(R.id.btn_add_drink);
        etAdminSearch = findViewById(R.id.et_admin_search);
        lvAdminDrinks = findViewById(R.id.lv_admin_drinks);

        adminDrinkAdapter = new AdminDrinkAdapter(this, drinkList);
        adminDrinkAdapter.setOnAdminDrinkActionListener(new AdminDrinkAdapter.OnAdminDrinkActionListener() {
            @Override
            public void onItemClick(Drink drink, int position) {
                openEditDrink(drink);
            }

            @Override
            public void onMenuClick(Drink drink, View anchor, int position) {
                showItemPopupMenu(drink);
            }

            @Override
            public void onAvailabilityToggle(Drink drink, boolean isAvailable, int position) {
                long id = drink.getId();
                action("adminWrite", btnAddDrink, repo -> repo.drinks.setAvailability(id, isAvailable), ok -> loadDrinks());
            }
        });
        lvAdminDrinks.setAdapter(adminDrinkAdapter);

        if (revenueBarChart != null) {
            revenueBarChart.setOnBarSelectedListener((index, bucket) -> renderSelectedBucketDetail(bucket));
        }
        updateChartPeriodChips();
    }

    private void setupBottomNav() {
        BottomNavController bottomNav = new BottomNavController(this)
                .setup(true, BottomNavController.Tab.MENU);

        bottomNav.getItemView(BottomNavController.Tab.MENU)
                .setOnClickListener(v -> { /* Đang ở Sản phẩm rồi */ });
        bottomNav.getItemView(BottomNavController.Tab.CART)
                .setOnClickListener(v -> navigateWithGlowTransition(CustomerManageActivity.class, bottomNav.getGlowBubble()));
        bottomNav.getItemView(BottomNavController.Tab.VOUCHERS)
                .setOnClickListener(v -> navigateWithGlowTransition(VoucherManageActivity.class, bottomNav.getGlowBubble()));
        bottomNav.getItemView(BottomNavController.Tab.ORDERS)
                .setOnClickListener(v -> navigateWithGlowTransition(OrderHistoryActivity.class, bottomNav.getGlowBubble()));
        bottomNav.getItemView(BottomNavController.Tab.ACCOUNT)
                .setOnClickListener(v -> navigateWithGlowTransition(SettingsActivity.class, bottomNav.getGlowBubble()));
    }

    private void setupListeners() {
        btnAddDrink.setOnClickListener(v -> {
            Intent intent = new Intent(ManageDrinkActivity.this, AddEditDrinkActivity.class);
            drinkLauncher.launch(intent);
        });

        if (chipPeriodDay != null) chipPeriodDay.setOnClickListener(v -> selectChartPeriod(Period.DAY));
        if (chipPeriodWeek != null) chipPeriodWeek.setOnClickListener(v -> selectChartPeriod(Period.WEEK));
        if (chipPeriodMonth != null) chipPeriodMonth.setOnClickListener(v -> selectChartPeriod(Period.MONTH));
        if (chipPeriodYear != null) chipPeriodYear.setOnClickListener(v -> selectChartPeriod(Period.YEAR));

        if (btnExportTaxReport != null) {
            btnExportTaxReport.setOnClickListener(v -> showExportTaxReportDialog());
        }

        if (etAdminSearch != null) {
            etAdminSearch.addTextChangedListener(new TextWatcher() {
                @Override public void beforeTextChanged(CharSequence s, int start, int count, int after) {}
                @Override
                public void onTextChanged(CharSequence s, int start, int before, int count) {
                    currentQuery = s.toString().trim();
                    loadDrinks();
                }
                @Override public void afterTextChanged(Editable s) {}
            });
        }
    }

    private void selectChartPeriod(Period period) {
        selectedChartPeriod = period;
        updateChartPeriodChips();
        renderRevenueChart();
    }

    private void updateChartPeriodChips() {
        stylePeriodChip(chipPeriodDay, selectedChartPeriod == Period.DAY);
        stylePeriodChip(chipPeriodWeek, selectedChartPeriod == Period.WEEK);
        stylePeriodChip(chipPeriodMonth, selectedChartPeriod == Period.MONTH);
        stylePeriodChip(chipPeriodYear, selectedChartPeriod == Period.YEAR);
    }

    private void stylePeriodChip(TextView chip, boolean selected) {
        if (chip == null) return;
        chip.setBackgroundResource(selected
                ? R.drawable.bg_customer_filter_chip_selected
                : R.drawable.bg_customer_filter_chip_unselected);
        chip.setTextColor(ContextCompat.getColor(
                this,
                selected ? R.color.white : R.color.color_102_123_132
        ));
    }

    private void openEditDrink(Drink drink) {
        Intent intent = new Intent(ManageDrinkActivity.this, AddEditDrinkActivity.class);
        intent.putExtra("drink_id", drink.getId());
        drinkLauncher.launch(intent);
    }

    private void showItemPopupMenu(Drink drink) {
        String displayName = LocaleHelper.translateDrinkName(this, drink.getName());
        MenuDialogHelper.showAdminDrinkMenu(this, displayName, optionId -> {
            if (optionId == MenuDialogHelper.OPTION_EDIT_DRINK) {
                openEditDrink(drink);
            } else if (optionId == MenuDialogHelper.OPTION_DELETE_DRINK) {
                confirmDeleteDrink(drink);
            }
        });
    }

    private static final class ManageDrinkData {
        List<Drink> drinks;
        DrinkStats stats;
        List<Order> allOrders;
    }

    private void loadDrinks() {
        load("adminDrinks", repo -> {
            ManageDrinkData data = new ManageDrinkData();
            data.drinks = repo.drinks.getAllDrinks(0, false);
            data.stats = repo.drinks.getDrinkStats();
            data.allOrders = repo.orders.getAllOrders(-1);
            return data;
        }, this::renderDrinks);
    }

    private void renderDrinks(ManageDrinkData data) {
        cachedAllOrders.clear();
        if (data.allOrders != null) {
            cachedAllOrders.addAll(data.allOrders);
        }

        List<Drink> all = data.drinks;
        drinkList.clear();

        int totalCount = all.size();
        int activeCount = 0;
        int disabledCount = 0;

        for (Drink d : all) {
            if (d.isAvailable()) {
                activeCount++;
            } else {
                disabledCount++;
            }

            if (currentQuery.isEmpty()) {
                drinkList.add(d);
            } else {
                String q = currentQuery.toLowerCase();
                String locName = LocaleHelper.translateDrinkName(this, d.getName()).toLowerCase();
                String locDesc = LocaleHelper.translateDrinkDesc(this, d.getDescription()).toLowerCase();
                if (d.getName().toLowerCase().contains(q)
                        || d.getDescription().toLowerCase().contains(q)
                        || locName.contains(q)
                        || locDesc.contains(q)) {
                    drinkList.add(d);
                }
            }
        }

        adminDrinkAdapter.setSoldCounts(data.stats);
        adminDrinkAdapter.notifyDataSetChanged();
        UIUtils.setListViewHeightBasedOnChildren(lvAdminDrinks);

        tvSubtitle.setText(getString(R.string.admin_drink_subtitle_fmt, totalCount, activeCount, disabledCount));
        renderStats(data.stats);
        renderRevenueChart();
    }

    private void renderStats(DrinkStats stats) {
        if (stats == null) return;
        if (tvStatCupsSold != null) {
            tvStatCupsSold.setText(getString(R.string.admin_stats_cups_fmt, stats.getTotalCupsSold()));
        }
        if (tvStatMenuStatus != null) {
            tvStatMenuStatus.setText(getString(R.string.admin_stats_menu_status_fmt,
                    stats.getActiveDrinks(), stats.getOutOfStockDrinks()));
        }
        if (tvStatRevenue != null) {
            tvStatRevenue.setText(MoneyFormatter.format(stats.getPendingOrActiveOrderValue()));
        }
        if (tvStatPaidRevenue != null) {
            tvStatPaidRevenue.setText(getString(R.string.admin_stats_paid_fmt,
                    MoneyFormatter.format(stats.getPaidRevenue())));
        }
        if (tvStatTopDrink != null) {
            if (stats.getTopDrinkSold() > 0 && stats.getTopDrinkName() != null && !stats.getTopDrinkName().isEmpty()) {
                tvStatTopDrink.setText(LocaleHelper.translateDrinkName(this, stats.getTopDrinkName()));
            } else {
                tvStatTopDrink.setText(R.string.admin_stats_no_orders);
            }
        }
        if (tvStatTopDrinkSold != null) {
            tvStatTopDrinkSold.setText(getString(R.string.admin_stats_cups_fmt, stats.getTopDrinkSold()));
        }
    }

    private void renderRevenueChart() {
        RevenueReport report = RevenueAnalytics.buildChartReport(
                this, cachedAllOrders, selectedChartPeriod, System.currentTimeMillis()
        );
        if (tvChartRangeSubtitle != null) {
            tvChartRangeSubtitle.setText(getString(
                    R.string.admin_chart_sub_fmt,
                    report.rangeLabel, report.totalOrders, report.totalCups
            ));
        }
        if (tvChartPeriodPaid != null) {
            tvChartPeriodPaid.setText(getString(R.string.admin_chart_paid_fmt,
                    formatLongMoney(report.totalPaidRevenue)));
        }
        if (tvChartPeriodPending != null) {
            tvChartPeriodPending.setText(getString(R.string.admin_chart_pending_fmt,
                    formatLongMoney(report.totalPendingValue)));
        }
        if (revenueBarChart != null) {
            revenueBarChart.setData(report.buckets);
        }
    }

    private void renderSelectedBucketDetail(RevenueBucket bucket) {
        if (tvChartSelectedDetail == null || bucket == null) return;
        if (bucket.orderCount == 0) {
            tvChartSelectedDetail.setText(getString(R.string.admin_chart_bucket_empty_fmt, bucket.fullLabel));
            return;
        }
        tvChartSelectedDetail.setText(getString(
                R.string.admin_chart_bucket_detail_fmt,
                bucket.fullLabel,
                bucket.orderCount,
                bucket.cupCount,
                formatLongMoney(bucket.paidRevenue),
                formatLongMoney(bucket.pendingValue)
        ));
    }

    private void showExportTaxReportDialog() {
        View view = getLayoutInflater().inflate(R.layout.dialog_export_tax_report, null);
        EditText etBusinessName = view.findViewById(R.id.et_tax_business_name);
        EditText etTaxCode = view.findViewById(R.id.et_tax_code);
        Spinner spinnerPeriod = view.findViewById(R.id.spinner_tax_period);
        Spinner spinnerRegime = view.findViewById(R.id.spinner_tax_regime);
        CheckBox cbIncludePending = view.findViewById(R.id.cb_tax_include_pending);
        TextView tvPreview = view.findViewById(R.id.tv_tax_preview_summary);
        Button btnExportPdf = view.findViewById(R.id.btn_export_pdf);
        Button btnExportCsv = view.findViewById(R.id.btn_export_csv);
        View btnCancel = view.findViewById(R.id.btn_export_cancel);

        etBusinessName.setText(storeHoursManager.getBusinessName());
        etTaxCode.setText(storeHoursManager.getTaxCode());
        cbIncludePending.setChecked(storeHoursManager.isIncludePendingInTax());

        final Period[] periods = {Period.DAY, Period.WEEK, Period.MONTH, Period.YEAR, Period.ALL};
        String[] periodLabels = {
                getString(R.string.tax_period_today),
                getString(R.string.tax_period_week),
                getString(R.string.tax_period_month),
                getString(R.string.tax_period_year),
                getString(R.string.tax_period_all)
        };
        ArrayAdapter<String> periodAdapter = new ArrayAdapter<>(this, android.R.layout.simple_spinner_item, periodLabels);
        periodAdapter.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item);
        spinnerPeriod.setAdapter(periodAdapter);
        int defaultPeriodIdx = 0;
        for (int i = 0; i < periods.length; i++) {
            if (periods[i] == selectedChartPeriod) {
                defaultPeriodIdx = i;
                break;
            }
        }
        spinnerPeriod.setSelection(defaultPeriodIdx);

        final TaxRegime[] regimes = TaxRegime.values();
        String[] regimeLabels = new String[regimes.length];
        TaxRegime savedRegime = TaxRegime.fromName(storeHoursManager.getTaxRegimeName());
        int defaultRegimeIdx = 0;
        for (int i = 0; i < regimes.length; i++) {
            regimeLabels[i] = regimes[i].getDisplayName(this);
            if (regimes[i] == savedRegime) defaultRegimeIdx = i;
        }
        ArrayAdapter<String> regimeAdapter = new ArrayAdapter<>(this, android.R.layout.simple_spinner_item, regimeLabels);
        regimeAdapter.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item);
        spinnerRegime.setAdapter(regimeAdapter);
        spinnerRegime.setSelection(defaultRegimeIdx);

        final TaxReportSummary[] currentSummary = new TaxReportSummary[1];
        Runnable refreshPreview = () -> {
            long now = System.currentTimeMillis();
            Period p = periods[spinnerPeriod.getSelectedItemPosition()];
            TaxRegime r = regimes[spinnerRegime.getSelectedItemPosition()];
            boolean includePending = cbIncludePending.isChecked();
            List<Order> filtered = RevenueAnalytics.filterOrdersForPeriod(cachedAllOrders, p, now);
            String periodDesc = RevenueAnalytics.getPeriodRangeDescription(this, p, now);
            TaxReportSummary summary = TaxReportCalculator.calculate(filtered, r, includePending, periodDesc);
            currentSummary[0] = summary;

            StringBuilder previewText = new StringBuilder(getString(
                    R.string.tax_preview_fmt,
                    periodDesc,
                    summary.declaredOrderCount,
                    summary.completedPaidCount,
                    summary.pendingOrderCount,
                    formatLongMoney(summary.netTaxableRevenue),
                    formatLongMoney(summary.voucherDiscountTotal),
                    formatLongMoney(summary.cashRevenue),
                    formatLongMoney(summary.transferRevenue),
                    formatLongMoney(summary.totalTaxAmount)
            ));
            if (r.isVatInclusive()) {
                previewText.append(getString(R.string.tax_preview_vat_included));
            } else {
                previewText.append(getString(
                        R.string.tax_preview_vat_pit_fmt,
                        formatLongMoney(summary.vatAmount),
                        formatLongMoney(summary.pitAmount)
                ));
            }
            if (!includePending && summary.pendingOrderCount > 0 && summary.declaredOrderCount == 0) {
                previewText.append(getString(
                        R.string.tax_preview_pending_tip_fmt,
                        summary.pendingOrderCount,
                        formatLongMoney(summary.pendingOrderValue)
                ));
            }
            tvPreview.setText(previewText.toString());
        };

        AdapterView.OnItemSelectedListener itemSelected = new AdapterView.OnItemSelectedListener() {
            @Override
            public void onItemSelected(AdapterView<?> parent, View v, int position, long id) {
                refreshPreview.run();
            }

            @Override
            public void onNothingSelected(AdapterView<?> parent) {}
        };
        spinnerPeriod.setOnItemSelectedListener(itemSelected);
        spinnerRegime.setOnItemSelectedListener(itemSelected);
        cbIncludePending.setOnCheckedChangeListener((btn, checked) -> refreshPreview.run());
        refreshPreview.run();

        AlertDialog dialog = new AlertDialog.Builder(this)
                .setView(view)
                .create();
        if (dialog.getWindow() != null) {
            dialog.getWindow().setBackgroundDrawable(new ColorDrawable(Color.TRANSPARENT));
        }

        btnExportPdf.setOnClickListener(v -> {
            String biz = etBusinessName.getText().toString();
            String mst = etTaxCode.getText().toString();
            TaxRegime regime = regimes[spinnerRegime.getSelectedItemPosition()];
            boolean includePending = cbIncludePending.isChecked();
            saveTaxSettings(biz, mst, regime, includePending);

            try {
                TaxReportGenerator.ExportResult result = TaxReportGenerator.generatePdf(
                        this, currentSummary[0], biz, mst, sessionManager.getUsername()
                );
                String msg = result.savedToDownloads
                        ? getString(R.string.tax_pdf_saved_fmt, result.displayFileName)
                        : getString(R.string.tax_pdf_created);
                Toast.makeText(this, msg, Toast.LENGTH_LONG).show();
                dialog.dismiss();
                printPdfReport(result.cacheFile, getString(R.string.tax_print_job));
            } catch (IOException e) {
                Toast.makeText(this, R.string.tax_pdf_err, Toast.LENGTH_SHORT).show();
            }
        });

        btnExportCsv.setOnClickListener(v -> {
            String biz = etBusinessName.getText().toString();
            String mst = etTaxCode.getText().toString();
            TaxRegime regime = regimes[spinnerRegime.getSelectedItemPosition()];
            boolean includePending = cbIncludePending.isChecked();
            saveTaxSettings(biz, mst, regime, includePending);

            try {
                TaxReportGenerator.ExportResult result = TaxReportGenerator.generateCsv(
                        this, currentSummary[0], biz, mst, sessionManager.getUsername()
                );
                String msg = result.savedToDownloads
                        ? getString(R.string.tax_csv_saved_fmt, result.displayFileName)
                        : getString(R.string.tax_csv_created);
                Toast.makeText(this, msg, Toast.LENGTH_LONG).show();
                dialog.dismiss();
                shareReportFile(result.cacheFile, "text/csv", getString(R.string.tax_share_csv));
            } catch (IOException e) {
                Toast.makeText(this, R.string.tax_csv_err, Toast.LENGTH_SHORT).show();
            }
        });

        btnCancel.setOnClickListener(v -> dialog.dismiss());
        dialog.show();
        vhu.edu.vn.utils.DialogHelper.applyCompactDialogWidth(dialog, this, 328);
    }

    private void saveTaxSettings(String biz, String mst, TaxRegime regime, boolean includePending) {
        storeHoursManager.setBusinessName(biz);
        storeHoursManager.setTaxCode(mst);
        storeHoursManager.setTaxRegimeName(regime.name());
        storeHoursManager.setIncludePendingInTax(includePending);
    }

    private void shareReportFile(File file, String mimeType, String chooserTitle) {
        Uri uri = FileProvider.getUriForFile(this, getPackageName() + ".fileprovider", file);
        Intent intent = new Intent(Intent.ACTION_SEND);
        intent.setType(mimeType);
        intent.putExtra(Intent.EXTRA_STREAM, uri);
        intent.putExtra(Intent.EXTRA_SUBJECT, getString(R.string.tax_share_subject));
        intent.addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION);
        startActivity(Intent.createChooser(intent, chooserTitle));
    }

    private void printPdfReport(File pdfFile, String jobName) {
        PrintManager printManager = (PrintManager) getSystemService(Context.PRINT_SERVICE);
        if (printManager == null) return;
        PrintDocumentAdapter adapter = new PrintDocumentAdapter() {
            @Override
            public void onLayout(PrintAttributes oldAttrs, PrintAttributes newAttrs,
                                 CancellationSignal cancellationSignal,
                                 LayoutResultCallback callback, Bundle extras) {
                if (cancellationSignal.isCanceled()) {
                    callback.onLayoutCancelled();
                    return;
                }
                callback.onLayoutFinished(
                        new PrintDocumentInfo.Builder(jobName)
                                .setContentType(PrintDocumentInfo.CONTENT_TYPE_DOCUMENT)
                                .build(),
                        true
                );
            }

            @Override
            public void onWrite(PageRange[] pages, ParcelFileDescriptor destination,
                                CancellationSignal cancellationSignal, WriteResultCallback callback) {
                try (InputStream in = new FileInputStream(pdfFile);
                     OutputStream out = new FileOutputStream(destination.getFileDescriptor())) {
                    byte[] buf = new byte[4096];
                    int len;
                    while ((len = in.read(buf)) > 0) out.write(buf, 0, len);
                    callback.onWriteFinished(new PageRange[]{PageRange.ALL_PAGES});
                } catch (IOException e) {
                    callback.onWriteFailed(e.getMessage());
                }
            }
        };
        printManager.print(jobName, adapter, null);
    }

    private static String formatLongMoney(long amount) {
        return MoneyFormatter.format((int) Math.min(Integer.MAX_VALUE, Math.max(0L, amount)));
    }

    private void confirmDeleteDrink(Drink drink) {
        String displayName = LocaleHelper.translateDrinkName(this, drink.getName());
        DialogHelper.showConfirmDialog(
                this,
                R.drawable.ic_trash_2,
                getString(R.string.admin_drink_delete_title_fmt, displayName),
                getString(R.string.admin_drink_delete_msg),
                getString(R.string.admin_drink_delete_btn),
                getString(R.string.common_cancel),
                true,
                () -> action("adminWrite", btnAddDrink, repo -> repo.drinks.deleteDrink(drink.getId()), success -> {
                    if (success) {
                        Toast.makeText(this, R.string.admin_drink_menu_updated, Toast.LENGTH_SHORT).show();
                        loadDrinks();
                    } else {
                        Toast.makeText(this, R.string.admin_drink_delete_err, Toast.LENGTH_SHORT).show();
                    }
                })
        );
    }
}
