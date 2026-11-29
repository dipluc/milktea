package vhu.edu.vn;

import android.content.Intent;
import android.graphics.Color;
import android.os.Bundle;
import android.text.Editable;
import android.text.TextWatcher;
import android.view.MenuItem;
import android.view.View;
import android.widget.Button;
import android.widget.EditText;
import android.widget.GridView;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.ListView;
import android.widget.PopupMenu;
import android.widget.TextView;
import android.widget.Toast;

import androidx.activity.EdgeToEdge;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.graphics.Insets;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowInsetsCompat;

import java.util.ArrayList;
import java.util.List;

import vhu.edu.vn.adapters.CategoryAdapter;
import vhu.edu.vn.adapters.DrinkAdapter;
import vhu.edu.vn.utils.MenuDialogHelper;
import vhu.edu.vn.dao.CartDAO;
import vhu.edu.vn.dao.CategoryDAO;
import vhu.edu.vn.dao.DrinkDAO;
import vhu.edu.vn.dao.FavoriteDAO;
import vhu.edu.vn.models.CartItem;
import vhu.edu.vn.models.Category;
import vhu.edu.vn.models.Drink;
import vhu.edu.vn.utils.SessionManager;
import vhu.edu.vn.utils.StoreHoursManager;
import vhu.edu.vn.utils.UIUtils;

public class MainActivity extends vhu.edu.vn.ui.common.BaseActivity {

    private TextView tvGreeting;
    private ImageView btnMenu;
    private EditText etSearch;
    private ImageView btnClearSearch;
    private View bannerSignature;
    private GridView gridCategories;
    private TextView tvDrinksHeader;
    private TextView tvDrinksSubheader;
    private LinearLayout btnFilterDealHot;
    private TextView tvFilterDealLabel;
    private LinearLayout btnFilterFavorite;
    private ImageView imgFilterHeart;
    private TextView tvFilterLabel;
    private View layoutEmptyDrinks;
    private ListView lvDrinks;

    private vhu.edu.vn.ui.common.BottomNavController bottomNav;

    private SessionManager sessionManager;

    private CategoryAdapter categoryAdapter;
    private DrinkAdapter drinkAdapter;

    private List<Category> categoryList = new ArrayList<>();
    private List<Drink> drinkList = new ArrayList<>();

