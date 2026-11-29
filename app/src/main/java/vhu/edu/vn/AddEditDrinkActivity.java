package vhu.edu.vn;

import android.content.Intent;
import android.net.Uri;
import android.os.Bundle;
import android.text.Editable;
import android.text.TextWatcher;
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
import vhu.edu.vn.domain.Pricing;
import vhu.edu.vn.models.Category;
import vhu.edu.vn.models.Drink;
import vhu.edu.vn.utils.LocaleHelper;
import vhu.edu.vn.utils.MoneyFormatter;
import vhu.edu.vn.utils.SessionManager;
import vhu.edu.vn.utils.Validator;

public class AddEditDrinkActivity extends vhu.edu.vn.ui.common.BaseActivity {

    private ImageView btnBack;
    private TextView tvTitle;
    private TextView tvSubtitle;
    private ImageView imgPreview;
    private Button btnChooseImage;
    private TextView tvImagePath;
    private EditText etName;
    private Spinner spinnerCategory;
    private EditText etBasePrice;
    private EditText etDiscountPercent;
    private TextView tvDealHotTagPreview;
    private TextView tvDiscountPricePreview;
    private TextView chipDiscount0, chipDiscount10, chipDiscount20, chipDiscount30, chipDiscount50, chipDiscount100;
    private EditText etDescription;
    private CheckBox cbIsAvailable;
    private Button btnSave;
    private Button btnDelete;

    private SessionManager sessionManager;

    private List<Category> categories;
    private long editingDrinkId = -1;
    private Drink editingDrink;
    private Bundle restored;
    private String selectedImageUri = "img_tra_sua_tran_chau";

    // ActivityResultLauncher chọn ảnh từ Gallery theo Rubric
    private final ActivityResultLauncher<String[]> imagePickerLauncher = registerForActivityResult(
            new ActivityResultContracts.OpenDocument(),
            uri -> {
                if (uri != null) {
                    try {
                        getContentResolver().takePersistableUriPermission(
                                uri,
                                Intent.FLAG_GRANT_READ_URI_PERMISSION
                        );
                    } catch (SecurityException e) { message(getString(R.string.add_drink_image_perm_err)); return; }
                    selectedImageUri = uri.toString();
                    tvImagePath.setText(R.string.add_drink_image_selected);
                    DrinkAdapter.bindDrinkImage(uri.toString(), imgPreview);
                }
            }
    );

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        restored=savedInstanceState;

        sessionManager = new SessionManager(this);
        sessionManager.applyTheme();

        if (!sessionManager.isAdmin()) {
            Toast.makeText(this, R.string.error_admin_action_only, Toast.LENGTH_SHORT).show();
            finish();
            return;
        }

        vhu.edu.vn.databinding.ActivityAddEditDrinkBinding binding = vhu.edu.vn.databinding.ActivityAddEditDrinkBinding.inflate(getLayoutInflater());
        setContentView(binding.getRoot());


        editingDrinkId = getIntent().getLongExtra("drink_id", -1);

