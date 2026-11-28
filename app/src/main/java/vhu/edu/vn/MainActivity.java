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
import vhu.edu.vn.utils.UIUtils;

public class MainActivity extends AppCompatActivity {

    private TextView tvGreeting;
    private ImageView btnMenu;
    private EditText etSearch;
    private ImageView btnClearSearch;
    private View bannerSignature;
    private GridView gridCategories;
    private TextView tvDrinksHeader;
    private TextView tvDrinksSubheader;
    private LinearLayout btnFilterFavorite;
    private ImageView imgFilterHeart;
    private TextView tvFilterLabel;
    private View layoutEmptyDrinks;
    private ListView lvDrinks;

    private View navMenu;
    private View navCart;
    private TextView tvNavCart;
    private View navOrders;
    private View navAccount;

    private SessionManager sessionManager;
    private DrinkDAO drinkDAO;
    private CategoryDAO categoryDAO;
    private CartDAO cartDAO;
    private FavoriteDAO favoriteDAO;

    private CategoryAdapter categoryAdapter;
    private DrinkAdapter drinkAdapter;

    private List<Category> categoryList = new ArrayList<>();
    private List<Drink> drinkList = new ArrayList<>();

    private long selectedCategoryId = -1;
    private boolean onlyFavorites = false;
    private String currentSearchQuery = "";

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);

        sessionManager = new SessionManager(this);
        sessionManager.applyTheme();

        if (!sessionManager.isLoggedIn()) {
            startActivity(new Intent(MainActivity.this, LoginActivity.class));
            finish();
            return;
        }

        EdgeToEdge.enable(this);
        setContentView(R.layout.activity_main);

        View mainView = findViewById(R.id.main);
        if (mainView != null) {
            ViewCompat.setOnApplyWindowInsetsListener(mainView, (v, insets) -> {
                Insets systemBars = insets.getInsets(WindowInsetsCompat.Type.systemBars());
                v.setPadding(systemBars.left, systemBars.top, systemBars.right, systemBars.bottom);
                return insets;
            });
        }

        initDAOs();
        initViews();
        setupGreeting();
        setupCategories();
        setupDrinksList();
        setupSearch();
        setupFilterFavorites();
        setupBottomNav();
        setupTopMenu();
    }

    private void initDAOs() {
        drinkDAO = new DrinkDAO(this);
        categoryDAO = new CategoryDAO(this);
        cartDAO = new CartDAO(this);
        favoriteDAO = new FavoriteDAO(this);
    }

    private void initViews() {
        tvGreeting = findViewById(R.id.tv_greeting);
        btnMenu = findViewById(R.id.btn_menu);
        etSearch = findViewById(R.id.et_search);
        btnClearSearch = findViewById(R.id.btn_clear_search);
        bannerSignature = findViewById(R.id.banner_signature);
        gridCategories = findViewById(R.id.grid_categories);
        tvDrinksHeader = findViewById(R.id.tv_drinks_header);
        tvDrinksSubheader = findViewById(R.id.tv_drinks_subheader);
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
                if (categoryAdapter != null) {
                    categoryAdapter.setSelectedCategoryId(-1);
                }
                imgFilterHeart.setColorFilter(Color.parseColor("#FFACC0CA"));
                tvFilterLabel.setTextColor(Color.parseColor("#FF667B84"));
                loadDrinks();
            });
        }

        navMenu = findViewById(R.id.nav_menu);
        navCart = findViewById(R.id.nav_cart);
        tvNavCart = findViewById(R.id.tv_nav_cart);
        navOrders = findViewById(R.id.nav_orders);
        navAccount = findViewById(R.id.nav_account);
    }

    private void setupGreeting() {
        String fullName = sessionManager.getFullName();
        String firstName = fullName;
        if (fullName.contains(" ")) {
            String[] parts = fullName.split(" ");
            firstName = parts[parts.length - 1];
        }
        tvGreeting.setText("Chào " + firstName + ", hôm nay mình uống gì?");
    }

    private void setupCategories() {
        categoryList = categoryDAO.getAllCategories();
        categoryAdapter = new CategoryAdapter(this, categoryList);
        gridCategories.setAdapter(categoryAdapter);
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
                boolean isFav = favoriteDAO.toggleFavorite(userId, drink.getId());
                drink.setFavorite(isFav);
                drinkAdapter.notifyDataSetChanged();

                String msg = isFav ? "Đã thêm vào yêu thích ❤️" : "Đã bỏ khỏi yêu thích";
                Toast.makeText(MainActivity.this, msg, Toast.LENGTH_SHORT).show();

                if (onlyFavorites) {
                    loadDrinks();
                }
            }

            @Override
            public void onQuickAddClick(Drink drink, int position) {
                long userId = sessionManager.getUserId();
                CartItem item = new CartItem(
                        0, userId, drink.getId(), "S", 70, 70, "", 1, ""
                );
                cartDAO.addToCart(item);
                updateCartBadge();
                Toast.makeText(MainActivity.this, "Đã thêm " + drink.getName() + " vào giỏ!", Toast.LENGTH_SHORT).show();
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
        btnFilterFavorite.setOnClickListener(v -> {
            onlyFavorites = !onlyFavorites;
            if (onlyFavorites) {
                imgFilterHeart.setColorFilter(Color.parseColor("#FFB84053"));
                tvFilterLabel.setTextColor(Color.parseColor("#FFB84053"));
                btnFilterFavorite.setBackgroundResource(R.drawable.bg_rounded_action);
            } else {
                imgFilterHeart.setColorFilter(Color.parseColor("#FFACC0CA"));
                tvFilterLabel.setTextColor(Color.parseColor("#FF667B84"));
                btnFilterFavorite.setBackgroundResource(R.drawable.bg_rounded_card);
            }
            loadDrinks();
        });
    }

    private void loadDrinks() {
        long userId = sessionManager.getUserId();
        drinkList.clear();

        if (currentSearchQuery.isEmpty() && selectedCategoryId == -1 && !onlyFavorites) {
            tvDrinksHeader.setText("Được yêu thích nhất");
            if (tvDrinksSubheader != null) tvDrinksSubheader.setText("BÁN CHẠY · CHỌN MÓN ĐỂ TÙY CHỈNH");
            if (bannerSignature != null) bannerSignature.setVisibility(View.VISIBLE);
            drinkList.addAll(drinkDAO.getAllDrinks(userId, true));
        } else {
            if (bannerSignature != null) bannerSignature.setVisibility(View.GONE);
            if (!currentSearchQuery.isEmpty()) {
                tvDrinksHeader.setText("Kết quả tìm kiếm");
                if (tvDrinksSubheader != null) tvDrinksSubheader.setText("KẾT QUẢ CHO \"" + currentSearchQuery.toUpperCase() + "\"");
            } else if (onlyFavorites) {
                tvDrinksHeader.setText("Món yêu thích của bạn");
                if (tvDrinksSubheader != null) tvDrinksSubheader.setText("DANH SÁCH MÓN BẠN ĐÃ LƯU YÊU THÍCH");
            } else {
                tvDrinksHeader.setText("Danh mục món");
                if (tvDrinksSubheader != null) tvDrinksSubheader.setText("THỰC ĐƠN THEO VỊ BẠN CHỌN");
            }
            drinkList.addAll(drinkDAO.searchDrinks(currentSearchQuery, selectedCategoryId, userId, onlyFavorites));
        }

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
        navMenu.setOnClickListener(v -> {
            selectedCategoryId = -1;
            onlyFavorites = false;
            etSearch.setText("");
            categoryAdapter.setSelectedCategoryId(-1);
            imgFilterHeart.setColorFilter(Color.parseColor("#FFACC0CA"));
            tvFilterLabel.setTextColor(Color.parseColor("#FF667B84"));
            loadDrinks();
        });

        navCart.setOnClickListener(v -> {
            startActivity(new Intent(MainActivity.this, CartActivity.class));
            overridePendingTransition(0, 0);
        });

        navOrders.setOnClickListener(v -> {
            startActivity(new Intent(MainActivity.this, OrderHistoryActivity.class));
            overridePendingTransition(0, 0);
        });

        navAccount.setOnClickListener(v -> {
            startActivity(new Intent(MainActivity.this, SettingsActivity.class));
            overridePendingTransition(0, 0);
        });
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
                } else if (optionId == MenuDialogHelper.OPTION_SETTINGS) {
                    startActivity(new Intent(MainActivity.this, SettingsActivity.class));
                    overridePendingTransition(0, 0);
                } else if (optionId == MenuDialogHelper.OPTION_LOGOUT) {
                    sessionManager.logout();
                    Toast.makeText(MainActivity.this, "Đã đăng xuất", Toast.LENGTH_SHORT).show();
                    startActivity(new Intent(MainActivity.this, LoginActivity.class));
                    finish();
                }
            });
        });
    }

    private void updateCartBadge() {
        long userId = sessionManager.getUserId();
        int count = cartDAO.getCartItemCount(userId);
        if (count > 0) {
            tvNavCart.setText("Giỏ hàng · " + count);
        } else {
            tvNavCart.setText("Giỏ hàng");
        }
    }

    @Override
    protected void onResume() {
        super.onResume();
        updateCartBadge();
        loadDrinks();
    }
}