    private long selectedCategoryId = -1;
    private boolean onlyFavorites = false;
    private boolean onlyDealHot = false;
    private String currentSearchQuery = "";

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);

        sessionManager = new SessionManager(this);
        // Theme đã được áp dụng trong BaseActivity.onCreate, không gọi lại ở đây.

        if (!sessionManager.isLoggedIn()) {
            startActivity(new Intent(MainActivity.this, LoginActivity.class));
            finish();
            return;
        }

        if (sessionManager.isAdmin()) {
            startActivity(new Intent(MainActivity.this, ManageDrinkActivity.class));
            finish();
            return;
        }

        vhu.edu.vn.databinding.ActivityMainBinding binding = vhu.edu.vn.databinding.ActivityMainBinding.inflate(getLayoutInflater());
        setContentView(binding.getRoot());

        initDAOs();
        initViews();
        setupGreeting();
        setupStoreHoursBanner();
        setupCategories();
        setupDrinksList();
        setupSearch();
        setupFilterFavorites();
        setupBottomNav();
        setupTopMenu();
    }

    private void initDAOs() {}

    private void initViews() {
        tvGreeting = findViewById(R.id.tv_greeting);
        btnMenu = findViewById(R.id.btn_menu);
        etSearch = findViewById(R.id.et_search);
        btnClearSearch = findViewById(R.id.btn_clear_search);
        bannerSignature = findViewById(R.id.banner_signature);
        gridCategories = findViewById(R.id.grid_categories);
        tvDrinksHeader = findViewById(R.id.tv_drinks_header);
        tvDrinksSubheader = findViewById(R.id.tv_drinks_subheader);
        btnFilterDealHot = findViewById(R.id.btn_filter_deal_hot);
        tvFilterDealLabel = findViewById(R.id.tv_filter_deal_label);
        btnFilterFavorite = findViewById(R.id.btn_filter_favorite);
        imgFilterHeart = findViewById(R.id.img_filter_heart);
        tvFilterLabel = findViewById(R.id.tv_filter_label);
        layoutEmptyDrinks = findViewById(R.id.layout_empty_drinks);
        lvDrinks = findViewById(R.id.lv_drinks);

        Button btnResetSearch = findViewById(R.id.btn_reset_search);
        if (btnResetSearch != null) {
            btnResetSearch.setOnClickListener(v -> {
                etSearch.setText("");
                currentSearchQuery = "";
                selectedCategoryId = -1;
                onlyFavorites = false;
                onlyDealHot = false;
                if (categoryAdapter != null) {
                    categoryAdapter.setSelectedCategoryId(-1);
                }
                updateFilterChipStyles();
                loadDrinks();
            });
        }

    }

    private void setupGreeting() {
        String fullName = sessionManager.getFullName();
        String firstName = fullName;
        if (fullName.contains(" ")) {
            String[] parts = fullName.split(" ");
            firstName = parts[parts.length - 1];
        }
        tvGreeting.setText(getString(R.string.main_greeting_fmt, firstName));
    }

    private void setupStoreHoursBanner() {
        TextView tvStoreHours = findViewById(R.id.tv_store_hours_subtitle);
        if (tvStoreHours == null) return;
        StoreHoursManager storeHoursManager = new StoreHoursManager(this);
        boolean open = storeHoursManager.isOpenNow();
        String range = storeHoursManager.getOpenTimeLabel() + "–" + storeHoursManager.getCloseTimeLabel();
        if (open) {
            tvStoreHours.setText(getString(R.string.main_store_hours_open_fmt, range));
            tvStoreHours.setTextColor(Color.parseColor("#FF667B84"));
        } else {
            tvStoreHours.setText(getString(R.string.store_closed_schedule_short_fmt, storeHoursManager.getOpenTimeLabel()));
            tvStoreHours.setTextColor(Color.parseColor("#FFB84053"));
        }
    }

    private void setupCategories() {
        categoryList = new ArrayList<>();
        categoryAdapter = new CategoryAdapter(this, categoryList);
        gridCategories.setAdapter(categoryAdapter);
        load("categories", repo -> repo.categories.getAllCategories(), categories -> {
            categoryList.clear(); categoryList.addAll(categories); categoryAdapter.notifyDataSetChanged();
            UIUtils.setGridViewHeightBasedOnChildren(gridCategories, 3);
        });
        UIUtils.setGridViewHeightBasedOnChildren(gridCategories, 3);

        gridCategories.setOnItemClickListener((parent, view, position, id) -> {
            Category cat = categoryList.get(position);
            if (selectedCategoryId == cat.getId()) {
                selectedCategoryId = -1; // Deselect
            } else {
                selectedCategoryId = cat.getId();
            }
            categoryAdapter.setSelectedCategoryId(selectedCategoryId);
            loadDrinks();
        });
    }

    private void setupDrinksList() {
        drinkAdapter = new DrinkAdapter(this, drinkList);
        drinkAdapter.setOnDrinkActionListener(new DrinkAdapter.OnDrinkActionListener() {
            @Override
            public void onFavoriteClick(Drink drink, int position) {
                long userId = sessionManager.getUserId();
                action("favorite", btnFilterFavorite, repo -> repo.favorites.toggleFavorite(userId, drink.getId()), isFav -> {
                drink.setFavorite(isFav);
                drinkAdapter.notifyDataSetChanged();

                String msg = getString(isFav ? R.string.main_fav_added : R.string.main_fav_removed);
                Toast.makeText(MainActivity.this, msg, Toast.LENGTH_SHORT).show();

                loadDrinks();
                });
            }

            @Override
            public void onQuickAddClick(Drink drink, int position) {
                long userId = sessionManager.getUserId();
                CartItem item = new CartItem(
                        0, userId, drink.getId(), "S", 50, 70, "", 1, ""
                );
                StoreHoursManager hours = new StoreHoursManager(MainActivity.this);
                String localizedDrink = vhu.edu.vn.utils.LocaleHelper.translateDrinkName(MainActivity.this, drink.getName());
                action("quickAdd", null, repo -> repo.cart.addToCart(item), id -> {
                    updateCartBadge();
                    if (hours.isOpenNow()) {
                        message(getString(R.string.main_added_to_cart_fmt, localizedDrink));
                    } else {
                        message(getString(R.string.main_saved_to_cart_closed_fmt, localizedDrink, hours.getClosedShortLabel(MainActivity.this)));
                    }
                });
            }
        });

        lvDrinks.setAdapter(drinkAdapter);
        lvDrinks.setOnItemClickListener((parent, view, position, id) -> {
            Drink drink = drinkList.get(position);
            Intent intent = new Intent(MainActivity.this, DrinkDetailActivity.class);
            intent.putExtra("drink_id", drink.getId());
            startActivity(intent);
        });

        if (bannerSignature != null) {
            bannerSignature.setOnClickListener(v -> {
                // Open signature drink (Trà sen vàng hoặc Trà sữa trân châu)
                Intent intent = new Intent(MainActivity.this, DrinkDetailActivity.class);
                intent.putExtra("drink_id", 1L);
                startActivity(intent);
            });
        }

        loadDrinks();
    }

    private final android.os.Handler searchHandler = new android.os.Handler(android.os.Looper.getMainLooper());
    private Runnable searchRunnable;

    private void setupSearch() {
        etSearch.addTextChangedListener(new TextWatcher() {
            @Override
            public void beforeTextChanged(CharSequence s, int start, int count, int after) {}

            @Override
            public void onTextChanged(CharSequence s, int start, int before, int count) {
                currentSearchQuery = s.toString();
                btnClearSearch.setVisibility(currentSearchQuery.isEmpty() ? View.GONE : View.VISIBLE);
                
                if (searchRunnable != null) {
                    searchHandler.removeCallbacks(searchRunnable);
                }
                searchRunnable = () -> loadDrinks();
                searchHandler.postDelayed(searchRunnable, 200);
            }

            @Override
            public void afterTextChanged(Editable s) {}
        });

        btnClearSearch.setOnClickListener(v -> {
            etSearch.setText("");
            currentSearchQuery = "";
            loadDrinks();
        });
    }

    private void setupFilterFavorites() {
        if (btnFilterDealHot != null) {
            btnFilterDealHot.setOnClickListener(v -> {
                onlyDealHot = !onlyDealHot;
                updateFilterChipStyles();
                loadDrinks();
            });
        }
        btnFilterFavorite.setOnClickListener(v -> {
            onlyFavorites = !onlyFavorites;
            updateFilterChipStyles();
            loadDrinks();
        });
        updateFilterChipStyles();
    }

    private void updateFilterChipStyles() {
        if (onlyFavorites) {
            imgFilterHeart.setColorFilter(Color.parseColor("#FFB84053"));
            tvFilterLabel.setTextColor(Color.parseColor("#FFB84053"));
            btnFilterFavorite.setBackgroundResource(R.drawable.bg_rounded_action);
        } else {
            imgFilterHeart.setColorFilter(Color.parseColor("#FFACC0CA"));
            tvFilterLabel.setTextColor(Color.parseColor("#FF667B84"));
            btnFilterFavorite.setBackgroundResource(R.drawable.bg_rounded_card);
        }
        if (btnFilterDealHot != null && tvFilterDealLabel != null) {
            if (onlyDealHot) {
                btnFilterDealHot.setBackgroundResource(R.drawable.bg_badge_pink);
                tvFilterDealLabel.setTextColor(Color.parseColor("#FFB84053"));
            } else {
                btnFilterDealHot.setBackgroundResource(R.drawable.bg_rounded_card);
                tvFilterDealLabel.setTextColor(Color.parseColor("#FF667B84"));
            }
        }
    }

    private void loadDrinks() {
        long userId = sessionManager.getUserId();

        if (currentSearchQuery.isEmpty() && selectedCategoryId == -1 && !onlyFavorites && !onlyDealHot) {
            tvDrinksHeader.setText(R.string.main_section_popular);
            if (tvDrinksSubheader != null) tvDrinksSubheader.setText(R.string.main_section_popular_sub);
            if (bannerSignature != null) bannerSignature.setVisibility(View.VISIBLE);

        } else {
            if (bannerSignature != null) bannerSignature.setVisibility(View.GONE);
            if (onlyDealHot) {
                tvDrinksHeader.setText(R.string.main_section_deal);
                if (tvDrinksSubheader != null) tvDrinksSubheader.setText(R.string.main_section_deal_sub);
            } else if (!currentSearchQuery.isEmpty()) {
                tvDrinksHeader.setText(R.string.main_section_search);
                if (tvDrinksSubheader != null) tvDrinksSubheader.setText(getString(R.string.main_section_search_sub_fmt, currentSearchQuery.toUpperCase()));
            } else if (onlyFavorites) {
                tvDrinksHeader.setText(R.string.main_section_favorites);
                if (tvDrinksSubheader != null) tvDrinksSubheader.setText(R.string.main_section_favorites_sub);
            } else {
                String catTitle = getString(R.string.main_categories_title);
                for (Category c : categoryList) {
                    if (c.getId() == selectedCategoryId) {
                        catTitle = vhu.edu.vn.utils.LocaleHelper.translateCategory(this, c.getName());
                        break;
                    }
                }
                tvDrinksHeader.setText(catTitle);
                if (tvDrinksSubheader != null) tvDrinksSubheader.setText(R.string.main_section_category_sub);
            }

        }

        String query=currentSearchQuery; long category=selectedCategoryId; boolean favorites=onlyFavorites;
        boolean dealOnly=onlyDealHot;
        load("drinks", repo -> {
            List<Drink> results = repo.drinks.searchDrinks(query,category,userId,favorites);
            if (!dealOnly) return results;
            List<Drink> deals = new ArrayList<>();
            for (Drink d : results) {
                if (d.hasDiscount()) deals.add(d);
            }
            return deals;
        }, this::renderDrinks);
    }

    private void renderDrinks(List<Drink> items) {
        drinkList.clear(); drinkList.addAll(items);
        drinkAdapter.notifyDataSetChanged();
        UIUtils.setListViewHeightBasedOnChildren(lvDrinks);

        if (drinkList.isEmpty()) {
            layoutEmptyDrinks.setVisibility(View.VISIBLE);
            lvDrinks.setVisibility(View.GONE);
        } else {
            layoutEmptyDrinks.setVisibility(View.GONE);
            lvDrinks.setVisibility(View.VISIBLE);
        }
    }

    private void setupBottomNav() {
        boolean isAdmin = sessionManager.isAdmin();
        bottomNav = new vhu.edu.vn.ui.common.BottomNavController(this)
                .setup(isAdmin, vhu.edu.vn.ui.common.BottomNavController.Tab.MENU);

        if (isAdmin) {
            bottomNav.getItemView(vhu.edu.vn.ui.common.BottomNavController.Tab.MENU)
                    .setOnClickListener(v -> navigateWithGlowTransition(ManageDrinkActivity.class, bottomNav.getGlowBubble()));
            bottomNav.getItemView(vhu.edu.vn.ui.common.BottomNavController.Tab.CART)
                    .setOnClickListener(v -> navigateWithGlowTransition(CustomerManageActivity.class, bottomNav.getGlowBubble()));
        } else {
            bottomNav.getItemView(vhu.edu.vn.ui.common.BottomNavController.Tab.MENU).setOnClickListener(v -> {
                selectedCategoryId = -1;
                onlyFavorites = false;
                onlyDealHot = false;
                etSearch.setText("");
                categoryAdapter.setSelectedCategoryId(-1);
                updateFilterChipStyles();
                loadDrinks();
            });
            bottomNav.getItemView(vhu.edu.vn.ui.common.BottomNavController.Tab.CART)
                    .setOnClickListener(v -> navigateWithGlowTransition(CartActivity.class, bottomNav.getGlowBubble()));
        }

        bottomNav.getItemView(vhu.edu.vn.ui.common.BottomNavController.Tab.VOUCHERS)
                .setOnClickListener(v -> navigateWithGlowTransition(VoucherManageActivity.class, bottomNav.getGlowBubble()));
        bottomNav.getItemView(vhu.edu.vn.ui.common.BottomNavController.Tab.ORDERS)
                .setOnClickListener(v -> navigateWithGlowTransition(OrderHistoryActivity.class, bottomNav.getGlowBubble()));
        bottomNav.getItemView(vhu.edu.vn.ui.common.BottomNavController.Tab.ACCOUNT)
                .setOnClickListener(v -> navigateWithGlowTransition(SettingsActivity.class, bottomNav.getGlowBubble()));
    }

    private void setupTopMenu() {
        btnMenu.setOnClickListener(v -> {
            MenuDialogHelper.showTopMainMenu(MainActivity.this, sessionManager.isAdmin(), optionId -> {
                if (optionId == MenuDialogHelper.OPTION_FAVORITES) {
                    onlyFavorites = true;
                    imgFilterHeart.setColorFilter(Color.parseColor("#FFB84053"));
                    tvFilterLabel.setTextColor(Color.parseColor("#FFB84053"));
                    btnFilterFavorite.setBackgroundResource(R.drawable.bg_rounded_action);
                    loadDrinks();
                } else if (optionId == MenuDialogHelper.OPTION_CART) {
                    startActivity(new Intent(MainActivity.this, CartActivity.class));
                    overridePendingTransition(0, 0);
                } else if (optionId == MenuDialogHelper.OPTION_ORDERS) {
                    startActivity(new Intent(MainActivity.this, OrderHistoryActivity.class));
                    overridePendingTransition(0, 0);
                } else if (optionId == MenuDialogHelper.OPTION_ADMIN_MANAGE) {
                    startActivity(new Intent(MainActivity.this, ManageDrinkActivity.class));
                } else if (optionId == MenuDialogHelper.OPTION_ADMIN_CUSTOMERS) {
                    startActivity(new Intent(MainActivity.this, CustomerManageActivity.class));
                } else if (optionId == MenuDialogHelper.OPTION_SETTINGS) {
                    startActivity(new Intent(MainActivity.this, SettingsActivity.class));
                    overridePendingTransition(0, 0);
                } else if (optionId == MenuDialogHelper.OPTION_LANGUAGE) {
                    vhu.edu.vn.utils.LocaleHelper.showLanguageDialog(MainActivity.this);
                } else if (optionId == MenuDialogHelper.OPTION_LOGOUT) {
                    sessionManager.logout();
                    Toast.makeText(MainActivity.this, R.string.main_logged_out, Toast.LENGTH_SHORT).show();
                    startActivity(new Intent(MainActivity.this, LoginActivity.class));
                    finish();
                }
            });
        });
    }

    private void updateCartBadge() {
        if(bottomNav==null) return;
        if(sessionManager.isAdmin()) { bottomNav.setCartBadgeCount(0); return; }
        long userId=sessionManager.getUserId();
        load("cartBadge", repo -> repo.cart.getCartItemCount(userId), count -> bottomNav.setCartBadgeCount(count));
    }

    @Override
    protected void onResume() {
        super.onResume();
        if(drinkAdapter!=null) { updateCartBadge(); loadDrinks(); setupStoreHoursBanner(); }
    }
    @Override protected void onDestroy() {
        searchHandler.removeCallbacksAndMessages(null);
        super.onDestroy();
    }
}