        initViews();
        loadCategories();
        setupListeners();
        watch("saveDrink",true,(Boolean ok) -> { if(ok) { setResult(RESULT_OK); finish(); } });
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
        etDiscountPercent = findViewById(R.id.et_discount_percent);
        tvDealHotTagPreview = findViewById(R.id.tv_deal_hot_tag_preview);
        tvDiscountPricePreview = findViewById(R.id.tv_discount_price_preview);
        chipDiscount0 = findViewById(R.id.chip_discount_0);
        chipDiscount10 = findViewById(R.id.chip_discount_10);
        chipDiscount20 = findViewById(R.id.chip_discount_20);
        chipDiscount30 = findViewById(R.id.chip_discount_30);
        chipDiscount50 = findViewById(R.id.chip_discount_50);
        chipDiscount100 = findViewById(R.id.chip_discount_100);
        etDescription = findViewById(R.id.et_drink_description);
        cbIsAvailable = findViewById(R.id.cb_is_available);
        btnSave = findViewById(R.id.btn_save_drink);
        btnDelete = findViewById(R.id.btn_delete_drink);
    }

    private static final class EditData { List<Category> categories; Drink drink; }
    private void loadCategories() {
        long id=editingDrinkId;
        btnSave.setEnabled(false);
        load("editDrink",repo -> {
            EditData data=new EditData(); data.categories=repo.categories.getAllCategories();
            data.drink=id>0?repo.drinks.getDrinkById(id,0):null; return data;
        },data -> {
            if(id>0 && data.drink==null) { message(getString(R.string.add_drink_not_found)); finish(); return; }
            categories=data.categories; editingDrink=data.drink;
            ArrayAdapter<Category> adapter=new ArrayAdapter<Category>(this,android.R.layout.simple_spinner_item,categories) {
                @Override
                public android.view.View getView(int position, android.view.View convertView, android.view.ViewGroup parent) {
                    android.view.View v = super.getView(position, convertView, parent);
                    Category item = getItem(position);
                    if (v instanceof TextView && item != null) {
                        ((TextView) v).setText(LocaleHelper.translateCategory(AddEditDrinkActivity.this, item.getName()));
                    }
                    return v;
                }
                @Override
                public android.view.View getDropDownView(int position, android.view.View convertView, android.view.ViewGroup parent) {
                    android.view.View v = super.getDropDownView(position, convertView, parent);
                    Category item = getItem(position);
                    if (v instanceof TextView && item != null) {
                        ((TextView) v).setText(LocaleHelper.translateCategory(AddEditDrinkActivity.this, item.getName()));
                    }
                    return v;
                }
            };
            adapter.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item); spinnerCategory.setAdapter(adapter);
            checkEditMode();
            if(restored!=null) {
                etName.setText(restored.getString("name")); etBasePrice.setText(restored.getString("price"));
                if (etDiscountPercent != null) etDiscountPercent.setText(restored.getString("discountPercent", "0"));
                etDescription.setText(restored.getString("description")); cbIsAvailable.setChecked(restored.getBoolean("available"));
                selectedImageUri=restored.getString("image","img_tra_sua_tran_chau"); DrinkAdapter.bindDrinkImage(selectedImageUri,imgPreview);
                spinnerCategory.setSelection(restored.getInt("categoryPosition",0));
            }
            updateDiscountPreview();
            btnSave.setEnabled(!categories.isEmpty());
        });
    }

    private void checkEditMode() {
        if (editingDrinkId > 0) {
            if (editingDrink != null) {
                tvTitle.setText(R.string.add_drink_title_edit);
                tvSubtitle.setText(getString(R.string.add_drink_subtitle_edit_fmt,
                        LocaleHelper.translateDrinkName(this, editingDrink.getName())));
                btnSave.setText(R.string.add_drink_save_edit);
                btnDelete.setText(R.string.add_drink_delete_btn);
                etName.setText(editingDrink.getName());
                etBasePrice.setText(String.valueOf(editingDrink.getBasePrice()));
                if (etDiscountPercent != null) {
                    etDiscountPercent.setText(String.valueOf(editingDrink.getDiscountPercent()));
                }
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
        } else {
            tvTitle.setText(R.string.add_drink_title_add);
            tvSubtitle.setText(R.string.add_drink_subtitle_add);
            btnSave.setText(R.string.add_drink_save_add);
        }
    }

    private void setupListeners() {
        btnBack.setOnClickListener(v -> finish());

        btnChooseImage.setOnClickListener(v -> imagePickerLauncher.launch(new String[]{"image/*"}));

        btnSave.setOnClickListener(v -> handleSave());

        setupDiscountListeners();

        btnDelete.setOnClickListener(v -> {
            if (editingDrink != null) {
                String displayName = LocaleHelper.translateDrinkName(this, editingDrink.getName());
                vhu.edu.vn.utils.DialogHelper.showConfirmDialog(
                        this,
                        R.drawable.ic_trash_2,
                        getString(R.string.admin_drink_delete_title_fmt, displayName),
                        getString(R.string.add_drink_delete_confirm_msg),
                        getString(R.string.add_drink_delete_btn),
                        getString(R.string.common_cancel),
                        true,
                        () -> {
                            long id=editingDrink.getId();
                            action("saveDrink",btnDelete,repo -> repo.drinks.deleteDrink(id),ok -> {
                                if(ok) { setResult(RESULT_OK); finish(); } else message(getString(R.string.add_drink_archive_fail));
                            });
                        }
                );
            }
        });
    }

    @Override protected void onSaveInstanceState(Bundle out) {
        if(etName!=null) {
            out.putString("name",etName.getText().toString()); out.putString("price",etBasePrice.getText().toString());
            if (etDiscountPercent != null) out.putString("discountPercent", etDiscountPercent.getText().toString());
            out.putString("description",etDescription.getText().toString()); out.putBoolean("available",cbIsAvailable.isChecked());
            out.putString("image",selectedImageUri); out.putInt("categoryPosition",spinnerCategory.getSelectedItemPosition());
        }
        super.onSaveInstanceState(out);
    }

    private void setupDiscountListeners() {
        TextWatcher watcher = new TextWatcher() {
            @Override public void beforeTextChanged(CharSequence s, int start, int count, int after) {}
            @Override public void onTextChanged(CharSequence s, int start, int before, int count) {
                updateDiscountPreview();
            }
            @Override public void afterTextChanged(Editable s) {}
        };
        if (etBasePrice != null) etBasePrice.addTextChangedListener(watcher);
        if (etDiscountPercent != null) etDiscountPercent.addTextChangedListener(watcher);

        bindDiscountChip(chipDiscount0, 0);
        bindDiscountChip(chipDiscount10, 10);
        bindDiscountChip(chipDiscount20, 20);
        bindDiscountChip(chipDiscount30, 30);
        bindDiscountChip(chipDiscount50, 50);
        bindDiscountChip(chipDiscount100, 100);
        updateDiscountPreview();
    }

    private void bindDiscountChip(TextView chip, int percent) {
        if (chip == null) return;
        chip.setOnClickListener(v -> {
            if (etDiscountPercent != null) {
                etDiscountPercent.setText(String.valueOf(percent));
                etDiscountPercent.setSelection(etDiscountPercent.getText().length());
            }
        });
    }

    private void updateDiscountPreview() {
        int discount = parseDiscountOrDefault(-1);
        styleDiscountChip(chipDiscount0, discount == 0);
        styleDiscountChip(chipDiscount10, discount == 10);
        styleDiscountChip(chipDiscount20, discount == 20);
        styleDiscountChip(chipDiscount30, discount == 30);
        styleDiscountChip(chipDiscount50, discount == 50);
        styleDiscountChip(chipDiscount100, discount == 100);

        if (tvDealHotTagPreview != null) {
            if (discount > 0 && discount <= 100) {
                tvDealHotTagPreview.setVisibility(View.VISIBLE);
                tvDealHotTagPreview.setText(getString(R.string.add_drink_discount_badge) + " -" + discount + "%");
            } else {
                tvDealHotTagPreview.setVisibility(View.GONE);
            }
        }

        if (tvDiscountPricePreview == null) return;
        if (discount < 0 || discount > 100) {
            tvDiscountPricePreview.setText(R.string.add_drink_discount_invalid);
            tvDiscountPricePreview.setTextColor(android.graphics.Color.parseColor("#FFB84053"));
            return;
        }
        int basePrice = parsePriceOrZero();
        if (discount == 0) {
            tvDiscountPricePreview.setText(R.string.add_drink_discount_none);
            tvDiscountPricePreview.setTextColor(android.graphics.Color.parseColor("#FF667B84"));
            return;
        }
        if (basePrice <= 0) {
            tvDiscountPricePreview.setText(getString(R.string.add_drink_discount_no_price_fmt, discount));
            tvDiscountPricePreview.setTextColor(android.graphics.Color.parseColor("#FFB84053"));
            return;
        }
        int finalPrice = Pricing.discountedBasePrice(basePrice, discount);
        String priceLabel = finalPrice == 0
                ? getString(R.string.add_drink_discount_free_price)
                : MoneyFormatter.format(finalPrice);
        tvDiscountPricePreview.setText(getString(R.string.add_drink_discount_preview_fmt, priceLabel, discount));
        tvDiscountPricePreview.setTextColor(android.graphics.Color.parseColor("#FFB84053"));
    }

    private void styleDiscountChip(TextView chip, boolean selected) {
        if (chip == null) return;
        chip.setBackgroundResource(selected
                ? R.drawable.bg_customer_filter_chip_selected
                : R.drawable.bg_customer_filter_chip_unselected);
        chip.setTextColor(selected
                ? android.graphics.Color.WHITE
                : android.graphics.Color.parseColor("#FF667B84"));
    }

    private int parsePriceOrZero() {
        if (etBasePrice == null) return 0;
        String raw = etBasePrice.getText().toString().trim();
        if (raw.isEmpty()) return 0;
        try {
            return Integer.parseInt(raw);
        } catch (NumberFormatException e) {
            return 0;
        }
    }

    private int parseDiscountOrDefault(int fallback) {
        if (etDiscountPercent == null) return 0;
        String raw = etDiscountPercent.getText().toString().trim();
        if (raw.isEmpty()) return 0;
        try {
            return Integer.parseInt(raw);
        } catch (NumberFormatException e) {
            return fallback;
        }
    }
    private void handleSave() {
        String name = etName.getText().toString().trim();
        String priceStr = etBasePrice.getText().toString().trim();
        String description = etDescription.getText().toString().trim();
        boolean isAvailable = cbIsAvailable.isChecked();

        if (!Validator.isNotEmpty(name)) {
            etName.setError(getString(R.string.add_drink_err_name));
            etName.requestFocus();
            return;
        }

        if (priceStr.isEmpty()) {
            etBasePrice.setError(getString(R.string.add_drink_err_price_empty));
            etBasePrice.requestFocus();
            return;
        }

        int price;
        try {
            price = Integer.parseInt(priceStr);
        } catch (NumberFormatException e) {
            etBasePrice.setError(getString(R.string.add_drink_err_price_int));
            etBasePrice.requestFocus();
            return;
        }

        if (!Validator.isValidPrice(price)) {
            etBasePrice.setError(getString(R.string.add_drink_err_price_gt0));
            etBasePrice.requestFocus();
            return;
        }

        int discountPercent;
        String discountStr = etDiscountPercent != null ? etDiscountPercent.getText().toString().trim() : "0";
        if (discountStr.isEmpty()) {
            discountPercent = 0;
        } else {
            try {
                discountPercent = Integer.parseInt(discountStr);
            } catch (NumberFormatException e) {
                etDiscountPercent.setError(getString(R.string.add_drink_err_discount_int));
                etDiscountPercent.requestFocus();
                return;
            }
        }
        if (!Validator.isValidDiscountPercent(discountPercent)) {
            etDiscountPercent.setError(getString(R.string.add_drink_err_discount_range));
            etDiscountPercent.requestFocus();
            return;
        }

        Category selectedCat = (Category) spinnerCategory.getSelectedItem();
        long categoryId = (selectedCat != null) ? selectedCat.getId() : 1L;

        if (editingDrinkId > 0 && editingDrink != null) {
            editingDrink.setName(name);
            editingDrink.setCategoryId(categoryId);
            editingDrink.setBasePrice(price);
            editingDrink.setDiscountPercent(discountPercent);
            editingDrink.setDescription(description);
            editingDrink.setImageUri(selectedImageUri);
            editingDrink.setIsAvailable(isAvailable ? 1 : 0);

            Drink update=editingDrink;
            action("saveDrink",btnSave,repo -> repo.drinks.updateDrink(update),updated -> {
            if (updated) {
                Toast.makeText(this, R.string.add_drink_updated_toast, Toast.LENGTH_SHORT).show();
                setResult(RESULT_OK);
                finish();
            } else {
                Toast.makeText(this, R.string.add_drink_update_fail, Toast.LENGTH_SHORT).show();
            }
            });
        } else {
            Drink newDrink = new Drink(
                    0,
                    categoryId,
                    name,
                    description,
                    price,
                    discountPercent,
                    selectedImageUri,
                    isAvailable ? 1 : 0
            );

            action("saveDrink",btnSave,repo -> repo.drinks.insertDrink(newDrink)>0,ok -> {
            if (ok) {
                Toast.makeText(this, R.string.add_drink_created_toast, Toast.LENGTH_SHORT).show();
                setResult(RESULT_OK);
                finish();
            } else {
                Toast.makeText(this, R.string.add_drink_create_fail, Toast.LENGTH_SHORT).show();
            }
            });
        }
    }
}
