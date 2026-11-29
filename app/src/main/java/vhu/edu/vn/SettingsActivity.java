package vhu.edu.vn;

import android.content.DialogInterface;
import android.content.Intent;
import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.widget.Button;
import android.widget.EditText;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.TextView;
import android.widget.Toast;

import androidx.activity.EdgeToEdge;
import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.app.AppCompatActivity;
import androidx.appcompat.widget.SwitchCompat;
import androidx.core.graphics.Insets;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowInsetsCompat;

import vhu.edu.vn.dao.CartDAO;
import vhu.edu.vn.dao.UserDAO;
import vhu.edu.vn.models.User;
import vhu.edu.vn.utils.SessionManager;
import vhu.edu.vn.utils.StoreHoursManager;
import vhu.edu.vn.utils.Validator;

public class SettingsActivity extends vhu.edu.vn.ui.common.BaseActivity {

    private SessionManager sessionManager;
    private User currentUser;
    private EditText etProfileEmail;
    private Button btnSmtp;
    private Bundle restored;

    // Views
    private TextView tvAvatar, tvFullName, tvUsernameRole;
    private EditText etProfileName, etProfilePhone, etProfileAddress;
    private Button btnSaveProfile, btnAdminManage, btnLogout;
    private LinearLayout layoutChangePassword;
    private View layoutLanguage;
    private TextView tvCurrentLanguage;
    private SwitchCompat swDarkMode;

    private StoreHoursManager storeHoursManager;
    private View layoutStoreHours;
    private SwitchCompat swStoreOpen;
    private TextView tvStoreStatus, tvOpenTime, tvCloseTime;
    private View layoutOpenTime, layoutCloseTime;

    // Bottom Navigation
    private vhu.edu.vn.ui.common.BottomNavController bottomNav;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        restored=savedInstanceState;

        sessionManager = new SessionManager(this);
        sessionManager.applyTheme();

        if (!sessionManager.isLoggedIn()) {
            startActivity(new Intent(SettingsActivity.this, LoginActivity.class));
            finish();
            return;
        }

        vhu.edu.vn.databinding.ActivitySettingsBinding binding = vhu.edu.vn.databinding.ActivitySettingsBinding.inflate(getLayoutInflater());
        setContentView(binding.getRoot());


