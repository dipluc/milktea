package vhu.edu.vn;

import android.content.res.ColorStateList;
import android.graphics.Color;
import android.graphics.Paint;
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
import vhu.edu.vn.utils.LocaleHelper;
import vhu.edu.vn.utils.MoneyFormatter;
import vhu.edu.vn.utils.SessionManager;

public class DrinkDetailActivity extends vhu.edu.vn.ui.common.BaseActivity {

    private ImageView btnBack;
    private TextView tvTopTitle;
    private TextView tvTopCategory;
    private ImageView imgDrink;
    private ImageView btnFavoriteDetail;
    private TextView tvBadge;
    private TextView tvDrinkName;
    private TextView tvDrinkDesc;
    private TextView tvBasePrice;
    private TextView tvOriginalPriceDetail;
    private TextView tvBasePriceSuffix;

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
    private View layoutCalcDealDiscount;
    private TextView tvCalcDealLabel;
    private TextView tvCalcDealAmount;
    private TextView tvCalcSizeLabel;
    private TextView tvCalcSizePrice;
    private TextView tvCalcToppingLabel;
    private TextView tvCalcToppingPrice;
    private TextView tvCalcUnitTotal;
    private TextView tvCalcFormula;
    private TextView tvCalcTotal;
    private Button btnAddToCart;

    private SessionManager sessionManager;

    private Bundle restored;
    private long editingCartId = -1;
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
        if (!requireLogin()) return;
        restored = savedInstanceState;
        if (restored != null) {
            currentSize=restored.getString("size","S"); currentSugar=restored.getInt("sugar",50);
            currentIce=restored.getInt("ice",70); currentQuantity=restored.getInt("quantity",1);
            for (long id : restored.getLongArray("toppings")) selectedToppingIds.add(id);
        }
        vhu.edu.vn.databinding.ActivityDrinkDetailBinding binding = vhu.edu.vn.databinding.ActivityDrinkDetailBinding.inflate(getLayoutInflater());
        setContentView(binding.getRoot());

        sessionManager = new SessionManager(this);
        sessionManager.applyTheme();


        initViews();
        loadDrinkData();
        setupListeners();
        watch("saveCart",true,(Long id) -> finish());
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
        tvOriginalPriceDetail = findViewById(R.id.tv_original_price_detail);
        tvBasePriceSuffix = findViewById(R.id.tv_base_price_suffix);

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
        layoutCalcDealDiscount = findViewById(R.id.layout_calc_deal_discount);
        tvCalcDealLabel = findViewById(R.id.tv_calc_deal_label);
        tvCalcDealAmount = findViewById(R.id.tv_calc_deal_amount);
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

