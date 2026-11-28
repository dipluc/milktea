package vhu.edu.vn;

import android.content.Intent;
import android.net.Uri;
import android.os.Bundle;
import android.view.View;
import android.widget.ArrayAdapter;
import android.widget.Button;
import android.widget.CheckBox;
import android.widget.EditText;
import android.widget.ImageView;
import android.widget.Spinner;
import android.widget.TextView;
import android.widget.Toast;

import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.app.AppCompatActivity;

import java.util.List;

import vhu.edu.vn.adapters.DrinkAdapter;
import vhu.edu.vn.dao.CategoryDAO;
import vhu.edu.vn.dao.DrinkDAO;
import vhu.edu.vn.models.Category;
import vhu.edu.vn.models.Drink;
import vhu.edu.vn.utils.SessionManager;
import vhu.edu.vn.utils.Validator;

public class AddEditDrinkActivity extends AppCompatActivity {

    private ImageView btnBack;
    private TextView tvTitle;
    private TextView tvSubtitle;
    private ImageView imgPreview;
    private Button btnChooseImage;
    private TextView tvImagePath;
    private EditText etName;
    private Spinner spinnerCategory;
    private EditText etBasePrice;
    private EditText etDescription;
    private CheckBox cbIsAvailable;
    private Button btnSave;
    private Button btnDelete;

    private DrinkDAO drinkDAO;
    private CategoryDAO categoryDAO;
    private SessionManager sessionManager;

    private List<Category> categories;
    private long editingDrinkId = -1;
    private Drink editingDrink;
    private String selectedImageUri = "img_tra_sua_tran_chau";