        initViews();
        loadUserData();
        setupListeners();
        setupBottomNav();
        watch("profile",true,(Boolean ok) -> { if(ok) message(getString(R.string.settings_profile_updated)); });
    }

    @Override
    protected void onResume() {
        super.onResume();
        if(tvCurrentLanguage != null) {
            String langName = vhu.edu.vn.utils.LocaleHelper.getLanguageDisplayName(this, vhu.edu.vn.utils.LocaleHelper.getLanguage(this));
            tvCurrentLanguage.setText(getString(R.string.settings_language_subtitle, langName));
        }
        if(bottomNav!=null) updateCartBadge();
    }

    private void initViews() {
        etProfileEmail=findViewById(R.id.et_profile_email);
        btnSmtp=findViewById(R.id.btn_smtp_settings);
        tvAvatar = findViewById(R.id.tv_avatar);
        tvFullName = findViewById(R.id.tv_full_name);
        tvUsernameRole = findViewById(R.id.tv_username_role);

        etProfileName = findViewById(R.id.et_profile_name);
        etProfilePhone = findViewById(R.id.et_profile_phone);
        etProfileAddress = findViewById(R.id.et_profile_address);

        btnSaveProfile = findViewById(R.id.btn_save_profile);
        btnAdminManage = findViewById(R.id.btn_admin_manage);
        btnLogout = findViewById(R.id.btn_logout);

        layoutChangePassword = findViewById(R.id.layout_change_password);
        layoutLanguage = findViewById(R.id.layout_language);
        tvCurrentLanguage = findViewById(R.id.tv_current_language);
        swDarkMode = findViewById(R.id.sw_dark_mode);

        storeHoursManager = new StoreHoursManager(this);
        layoutStoreHours = findViewById(R.id.layout_store_hours);
        swStoreOpen = findViewById(R.id.sw_store_open);
        tvStoreStatus = findViewById(R.id.tv_store_status);
        tvOpenTime = findViewById(R.id.tv_open_time);
        tvCloseTime = findViewById(R.id.tv_close_time);
        layoutOpenTime = findViewById(R.id.layout_open_time);
        layoutCloseTime = findViewById(R.id.layout_close_time);
    }

    private void loadUserData() {
        long userId=sessionManager.getUserId();
        load("profileRead",repo -> repo.users.getUserById(userId),user -> {
            if(user==null) { sessionManager.logout(); requireLogin(); return; }
            currentUser=user;
            tvFullName.setText(user.getFullName()); tvAvatar.setText(getInitials(user.getFullName()));
            tvUsernameRole.setText("@"+user.getUsername()+" · "+getString(user.getRole()==1?R.string.settings_role_admin:R.string.settings_role_customer));
            etProfileName.setText(restored==null?user.getFullName():restored.getString("draftName"));
            etProfilePhone.setText(restored==null?user.getPhone():restored.getString("draftPhone"));
            etProfileAddress.setText(restored==null?user.getAddress():restored.getString("draftAddress"));
            etProfileEmail.setText(restored==null?user.getEmail():restored.getString("draftEmail"));
            btnAdminManage.setVisibility(user.getRole()==1?View.VISIBLE:View.GONE);
            btnSmtp.setVisibility(user.getRole()==1?View.VISIBLE:View.GONE);
            layoutStoreHours.setVisibility(user.getRole()==1?View.VISIBLE:View.GONE);
            swDarkMode.setChecked(sessionManager.isDarkMode());
            if(user.getRole()==1) refreshStoreHoursUI();
        });
    }

    private void refreshStoreHoursUI() {
        boolean open = !storeHoursManager.isManuallyClosed();
        swStoreOpen.setOnCheckedChangeListener(null);
        swStoreOpen.setChecked(open);
        tvOpenTime.setText(storeHoursManager.getOpenTimeLabel());
        tvCloseTime.setText(storeHoursManager.getCloseTimeLabel());
        updateStoreStatusLabel();
        swStoreOpen.setOnCheckedChangeListener((buttonView, isChecked) -> {
            storeHoursManager.setManuallyClosed(!isChecked);
            updateStoreStatusLabel();
            message(getString(isChecked ? R.string.settings_store_open_toast : R.string.settings_store_closed_toast));
        });
    }

    private void updateStoreStatusLabel() {
        boolean openNow = storeHoursManager.isOpenNow();
        tvStoreStatus.setText(openNow
                ? getString(R.string.settings_store_status_open_fmt, storeHoursManager.getOpenTimeLabel(), storeHoursManager.getCloseTimeLabel())
                : getString(R.string.settings_store_closed_badge));
        tvStoreStatus.setTextColor(android.graphics.Color.parseColor(openNow ? "#FF087F90" : "#FFB84053"));
    }

    private void pickTime(boolean isOpenTime) {
        int currentHour = isOpenTime ? storeHoursManager.getOpenHour() : storeHoursManager.getCloseHour();
        int currentMinute = isOpenTime ? storeHoursManager.getOpenMinute() : storeHoursManager.getCloseMinute();
        new android.app.TimePickerDialog(this, (view, hourOfDay, minute) -> {
            if (isOpenTime) {
                storeHoursManager.setHours(hourOfDay, minute, storeHoursManager.getCloseHour(), storeHoursManager.getCloseMinute());
            } else {
                storeHoursManager.setHours(storeHoursManager.getOpenHour(), storeHoursManager.getOpenMinute(), hourOfDay, minute);
            }
            refreshStoreHoursUI();
            message(getString(R.string.settings_store_hours_updated));
        }, currentHour, currentMinute, true).show();
    }

    private void setupListeners() {
        btnSaveProfile.setOnClickListener(v -> saveProfile());

        layoutChangePassword.setOnClickListener(v -> showChangePasswordDialog());

        if (layoutLanguage != null) {
            layoutLanguage.setOnClickListener(v -> vhu.edu.vn.utils.LocaleHelper.showLanguageDialog(this));
        }

        swDarkMode.setOnCheckedChangeListener((buttonView, isChecked) -> {
            if (isChecked != sessionManager.isDarkMode()) {
                sessionManager.setDarkMode(isChecked);
            }
        });

        btnAdminManage.setOnClickListener(v -> {
            startActivity(new Intent(SettingsActivity.this, ManageDrinkActivity.class));
        });

        btnLogout.setOnClickListener(v -> showLogoutConfirmationDialog());
        btnSmtp.setOnClickListener(v -> startActivity(new Intent(this,SmtpSettingsActivity.class)));

        layoutOpenTime.setOnClickListener(v -> pickTime(true));
        layoutCloseTime.setOnClickListener(v -> pickTime(false));
    }

    private void saveProfile() {
        String fullName = etProfileName.getText().toString().trim();
        String phone = etProfilePhone.getText().toString().trim();
        String address = etProfileAddress.getText().toString().trim();

        if (!Validator.isNotEmpty(fullName)) {
            etProfileName.setError(getString(R.string.settings_err_name));
            etProfileName.requestFocus();
            return;
        }

        if (!Validator.isValidPhone(phone)) {
            etProfilePhone.setError(getString(R.string.settings_err_phone));
            etProfilePhone.requestFocus();
            return;
        }

        long userId = sessionManager.getUserId();
        String email=etProfileEmail.getText().toString().trim();
        if(!Validator.isValidEmail(email)) { etProfileEmail.setError(getString(R.string.settings_err_email)); return; }
        action("profile",btnSaveProfile,repo -> repo.users.updateProfile(userId,fullName,phone,address,email),success -> {
        if (success) {
            sessionManager.updateUserProfile(fullName, phone, address);
            tvFullName.setText(fullName);
            tvAvatar.setText(getInitials(fullName));
            Toast.makeText(this, R.string.settings_profile_updated, Toast.LENGTH_SHORT).show();
        } else {
            Toast.makeText(this, R.string.settings_profile_failed, Toast.LENGTH_SHORT).show();
        }
        });
    }

    private void showChangePasswordDialog() {
        View dialogView = LayoutInflater.from(this).inflate(R.layout.dialog_change_password, null);
        EditText etOldPassword = dialogView.findViewById(R.id.et_old_password);
        EditText etNewPassword = dialogView.findViewById(R.id.et_new_password);
        EditText etConfirmPassword = dialogView.findViewById(R.id.et_confirm_password);
        TextView tvError = dialogView.findViewById(R.id.tv_dialog_error);
        View btnCancel = dialogView.findViewById(R.id.btn_dialog_cancel);
        View btnConfirm = dialogView.findViewById(R.id.btn_dialog_confirm);

        AlertDialog dialog = new AlertDialog.Builder(this)
                .setView(dialogView)
                .create();

        if (dialog.getWindow() != null) {
            dialog.getWindow().setBackgroundDrawable(new android.graphics.drawable.ColorDrawable(android.graphics.Color.TRANSPARENT));
            dialog.getWindow().getAttributes().windowAnimations = android.R.style.Animation_Dialog;
        }

        dialog.show();
        vhu.edu.vn.utils.DialogHelper.applyCompactDialogWidth(dialog, this, 310);

        if (btnCancel != null) {
            btnCancel.setOnClickListener(v -> dialog.dismiss());
        }

        if (btnConfirm != null) {
            btnConfirm.setOnClickListener(v -> {
                String oldPass = etOldPassword.getText().toString().trim();
                String newPass = etNewPassword.getText().toString().trim();
                String confirmPass = etConfirmPassword.getText().toString().trim();

                if (oldPass.isEmpty()) {
                    tvError.setText(R.string.change_pass_err_current_empty);
                    tvError.setVisibility(View.VISIBLE);
                    return;
                }

                if (!Validator.isValidPassword(newPass)) {
                    tvError.setText(R.string.change_pass_err_min);
                    tvError.setVisibility(View.VISIBLE);
                    return;
                }

                if (!newPass.equals(confirmPass)) {
                    tvError.setText(R.string.change_pass_err_mismatch);
                    tvError.setVisibility(View.VISIBLE);
                    return;
                }

                long userId = sessionManager.getUserId();
                action("password",btnConfirm,repo -> repo.users.changePassword(userId,oldPass,newPass),success -> {

                if (success) {
                    Toast.makeText(SettingsActivity.this, R.string.change_pass_success, Toast.LENGTH_SHORT).show();
                    dialog.dismiss();
                } else {
                    tvError.setText(R.string.change_pass_err_wrong_current);
                    tvError.setVisibility(View.VISIBLE);
                }
                });
            });
        }
    }

    private void showLogoutConfirmationDialog() {
        vhu.edu.vn.utils.DialogHelper.showConfirmDialog(
                this,
                R.drawable.ic_log_out,
                getString(R.string.logout_confirm_title),
                getString(R.string.logout_confirm_msg),
                getString(R.string.settings_logout_btn),
                getString(R.string.common_cancel),
                true,
                () -> {
                    sessionManager.logout();
                    Toast.makeText(SettingsActivity.this, R.string.main_logged_out, Toast.LENGTH_SHORT).show();
                    Intent intent = new Intent(SettingsActivity.this, LoginActivity.class);
                    intent.setFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TASK);
                    startActivity(intent);
                    finish();
                }
        );
    }

    private void updateCartBadge() {
        if(sessionManager.isAdmin()) { bottomNav.setCartBadgeCount(0); return; }
        long userId=sessionManager.getUserId();
        load("cartBadge",repo -> repo.cart.getCartItemCount(userId),count -> bottomNav.setCartBadgeCount(count));
    }

    private void setupBottomNav() {
        boolean isAdmin = sessionManager.isAdmin();
        bottomNav = new vhu.edu.vn.ui.common.BottomNavController(this)
                .setup(isAdmin, vhu.edu.vn.ui.common.BottomNavController.Tab.ACCOUNT);

        if (isAdmin) {
            bottomNav.getItemView(vhu.edu.vn.ui.common.BottomNavController.Tab.MENU)
                    .setOnClickListener(v -> navigateWithGlowTransition(ManageDrinkActivity.class, bottomNav.getGlowBubble()));
            bottomNav.getItemView(vhu.edu.vn.ui.common.BottomNavController.Tab.CART)
                    .setOnClickListener(v -> navigateWithGlowTransition(CustomerManageActivity.class, bottomNav.getGlowBubble()));
        } else {
            bottomNav.getItemView(vhu.edu.vn.ui.common.BottomNavController.Tab.MENU).setOnClickListener(v -> {
                Intent intent = new Intent(SettingsActivity.this, MainActivity.class);
                intent.setFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP | Intent.FLAG_ACTIVITY_SINGLE_TOP);
                navigateWithGlowTransition(intent, bottomNav.getGlowBubble());
            });
            bottomNav.getItemView(vhu.edu.vn.ui.common.BottomNavController.Tab.CART)
                    .setOnClickListener(v -> navigateWithGlowTransition(CartActivity.class, bottomNav.getGlowBubble()));
        }

        bottomNav.getItemView(vhu.edu.vn.ui.common.BottomNavController.Tab.VOUCHERS)
                .setOnClickListener(v -> navigateWithGlowTransition(VoucherManageActivity.class, bottomNav.getGlowBubble()));

        bottomNav.getItemView(vhu.edu.vn.ui.common.BottomNavController.Tab.ORDERS)
                .setOnClickListener(v -> navigateWithGlowTransition(OrderHistoryActivity.class, bottomNav.getGlowBubble()));

        bottomNav.getItemView(vhu.edu.vn.ui.common.BottomNavController.Tab.ACCOUNT).setOnClickListener(v -> {
            // Đang ở SettingsActivity rồi
        });
    }

    @Override protected void onSaveInstanceState(Bundle out) {
        if(etProfileName!=null) {
            out.putString("draftName",etProfileName.getText().toString());
            out.putString("draftPhone",etProfilePhone.getText().toString());
            out.putString("draftAddress",etProfileAddress.getText().toString());
            out.putString("draftEmail",etProfileEmail.getText().toString());
        }
        super.onSaveInstanceState(out);
    }
    private String getInitials(String fullName) {
        if (fullName == null || fullName.trim().isEmpty()) return "KH";
        String[] parts = fullName.trim().split("\\s+");
        if (parts.length == 1) {
            return parts[0].substring(0, Math.min(2, parts[0].length())).toUpperCase();
        } else {
            String first = parts[parts.length - 2].substring(0, 1).toUpperCase();
            String second = parts[parts.length - 1].substring(0, 1).toUpperCase();
            return first + second;
        }
    }
}