    private static final class DetailData {
        Drink drink; List<Topping> toppings; CartItem cartItem;
    }
    private void loadDrinkData() {
        long drinkId=getIntent().getLongExtra("drink_id",-1);
        long userId=sessionManager.getUserId();
        editingCartId=getIntent().getLongExtra("cart_item_id",-1);
        long cartId=editingCartId;
        btnAddToCart.setEnabled(false);
        load("detail", repo -> {
            DetailData result=new DetailData();
            result.drink=repo.drinks.getDrinkById(drinkId,userId);
            result.toppings=repo.toppings.getAllToppings();
            result.cartItem=cartId>0?repo.cart.getCartItem(cartId,userId):null;
            return result;
        }, data -> {
            if(data.drink==null || (editingCartId>0 && data.cartItem==null)) {
                message(getString(R.string.detail_not_found)); finish(); return;
            }
            currentDrink=data.drink; toppingList=data.toppings;
            if(restored==null && data.cartItem!=null) {
                CartItem item=data.cartItem;
                currentSize=item.getSize(); currentSugar=item.getSugar(); currentIce=item.getIce(); currentQuantity=item.getQuantity();
                selectedToppingIds.clear();
                String ids=vhu.edu.vn.domain.CartRules.normalizeToppings(item.getToppingIds());
                if(!ids.isEmpty()) for(String id:ids.split(",")) selectedToppingIds.add(Long.parseLong(id));
                etNote.setText(item.getNote());
            } else if(restored!=null) etNote.setText(restored.getString("note",""));
            tvQuantity.setText(String.valueOf(currentQuantity));
            String localizedName = LocaleHelper.translateDrinkName(this, currentDrink.getName());
            tvDrinkName.setText(localizedName); tvTopTitle.setText(localizedName);
            if (tvTopCategory != null) {
                tvTopCategory.setText(getString(R.string.detail_subtitle_fmt,
                        LocaleHelper.translateCategory(this, categoryNameForId(currentDrink.getCategoryId()))));
            }
            tvDrinkDesc.setText(LocaleHelper.translateDrinkDesc(this, currentDrink.getDescription()));
            if (currentDrink.hasDiscount()) {
                tvBasePrice.setText(MoneyFormatter.format(currentDrink.getDiscountedBasePrice()));
                tvBasePrice.setTextColor(Color.parseColor("#FFB84053"));
                if (tvOriginalPriceDetail != null) {
                    tvOriginalPriceDetail.setText(MoneyFormatter.format(currentDrink.getBasePrice()));
                    tvOriginalPriceDetail.setPaintFlags(tvOriginalPriceDetail.getPaintFlags() | Paint.STRIKE_THRU_TEXT_FLAG);
                    tvOriginalPriceDetail.setVisibility(View.VISIBLE);
                }
                if (tvBasePriceSuffix != null) {
                    tvBasePriceSuffix.setText(R.string.detail_deal_suffix);
                }
                if (tvBadge != null) {
                    tvBadge.setText(getString(R.string.detail_deal_hot_badge_fmt, currentDrink.getDiscountPercent()));
                    tvBadge.setTextColor(Color.WHITE);
                    androidx.core.view.ViewCompat.setBackgroundTintList(
                            tvBadge, ColorStateList.valueOf(Color.parseColor("#FFB84053"))
                    );
                }
            } else {
                tvBasePrice.setText(MoneyFormatter.format(currentDrink.getBasePrice()));
                tvBasePrice.setTextColor(Color.parseColor("#FF087F90"));
                if (tvOriginalPriceDetail != null) {
                    tvOriginalPriceDetail.setPaintFlags(tvOriginalPriceDetail.getPaintFlags() & ~Paint.STRIKE_THRU_TEXT_FLAG);
                    tvOriginalPriceDetail.setVisibility(View.GONE);
                }
                if (tvBasePriceSuffix != null) {
                    tvBasePriceSuffix.setText(R.string.detail_base_suffix);
                }
                if (tvBadge != null) {
                    tvBadge.setText(R.string.detail_bestseller_badge);
                    tvBadge.setTextColor(Color.parseColor("#FF087F90"));
                    androidx.core.view.ViewCompat.setBackgroundTintList(tvBadge, null);
                }
            }
            DrinkAdapter.bindDrinkImage(currentDrink.getImageUri(),imgDrink);
            updateFavoriteIcon(); setupToppings(); updateSizeBoxStyles();
            for(int i=0;i<PERCENT_LEVELS.length;i++) {
                if(PERCENT_LEVELS[i]==currentSugar) updateSegmentedStyle(sugarButtons,i);
                if(PERCENT_LEVELS[i]==currentIce) updateSegmentedStyle(iceButtons,i);
            }
            calculatePrice();
            btnAddToCart.setEnabled(currentDrink.isAvailable());
            if(!currentDrink.isAvailable()) btnAddToCart.setText(R.string.detail_out_of_stock);
        });
    }

    private String categoryNameForId(long catId) {
        if (catId == 2) return "Trà trái cây";
        if (catId == 3) return "Cà phê";
        if (catId == 4) return "Đá xay";
        if (catId == 5) return "Topping & Ăn vặt";
        return "Trà sữa";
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
            cb.setText(LocaleHelper.translateTopping(this, topping.getName()));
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

            cb.setChecked(selectedToppingIds.contains(topping.getId()));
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
                    Toast.makeText(this, R.string.detail_login_to_fav, Toast.LENGTH_SHORT).show();
                    return;
                }

