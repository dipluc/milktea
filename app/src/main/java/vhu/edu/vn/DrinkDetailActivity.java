package vhu.edu.vn;

import android.content.Intent;
import android.graphics.Color;
import android.graphics.drawable.GradientDrawable;
import android.os.Bundle;
import android.view.Gravity;
import android.view.View;
import android.widget.Button;
import android.widget.CheckBox;
import android.widget.EditText;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

import vhu.edu.vn.adapters.DrinkAdapter;
import vhu.edu.vn.dao.CartDAO;
import vhu.edu.vn.dao.DrinkDAO;
import vhu.edu.vn.dao.FavoriteDAO;
import vhu.edu.vn.dao.ToppingDAO;
import vhu.edu.vn.models.CartItem;
import vhu.edu.vn.models.Drink;
import vhu.edu.vn.models.Topping;
import vhu.edu.vn.utils.MoneyFormatter;
import vhu.edu.vn.utils.SessionManager;

public class DrinkDetailActivity extends AppCompatActivity {

    private ImageView btnBack;
    private TextView tvTopTitle;
    private TextView tvTopCategory;
    private ImageView imgDrink;
    private ImageView btnFavoriteDetail;
    private TextView tvBadge;
    private TextView tvDrinkName;
    private TextView tvDrinkDesc;
    private TextView tvBasePrice;

    private View btnSizeS;
    private View btnSizeM;
    private View btnSizeL;
    private TextView tvSizeSName, tvSizeSPrice;
    private TextView tvSizeMName, tvSizeMPrice;
    private TextView tvSizeLName, tvSizeLPrice;

    private LinearLayout layoutSugarButtons;
    private LinearLayout layoutIceButtons;
    private LinearLayout layoutToppings;

    private ImageView btnMinus;
    private TextView tvQuantity;
    private ImageView btnPlus;
    private EditText etNote;

    private TextView tvCalcBase;
    private TextView tvCalcSizeLabel;
    private TextView tvCalcSizePrice;
    private TextView tvCalcToppingLabel;
    private TextView tvCalcToppingPrice;
    private TextView tvCalcUnitTotal;
    private TextView tvCalcFormula;
    private TextView tvCalcTotal;
    private Button btnAddToCart;

    private DrinkDAO drinkDAO;
    private FavoriteDAO favoriteDAO;
    private ToppingDAO toppingDAO;
    private CartDAO cartDAO;
    private SessionManager sessionManager;

    private Drink currentDrink;
    private List<Topping> toppingList = new ArrayList<>();
    private final Set<Long> selectedToppingIds = new HashSet<>();

    private String currentSize = "S";
    private int currentSugar = 50;
    private int currentIce = 70;
    private int currentQuantity = 1;

