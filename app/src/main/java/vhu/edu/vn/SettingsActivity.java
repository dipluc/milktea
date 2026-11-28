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
import vhu.edu.vn.utils.Validator;

public class SettingsActivity extends AppCompatActivity {

    private SessionManager sessionManager;
    private UserDAO userDAO;
    private CartDAO cartDAO;
    private User currentUser;

    // Views
    private ImageView btnBack;
    private TextView tvAvatar, tvFullName, tvUsernameRole;
    private EditText etProfileName, etProfilePhone, etProfileAddress;
    private Button btnSaveProfile, btnAdminManage, btnLogout;
    private LinearLayout layoutChangePassword;
    private SwitchCompat swDarkMode;

    // Bottom Navigation
    private LinearLayout navMenu, navCart, navOrders, navAccount;
    private TextView tvNavCart;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);

        sessionManager = new SessionManager(this);
        sessionManager.applyTheme();

        if (!sessionManager.isLoggedIn()) {
            startActivity(new Intent(SettingsActivity.this, LoginActivity.class));
            finish();
            return;
        }

        EdgeToEdge.enable(this);
        setContentView(R.layout.activity_settings);

        View rootView = findViewById(R.id.settings_root);
        if (rootView != null) {
            ViewCompat.setOnApplyWindowInsetsListener(rootView, (v, insets) -> {
                Insets systemBars = insets.getInsets(WindowInsetsCompat.Type.systemBars());
                v.setPadding(systemBars.left, systemBars.top, systemBars.right, systemBars.bottom);
                return insets;
            });
        }

        userDAO = new UserDAO(this);
        cartDAO = new CartDAO(this);

        initViews();
        loadUserData();
        setupListeners();
        setupBottomNav();
    }

    @Override
    protected void onResume() {
        super.onResume();
        loadUserData();
        updateCartBadge();
    }

    private void initViews() {
        btnBack = findViewById(R.id.arrow_left);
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
        swDarkMode = findViewById(R.id.sw_dark_mode);

        navMenu = findViewById(R.id.nav_menu);
        navCart = findViewById(R.id.nav_cart);
        navOrders = findViewById(R.id.nav_orders);
        navAccount = findViewById(R.id.nav_account);
        tvNavCart = findViewById(R.id.tv_nav_cart);
    }

    private void loadUserData() {
        long userId = sessionManager.getUserId();
        currentUser = userDAO.getUserById(userId);

        if (currentUser == null) {
            // Dùng tạm thông tin từ Session
            currentUser = new User(
                    userId,
                    sessionManager.getUsername(),
                    "",
                    "",
                    sessionManager.getFullName(),
                    sessionManager.getPhone(),
                    sessionManager.getAddress(),
                    sessionManager.getRole()
            );
        }

        tvFullName.setText(currentUser.getFullName());
        tvAvatar.setText(getInitials(currentUser.getFullName()));

        String roleStr = currentUser.getRole() == 1 ? "Quản trị viên" : "Khách hàng";
        tvUsernameRole.setText("@" + currentUser.getUsername() + " • " + roleStr);

        etProfileName.setText(currentUser.getFullName());
        etProfilePhone.setText(currentUser.getPhone());
        etProfileAddress.setText(currentUser.getAddress() != null ? currentUser.getAddress() : "");

        // Hiển thị nút Admin nếu role == 1
        btnAdminManage.setVisibility(currentUser.getRole() == 1 ? View.VISIBLE : View.GONE);

        // Trạng thái Dark mode
        swDarkMode.setChecked(sessionManager.isDarkMode());
    }

    private void setupListeners() {
        btnBack.setOnClickListener(v -> finish());

        btnSaveProfile.setOnClickListener(v -> saveProfile());

        layoutChangePassword.setOnClickListener(v -> showChangePasswordDialog());

        swDarkMode.setOnCheckedChangeListener((buttonView, isChecked) -> {
            if (isChecked != sessionManager.isDarkMode()) {
                sessionManager.setDarkMode(isChecked);
            }
        });

        btnAdminManage.setOnClickListener(v -> {
            startActivity(new Intent(SettingsActivity.this, ManageDrinkActivity.class));
        });

        btnLogout.setOnClickListener(v -> showLogoutConfirmationDialog());
    }

    private void saveProfile() {
        String fullName = etProfileName.getText().toString().trim();
        String phone = etProfilePhone.getText().toString().trim();
        String address = etProfileAddress.getText().toString().trim();

        if (!Validator.isNotEmpty(fullName)) {
            etProfileName.setError("Vui lòng nhập họ và tên");
            etProfileName.requestFocus();
            return;
        }

        if (!Validator.isValidPhone(phone)) {
            etProfilePhone.setError("Số điện thoại không hợp lệ (10 chữ số, bắt đầu bằng 0)");
            etProfilePhone.requestFocus();
            return;
        }

        long userId = sessionManager.getUserId();
        boolean success = userDAO.updateProfile(userId, fullName, phone, address);

        if (success) {
            sessionManager.updateUserProfile(fullName, phone, address);
            tvFullName.setText(fullName);
            tvAvatar.setText(getInitials(fullName));
            Toast.makeText(this, "Cập nhật thông tin thành công!", Toast.LENGTH_SHORT).show();
        } else {
            Toast.makeText(this, "Cập nhật thất bại. Vui lòng thử lại!", Toast.LENGTH_SHORT).show();
        }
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

        if (btnCancel != null) {
            btnCancel.setOnClickListener(v -> dialog.dismiss());
        }

        if (btnConfirm != null) {
            btnConfirm.setOnClickListener(v -> {
                String oldPass = etOldPassword.getText().toString().trim();
                String newPass = etNewPassword.getText().toString().trim();
                String confirmPass = etConfirmPassword.getText().toString().trim();

                if (oldPass.isEmpty()) {
                    tvError.setText("Vui lòng nhập mật khẩu hiện tại");
                    tvError.setVisibility(View.VISIBLE);
                    return;
                }

                if (!Validator.isValidPassword(newPass)) {
                    tvError.setText("Mật khẩu mới phải có tối thiểu 6 ký tự");
                    tvError.setVisibility(View.VISIBLE);
                    return;
                }

                if (!newPass.equals(confirmPass)) {
                    tvError.setText("Mật khẩu xác nhận không khớp");
                    tvError.setVisibility(View.VISIBLE);
                    return;
                }

                long userId = sessionManager.getUserId();
                boolean success = userDAO.changePassword(userId, oldPass, newPass);

                if (success) {
                    Toast.makeText(SettingsActivity.this, "Đổi mật khẩu thành công!", Toast.LENGTH_SHORT).show();
                    dialog.dismiss();
                } else {
                    tvError.setText("Mật khẩu hiện tại không chính xác!");
                    tvError.setVisibility(View.VISIBLE);
                }
            });
        }
    }

    private void showLogoutConfirmationDialog() {
        vhu.edu.vn.utils.DialogHelper.showConfirmDialog(
                this,
                R.drawable.ic_log_out,
                "Xác nhận đăng xuất?",
                "Bạn có chắc chắn muốn đăng xuất khỏi tài khoản Trà Chưa?",
                "Đăng xuất",
                "Hủy",
                true,
                () -> {
                    sessionManager.logout();
                    Toast.makeText(SettingsActivity.this, "Đã đăng xuất", Toast.LENGTH_SHORT).show();
                    Intent intent = new Intent(SettingsActivity.this, LoginActivity.class);
                    intent.setFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TASK);
                    startActivity(intent);
                    finish();
                }
        );
    }

    private void updateCartBadge() {
        long userId = sessionManager.getUserId();
        int cartCount = cartDAO.getCartItemCount(userId);
        if (tvNavCart != null) {
            if (cartCount > 0) {
                tvNavCart.setText("Giỏ hàng · " + cartCount);
            } else {
                tvNavCart.setText("Giỏ hàng");
            }
        }
    }

    private void setupBottomNav() {
        navMenu.setOnClickListener(v -> {
            Intent intent = new Intent(SettingsActivity.this, MainActivity.class);
            intent.setFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP | Intent.FLAG_ACTIVITY_SINGLE_TOP);
            startActivity(intent);
            overridePendingTransition(0, 0);
            finish();
        });

        navCart.setOnClickListener(v -> {
            startActivity(new Intent(SettingsActivity.this, CartActivity.class));
            overridePendingTransition(0, 0);
            finish();
        });

        navOrders.setOnClickListener(v -> {
            startActivity(new Intent(SettingsActivity.this, OrderHistoryActivity.class));
            overridePendingTransition(0, 0);
            finish();
        });

        navAccount.setOnClickListener(v -> {
            // Đang ở SettingsActivity rồi
        });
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