                if(currentDrink==null) return;
                long id=currentDrink.getId();
                action("favorite",btnFavoriteDetail,repo -> repo.favorites.toggleFavorite(userId,id), favorite -> {
                    currentDrink.setFavorite(favorite); updateFavoriteIcon();
                });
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
                Toast.makeText(this, R.string.detail_max_qty_toast, Toast.LENGTH_SHORT).show();
            }
        });

        // Add to Cart Button
        vhu.edu.vn.utils.UIUtils.setSingleClickListener(btnAddToCart, v -> handleAddToCart());
    }

    private void calculatePrice() {
        int originalBase = currentDrink != null ? currentDrink.getBasePrice() : 35000;
        int base = currentDrink != null ? currentDrink.getDiscountedBasePrice() : 35000;
        int dealSaved = Math.max(0, originalBase - base);
        int sizeExtra = CartDAO.getSizeExtraPrice(currentSize);

        int toppingTotal = 0;
        List<String> toppingNames = new ArrayList<>();
        for (Topping t : toppingList) {
            if (selectedToppingIds.contains(t.getId())) {
                toppingTotal += t.getPrice();
                toppingNames.add(LocaleHelper.translateTopping(this, t.getName()));
            }
        }

        int unitPrice = vhu.edu.vn.domain.Pricing.unitPrice(base, currentSize, toppingTotal);
        int lineTotal = vhu.edu.vn.domain.Pricing.lineTotal(unitPrice, currentQuantity);

        tvCalcBase.setText(MoneyFormatter.format(originalBase));
        if (layoutCalcDealDiscount != null) {
            if (currentDrink != null && currentDrink.hasDiscount()) {
                layoutCalcDealDiscount.setVisibility(View.VISIBLE);
                if (tvCalcDealLabel != null) {
                    tvCalcDealLabel.setText(getString(R.string.detail_calc_deal_fmt, currentDrink.getDiscountPercent()));
                }
                if (tvCalcDealAmount != null) {
                    tvCalcDealAmount.setText("-" + MoneyFormatter.format(dealSaved));
                }
            } else {
                layoutCalcDealDiscount.setVisibility(View.GONE);
            }
        }
        tvCalcSizeLabel.setText(getString(R.string.detail_calc_size_fmt, currentSize));
        tvCalcSizePrice.setText(MoneyFormatter.formatWithSign(sizeExtra));

        if (!toppingNames.isEmpty()) {
            tvCalcToppingLabel.setText(String.join(", ", toppingNames));
        } else {
            tvCalcToppingLabel.setText(R.string.detail_calc_topping_label);
        }
        tvCalcToppingPrice.setText(MoneyFormatter.formatWithSign(toppingTotal));

        if (tvCalcUnitTotal != null) {
            tvCalcUnitTotal.setText(MoneyFormatter.format(unitPrice));
        }

        tvCalcFormula.setText(getString(R.string.detail_calc_formula_fmt, MoneyFormatter.format(unitPrice), currentQuantity));
        tvCalcTotal.setText(MoneyFormatter.format(lineTotal));

        btnAddToCart.setText(getString(
                editingCartId > 0 ? R.string.detail_save_changes_fmt : R.string.detail_add_to_cart_fmt,
                MoneyFormatter.format(lineTotal)
        ));
    }

    private void handleAddToCart() {
        if(currentDrink==null || !currentDrink.isAvailable()) { message(getString(R.string.detail_out_of_stock)); return; }
        long userId=sessionManager.getUserId();
        String ids=selectedToppingIds.stream().sorted().map(String::valueOf).collect(java.util.stream.Collectors.joining(","));
        CartItem item=new CartItem(editingCartId,userId,currentDrink.getId(),currentSize,currentSugar,currentIce,ids,currentQuantity,etNote.getText().toString().trim());
        boolean editing=editingCartId>0;
        action("saveCart",btnAddToCart,repo -> editing?repo.cart.updateItem(item):repo.cart.addToCart(item), id -> {
            message(getString(editing?R.string.detail_updated_cart:R.string.detail_added_cart)); finish();
        });
    }
    @Override protected void onSaveInstanceState(Bundle out) {
        out.putString("size",currentSize); out.putInt("sugar",currentSugar); out.putInt("ice",currentIce);
        out.putInt("quantity",currentQuantity); out.putString("note",etNote.getText().toString());
        out.putLongArray("toppings",selectedToppingIds.stream().mapToLong(Long::longValue).toArray());
        super.onSaveInstanceState(out);
    }
}