    private final int[] PERCENT_LEVELS = {0, 30, 50, 70, 100};
    private final TextView[] sugarButtons = new TextView[5];
    private final TextView[] iceButtons = new TextView[5];

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_drink_detail);

        sessionManager = new SessionManager(this);
        sessionManager.applyTheme();

        drinkDAO = new DrinkDAO(this);
        favoriteDAO = new FavoriteDAO(this);
        toppingDAO = new ToppingDAO(this);
        cartDAO = new CartDAO(this);

        initViews();
        loadDrinkData();
        setupListeners();
    }

    private void initViews() {
        btnBack = findViewById(R.id.arrow_left);
        tvTopTitle = findViewById(R.id.tv_top_title);
        tvTopCategory = findViewById(R.id.tv_top_category);
        imgDrink = findViewById(R.id.img_drink_detail);
        btnFavoriteDetail = findViewById(R.id.btn_favorite_detail);
        tvBadge = findViewById(R.id.tv_badge);
        tvDrinkName = findViewById(R.id.tv_drink_name);
        tvDrinkDesc = findViewById(R.id.tv_drink_desc);
        tvBasePrice = findViewById(R.id.tv_base_price);

        btnSizeS = findViewById(R.id.btn_size_s);
        btnSizeM = findViewById(R.id.btn_size_m);
        btnSizeL = findViewById(R.id.btn_size_l);
        tvSizeSName = findViewById(R.id.tv_size_s_name);
        tvSizeSPrice = findViewById(R.id.tv_size_s_price);
        tvSizeMName = findViewById(R.id.tv_size_m_name);
        tvSizeMPrice = findViewById(R.id.tv_size_m_price);
        tvSizeLName = findViewById(R.id.tv_size_l_name);
        tvSizeLPrice = findViewById(R.id.tv_size_l_price);

        layoutSugarButtons = findViewById(R.id.layout_sugar_buttons);
        layoutIceButtons = findViewById(R.id.layout_ice_buttons);
        layoutToppings = findViewById(R.id.layout_toppings);

        btnMinus = findViewById(R.id.btn_detail_minus);
        tvQuantity = findViewById(R.id.tv_detail_quantity);
        btnPlus = findViewById(R.id.btn_detail_plus);
        etNote = findViewById(R.id.et_drink_note);

        tvCalcBase = findViewById(R.id.tv_calc_base);
        tvCalcSizeLabel = findViewById(R.id.tv_calc_size_label);
        tvCalcSizePrice = findViewById(R.id.tv_calc_size_price);
        tvCalcToppingLabel = findViewById(R.id.tv_calc_topping_label);
        tvCalcToppingPrice = findViewById(R.id.tv_calc_topping_price);
        tvCalcUnitTotal = findViewById(R.id.tv_calc_unit_total);
        tvCalcFormula = findViewById(R.id.tv_calc_formula);
        tvCalcTotal = findViewById(R.id.tv_calc_total);
        btnAddToCart = findViewById(R.id.btn_add_to_cart);

        setupSegmentedButtons(layoutSugarButtons, sugarButtons, true);
        setupSegmentedButtons(layoutIceButtons, iceButtons, false);
    }

    private void setupSegmentedButtons(LinearLayout container, TextView[] buttons, boolean isSugar) {
        if (container == null) return;

        if (container.getChildCount() == PERCENT_LEVELS.length) {
            for (int i = 0; i < PERCENT_LEVELS.length; i++) {
                final int index = i;
                final int val = PERCENT_LEVELS[i];
                View child = container.getChildAt(i);
                if (child instanceof TextView) {
                    TextView tv = (TextView) child;
                    buttons[i] = tv;
                    tv.setOnClickListener(v -> {
                        if (isSugar) {
                            currentSugar = val;
                            updateSegmentedStyle(buttons, index);
                        } else {
                            currentIce = val;
                            updateSegmentedStyle(buttons, index);
                        }
                    });
                }
            }
            int defaultIndex = isSugar ? 2 : 3;
            updateSegmentedStyle(buttons, defaultIndex);
            return;
        }

        container.removeAllViews();
        for (int i = 0; i < PERCENT_LEVELS.length; i++) {
            final int index = i;
            final int val = PERCENT_LEVELS[i];

            TextView tv = new TextView(this);
            tv.setText(val + "%");
            tv.setTextSize(13);
            tv.setGravity(Gravity.CENTER);
            tv.setTypeface(null, android.graphics.Typeface.BOLD);

            LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.MATCH_PARENT, 1f);
            if (i < PERCENT_LEVELS.length - 1) {
                lp.setMargins(0, 0, 8, 0);
            }
            tv.setLayoutParams(lp);

            tv.setOnClickListener(v -> {
                if (isSugar) {
                    currentSugar = val;
                    updateSegmentedStyle(buttons, index);
                } else {
                    currentIce = val;
                    updateSegmentedStyle(buttons, index);
                }
            });

            buttons[i] = tv;
            container.addView(tv);
        }

        int defaultIndex = isSugar ? 2 : 3; // 50% for sugar, 70% for ice
        updateSegmentedStyle(buttons, defaultIndex);
    }

    private void updateSegmentedStyle(TextView[] buttons, int selectedIndex) {
        float density = getResources().getDisplayMetrics().density;
        for (int i = 0; i < buttons.length; i++) {
            TextView tv = buttons[i];
            if (tv == null) continue;
            GradientDrawable gd = new GradientDrawable();
            gd.setCornerRadius(14 * density);

            if (i == selectedIndex) {
                gd.setColor(Color.parseColor("#FF087F90"));
                gd.setStroke(0, Color.TRANSPARENT);
                tv.setTextColor(Color.WHITE);
            } else {
                gd.setColor(Color.WHITE);
                gd.setStroke((int) (1.5f * density), Color.parseColor("#FFE0E9ED"));
                tv.setTextColor(Color.parseColor("#FF182F38"));
            }
            tv.setBackground(gd);
        }
    }

    private void loadDrinkData() {
        long drinkId = getIntent().getLongExtra("drink_id", 1L);
        long userId = sessionManager.getUserId();
        currentDrink = drinkDAO.getDrinkById(drinkId, userId);

        if (currentDrink == null) {
            currentDrink = new Drink(1, 1, "Trà sữa trân châu", "Trà đen thơm • sữa béo dịu", 35000, "img_tra_sua_tran_chau", 1);
        }

        tvDrinkName.setText(currentDrink.getName());
        tvDrinkDesc.setText(currentDrink.getDescription());
        tvBasePrice.setText(MoneyFormatter.format(currentDrink.getBasePrice()));
        tvTopTitle.setText(currentDrink.getName());

        DrinkAdapter.bindDrinkImage(currentDrink.getImageUri(), imgDrink);
        updateFavoriteIcon();

        setupToppings();
        updateSizeBoxStyles();
        calculatePrice();
    }

    private void updateFavoriteIcon() {
        if (btnFavoriteDetail == null || currentDrink == null) return;
        if (currentDrink.isFavorite()) {
            btnFavoriteDetail.setColorFilter(Color.parseColor("#FFB84053"));
        } else {
            btnFavoriteDetail.setColorFilter(Color.parseColor("#FFACC0CA"));
        }
    }

    private void updateSizeBoxStyles() {
        if (btnSizeS == null || btnSizeM == null || btnSizeL == null) return;

        // Size S
        if ("S".equals(currentSize)) {
            btnSizeS.setBackgroundResource(R.drawable.bg_rounded_size_box_selected);
            tvSizeSName.setTextColor(Color.parseColor("#FF087F90"));
            tvSizeSPrice.setTextColor(Color.parseColor("#FF087F90"));
        } else {
            btnSizeS.setBackgroundResource(R.drawable.bg_rounded_size_box);
            tvSizeSName.setTextColor(Color.parseColor("#FF182F38"));
            tvSizeSPrice.setTextColor(Color.parseColor("#FF667B84"));
        }

        // Size M
        if ("M".equals(currentSize)) {
            btnSizeM.setBackgroundResource(R.drawable.bg_rounded_size_box_selected);
            tvSizeMName.setTextColor(Color.parseColor("#FF087F90"));
            tvSizeMPrice.setTextColor(Color.parseColor("#FF087F90"));
        } else {
            btnSizeM.setBackgroundResource(R.drawable.bg_rounded_size_box);
            tvSizeMName.setTextColor(Color.parseColor("#FF182F38"));
            tvSizeMPrice.setTextColor(Color.parseColor("#FF667B84"));
        }

        // Size L
        if ("L".equals(currentSize)) {
            btnSizeL.setBackgroundResource(R.drawable.bg_rounded_size_box_selected);
            tvSizeLName.setTextColor(Color.parseColor("#FF087F90"));
            tvSizeLPrice.setTextColor(Color.parseColor("#FF087F90"));
        } else {
            btnSizeL.setBackgroundResource(R.drawable.bg_rounded_size_box);
            tvSizeLName.setTextColor(Color.parseColor("#FF182F38"));
            tvSizeLPrice.setTextColor(Color.parseColor("#FF667B84"));
        }
    }

    private void setupToppings() {
        toppingList = toppingDAO.getAllToppings();
        layoutToppings.removeAllViews();

        for (int i = 0; i < toppingList.size(); i++) {
            Topping topping = toppingList.get(i);
            LinearLayout row = new LinearLayout(this);
            row.setOrientation(LinearLayout.HORIZONTAL);
            row.setPadding(0, 12, 0, 12);
            row.setGravity(Gravity.CENTER_VERTICAL);
            row.setClickable(true);
            row.setFocusable(true);

            CheckBox cb = new CheckBox(this);
            cb.setText(topping.getName());
            cb.setTextSize(14);
            cb.setTextColor(Color.parseColor("#FF182F38"));
            cb.setButtonTintList(android.content.res.ColorStateList.valueOf(Color.parseColor("#FF087F90")));

            LinearLayout.LayoutParams cbParams = new LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f);
            row.addView(cb, cbParams);

            TextView tvPrice = new TextView(this);
            tvPrice.setText("+" + MoneyFormatter.format(topping.getPrice()));
            tvPrice.setTextSize(13);
            tvPrice.setTextColor(Color.parseColor("#FF667B84"));
            row.addView(tvPrice);

            cb.setOnCheckedChangeListener((buttonView, isChecked) -> {
                if (isChecked) {
                    selectedToppingIds.add(topping.getId());
                } else {
                    selectedToppingIds.remove(topping.getId());
                }
                calculatePrice();
            });

            row.setOnClickListener(v -> cb.setChecked(!cb.isChecked()));

            layoutToppings.addView(row);

            if (i < toppingList.size() - 1) {
                View divider = new View(this);
                LinearLayout.LayoutParams divParams = new LinearLayout.LayoutParams(
                        LinearLayout.LayoutParams.MATCH_PARENT, 1);
                divParams.setMargins(0, 2, 0, 2);
                divider.setLayoutParams(divParams);
                divider.setBackgroundColor(Color.parseColor("#FFE0E9ED"));
                layoutToppings.addView(divider);
            }
        }
    }

    private void setupListeners() {
        btnBack.setOnClickListener(v -> finish());

        if (btnFavoriteDetail != null) {
            btnFavoriteDetail.setOnClickListener(v -> {
                long userId = sessionManager.getUserId();
                if (userId <= 0) {
                    Toast.makeText(this, "Vui lòng đăng nhập để yêu thích món", Toast.LENGTH_SHORT).show();
                    return;
                }

                boolean isFavNow = favoriteDAO.toggleFavorite(userId, currentDrink.getId());
                currentDrink.setFavorite(isFavNow);
                if (isFavNow) {
                    Toast.makeText(this, "Đã thêm vào món yêu thích!", Toast.LENGTH_SHORT).show();
                } else {
                    Toast.makeText(this, "Đã bỏ khỏi món yêu thích!", Toast.LENGTH_SHORT).show();
                }
                updateFavoriteIcon();
            });
        }

        // Size Box Click Listeners
        if (btnSizeS != null) {
            btnSizeS.setOnClickListener(v -> {
                currentSize = "S";
                updateSizeBoxStyles();
                calculatePrice();
            });
        }
        if (btnSizeM != null) {
            btnSizeM.setOnClickListener(v -> {
                currentSize = "M";
                updateSizeBoxStyles();
                calculatePrice();
            });
        }
        if (btnSizeL != null) {
            btnSizeL.setOnClickListener(v -> {
                currentSize = "L";
                updateSizeBoxStyles();
                calculatePrice();
            });
        }

        // Quantity Minus
        btnMinus.setOnClickListener(v -> {
            if (currentQuantity > 1) {
                currentQuantity--;
                tvQuantity.setText(String.valueOf(currentQuantity));
                calculatePrice();
            }
        });

        // Quantity Plus
        btnPlus.setOnClickListener(v -> {
            if (currentQuantity < 20) {
                currentQuantity++;
                tvQuantity.setText(String.valueOf(currentQuantity));
                calculatePrice();
            } else {
                Toast.makeText(this, "Số lượng tối đa mỗi lần là 20 ly", Toast.LENGTH_SHORT).show();
            }
        });

        // Add to Cart Button
        vhu.edu.vn.utils.UIUtils.setSingleClickListener(btnAddToCart, v -> handleAddToCart());
    }

    private void calculatePrice() {
        int base = currentDrink != null ? currentDrink.getBasePrice() : 35000;
        int sizeExtra = CartDAO.getSizeExtraPrice(currentSize);

        int toppingTotal = 0;
        List<String> toppingNames = new ArrayList<>();
        for (Topping t : toppingList) {
            if (selectedToppingIds.contains(t.getId())) {
                toppingTotal += t.getPrice();
                toppingNames.add(t.getName());
            }
        }

        int unitPrice = base + sizeExtra + toppingTotal;
        int lineTotal = unitPrice * currentQuantity;

        tvCalcBase.setText(MoneyFormatter.format(base));
        tvCalcSizeLabel.setText("Size " + currentSize);
        tvCalcSizePrice.setText(MoneyFormatter.formatWithSign(sizeExtra));

        if (!toppingNames.isEmpty()) {
            tvCalcToppingLabel.setText(String.join(", ", toppingNames));
        } else {
            tvCalcToppingLabel.setText("Topping thêm");
        }
        tvCalcToppingPrice.setText(MoneyFormatter.formatWithSign(toppingTotal));

        if (tvCalcUnitTotal != null) {
            tvCalcUnitTotal.setText(MoneyFormatter.format(unitPrice));
        }

        tvCalcFormula.setText(currentQuantity + " ly × " + MoneyFormatter.format(unitPrice));
        tvCalcTotal.setText(MoneyFormatter.format(lineTotal));

        btnAddToCart.setText("Thêm vào giỏ • " + MoneyFormatter.format(lineTotal));
    }

    private void handleAddToCart() {
        long userId = sessionManager.getUserId();
        if (userId <= 0) {
            Toast.makeText(this, "Vui lòng đăng nhập để thêm món vào giỏ", Toast.LENGTH_SHORT).show();
            return;
        }

        List<String> idStrs = new ArrayList<>();
        for (Long id : selectedToppingIds) {
            idStrs.add(String.valueOf(id));
        }
        String toppingIdsJoined = String.join(",", idStrs);
        String note = etNote.getText().toString().trim();

        CartItem item = new CartItem(
                0, userId, currentDrink.getId(), currentSize, currentSugar, currentIce, toppingIdsJoined, currentQuantity, note
        );

        long result = cartDAO.addToCart(item);
        if (result > 0) {
            Toast.makeText(this, "Đã thêm " + currentQuantity + " ly " + currentDrink.getName() + " vào giỏ!", Toast.LENGTH_SHORT).show();
            finish();
        } else {
            Toast.makeText(this, "Không thể thêm vào giỏ, vui lòng thử lại!", Toast.LENGTH_SHORT).show();
        }
    }
}
