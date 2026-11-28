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
import android.widget.ImageView;
import android.widget.ListView;
import android.widget.PopupMenu;
import android.widget.TextView;
import android.widget.Toast;

import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.app.AppCompatActivity;

import java.util.ArrayList;
import java.util.List;

import vhu.edu.vn.adapters.AdminDrinkAdapter;
import vhu.edu.vn.dao.DrinkDAO;
import vhu.edu.vn.models.Drink;
import vhu.edu.vn.utils.MenuDialogHelper;
import vhu.edu.vn.utils.SessionManager;
import vhu.edu.vn.utils.UIUtils;

public class ManageDrinkActivity extends AppCompatActivity {

    private ImageView btnBack;
    private TextView tvSubtitle;
    private Button btnAddDrink;
    private EditText etAdminSearch;
    private ListView lvAdminDrinks;

    private DrinkDAO drinkDAO;
    private SessionManager sessionManager;

    private AdminDrinkAdapter adminDrinkAdapter;
    private final List<Drink> drinkList = new ArrayList<>();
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

        if (!sessionManager.isAdmin()) {
            Toast.makeText(this, "Bạn không có quyền quản trị viên!", Toast.LENGTH_SHORT).show();
            finish();
            return;
        }

        setContentView(R.layout.activity_manage_drink);

        drinkDAO = new DrinkDAO(this);

        initViews();
        setupListeners();
        loadDrinks();
    }

    private void initViews() {
        btnBack = findViewById(R.id.arrow_left);
        tvSubtitle = findViewById(R.id.tv_admin_drink_subtitle);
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
                showItemPopupMenu(drink, anchor);
            }

            @Override
            public void onAvailabilityToggle(Drink drink, boolean isAvailable, int position) {
                drink.setIsAvailable(isAvailable ? 1 : 0);
                drinkDAO.updateDrink(drink);
                Toast.makeText(ManageDrinkActivity.this, isAvailable ? "Đã bật bán món \"" + drink.getName() + "\"" : "Đã tạm hết món \"" + drink.getName() + "\"", Toast.LENGTH_SHORT).show();
                loadDrinks();
            }
        });
        lvAdminDrinks.setAdapter(adminDrinkAdapter);
    }

    private void setupListeners() {
        btnBack.setOnClickListener(v -> finish());

        btnAddDrink.setOnClickListener(v -> {
            Intent intent = new Intent(ManageDrinkActivity.this, AddEditDrinkActivity.class);
            drinkLauncher.launch(intent);
        });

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

    private void openEditDrink(Drink drink) {
        Intent intent = new Intent(ManageDrinkActivity.this, AddEditDrinkActivity.class);
        intent.putExtra("drink_id", drink.getId());
        drinkLauncher.launch(intent);
    }

    private void showItemPopupMenu(Drink drink, View anchor) {
        MenuDialogHelper.showAdminDrinkMenu(this, drink.getName(), optionId -> {
            if (optionId == MenuDialogHelper.OPTION_EDIT_DRINK) {
                openEditDrink(drink);
            } else if (optionId == MenuDialogHelper.OPTION_DELETE_DRINK) {
                confirmDeleteDrink(drink);
            }
        });
    }

    private void loadDrinks() {
        drinkList.clear();
        List<Drink> all = drinkDAO.getAllDrinks(0, false); // false = load all including disabled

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
                if (d.getName().toLowerCase().contains(q) || d.getDescription().toLowerCase().contains(q)) {
                    drinkList.add(d);
                }
            }
        }

        adminDrinkAdapter.notifyDataSetChanged();
        UIUtils.setListViewHeightBasedOnChildren(lvAdminDrinks);

        tvSubtitle.setText(totalCount + " món · " + activeCount + " đang bán · " + disabledCount + " tạm hết");
    }

    private void confirmDeleteDrink(Drink drink) {
        vhu.edu.vn.utils.DialogHelper.showConfirmDialog(
                this,
                R.drawable.ic_trash_2,
                "Xóa " + drink.getName() + "?",
                "Món này đã từng có trong đơn hàng. Xóa sẽ ẩn món khỏi thực đơn và ngừng bán, không xóa tên hay giá trong lịch sử đơn.",
                "Xóa & ngừng bán",
                "Hủy",
                true,
                () -> {
                    boolean success = drinkDAO.deleteDrink(drink.getId());
                    if (success) {
                        Toast.makeText(this, "Đã cập nhật thực đơn!", Toast.LENGTH_SHORT).show();
                        loadDrinks();
                    } else {
                        Toast.makeText(this, "Không thể xóa món này!", Toast.LENGTH_SHORT).show();
                    }
                }
        );
    }
}