    // ActivityResultLauncher chọn ảnh từ Gallery theo Rubric
    private final ActivityResultLauncher<String> imagePickerLauncher = registerForActivityResult(
            new ActivityResultContracts.GetContent(),
            uri -> {
                if (uri != null) {
                    try {
                        getContentResolver().takePersistableUriPermission(
                                uri,
                                Intent.FLAG_GRANT_READ_URI_PERMISSION
                        );
                    } catch (Exception ignored) {}
                    selectedImageUri = uri.toString();
                    tvImagePath.setText(selectedImageUri);
                    imgPreview.setImageURI(uri);
                }
            }
    );

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);

        sessionManager = new SessionManager(this);
        sessionManager.applyTheme();

        if (!sessionManager.isAdmin()) {
            Toast.makeText(this, "Chỉ quản trị viên mới được phép thao tác!", Toast.LENGTH_SHORT).show();
            finish();
            return;
        }

        setContentView(R.layout.activity_add_edit_drink);

        drinkDAO = new DrinkDAO(this);
        categoryDAO = new CategoryDAO(this);

        editingDrinkId = getIntent().getLongExtra("drink_id", -1);

        initViews();
        loadCategories();
        checkEditMode();
        setupListeners();
    }

    private void initViews() {
        btnBack = findViewById(R.id.arrow_left);
        tvTitle = findViewById(R.id.tv_title);
        tvSubtitle = findViewById(R.id.tv_subtitle);
        imgPreview = findViewById(R.id.img_drink_preview);
        btnChooseImage = findViewById(R.id.btn_choose_image);
        tvImagePath = findViewById(R.id.tv_image_path);
        etName = findViewById(R.id.et_drink_name);
        spinnerCategory = findViewById(R.id.spinner_drink_category);
        etBasePrice = findViewById(R.id.et_base_price);
        etDescription = findViewById(R.id.et_drink_description);
        cbIsAvailable = findViewById(R.id.cb_is_available);
        btnSave = findViewById(R.id.btn_save_drink);
        btnDelete = findViewById(R.id.btn_delete_drink);
    }

    private void loadCategories() {
        categories = categoryDAO.getAllCategories();
        ArrayAdapter<Category> adapter = new ArrayAdapter<>(this, android.R.layout.simple_spinner_item, categories);
        adapter.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item);
        spinnerCategory.setAdapter(adapter);
    }

    private void checkEditMode() {
        if (editingDrinkId > 0) {
            editingDrink = drinkDAO.getDrinkById(editingDrinkId, 0);
            if (editingDrink != null) {
                tvTitle.setText("Chỉnh sửa món");
                tvSubtitle.setText("Chỉnh sửa thông tin món: " + editingDrink.getName());
                etName.setText(editingDrink.getName());
                etBasePrice.setText(String.valueOf(editingDrink.getBasePrice()));
                etDescription.setText(editingDrink.getDescription());
                cbIsAvailable.setChecked(editingDrink.isAvailable());

                selectedImageUri = editingDrink.getImageUri();
                tvImagePath.setText(selectedImageUri);
                DrinkAdapter.bindDrinkImage(selectedImageUri, imgPreview);

                // Set category selection
                for (int i = 0; i < categories.size(); i++) {
                    if (categories.get(i).getId() == editingDrink.getCategoryId()) {
                        spinnerCategory.setSelection(i);
                        break;
                    }
                }

                btnDelete.setVisibility(View.VISIBLE);
            }
        }
    }

    private void setupListeners() {
        btnBack.setOnClickListener(v -> finish());

        btnChooseImage.setOnClickListener(v -> imagePickerLauncher.launch("image/*"));

        btnSave.setOnClickListener(v -> handleSave());

        btnDelete.setOnClickListener(v -> {
            if (editingDrink != null) {
                vhu.edu.vn.utils.DialogHelper.showConfirmDialog(
                        this,
                        R.drawable.ic_trash_2,
                        "Xóa " + editingDrink.getName() + "?",
                        "Bạn có chắc chắn muốn xóa món này khỏi thực đơn?",
                        "Xóa món",
                        "Hủy",
                        true,
                        () -> {
                            drinkDAO.deleteDrink(editingDrink.getId());
                            Toast.makeText(this, "Đã xóa món thành công", Toast.LENGTH_SHORT).show();
                            setResult(RESULT_OK);
                            finish();
                        }
                );
            }
        });
    }

    private void handleSave() {
        String name = etName.getText().toString().trim();
        String priceStr = etBasePrice.getText().toString().trim();
        String description = etDescription.getText().toString().trim();
        boolean isAvailable = cbIsAvailable.isChecked();

        if (!Validator.isNotEmpty(name)) {
            etName.setError("Vui lòng nhập tên món");
            etName.requestFocus();
            return;
        }

        if (priceStr.isEmpty()) {
            etBasePrice.setError("Vui lòng nhập giá gốc");
            etBasePrice.requestFocus();
            return;
        }

        int price;
        try {
            price = Integer.parseInt(priceStr);
        } catch (NumberFormatException e) {
            etBasePrice.setError("Giá phải là số nguyên");
            etBasePrice.requestFocus();
            return;
        }

        if (!Validator.isValidPrice(price)) {
            etBasePrice.setError("Giá món phải lớn hơn 0");
            etBasePrice.requestFocus();
            return;
        }

        Category selectedCat = (Category) spinnerCategory.getSelectedItem();
        long categoryId = (selectedCat != null) ? selectedCat.getId() : 1L;

        if (editingDrinkId > 0 && editingDrink != null) {
            editingDrink.setName(name);
            editingDrink.setCategoryId(categoryId);
            editingDrink.setBasePrice(price);
            editingDrink.setDescription(description);
            editingDrink.setImageUri(selectedImageUri);
            editingDrink.setIsAvailable(isAvailable ? 1 : 0);

            boolean updated = drinkDAO.updateDrink(editingDrink);
            if (updated) {
                Toast.makeText(this, "Đã cập nhật món thành công!", Toast.LENGTH_SHORT).show();
                setResult(RESULT_OK);
                finish();
            } else {
                Toast.makeText(this, "Cập nhật thất bại!", Toast.LENGTH_SHORT).show();
            }
        } else {
            Drink newDrink = new Drink(
                    0,
                    categoryId,
                    name,
                    description,
                    price,
                    selectedImageUri,
                    isAvailable ? 1 : 0
            );

            long id = drinkDAO.insertDrink(newDrink);
            if (id > 0) {
                Toast.makeText(this, "Đã thêm món mới thành công!", Toast.LENGTH_SHORT).show();
                setResult(RESULT_OK);
                finish();
            } else {
                Toast.makeText(this, "Thêm món thất bại!", Toast.LENGTH_SHORT).show();
            }
        }
    }
}
