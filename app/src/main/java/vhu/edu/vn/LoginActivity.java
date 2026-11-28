package vhu.edu.vn;

import android.content.Intent;
import android.os.Bundle;
import android.text.InputType;
import android.view.View;
import android.widget.Button;
import android.widget.CheckBox;
import android.widget.EditText;
import android.widget.ImageView;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.app.AppCompatActivity;

import vhu.edu.vn.dao.UserDAO;
import vhu.edu.vn.models.User;
import vhu.edu.vn.utils.SessionManager;

public class LoginActivity extends AppCompatActivity {

    private EditText etUsername;
    private EditText etPassword;
    private ImageView ivTogglePassword;
    private ImageView ivMenu;
    private View layoutCbRemember;
    private ImageView ivCbRemember;
    private CheckBox cbRemember;
    private Button btnLogin;
    private TextView tvRegister;

    private UserDAO userDAO;
    private SessionManager sessionManager;
    private boolean isPasswordVisible = false;
    private boolean isRememberChecked = true;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);

        sessionManager = new SessionManager(this);
        sessionManager.applyTheme();

        // Nếu đã đăng nhập trước đó và được ghi nhớ, chuyển thẳng vào MainActivity
        if (sessionManager.isLoggedIn()) {
            startActivity(new Intent(LoginActivity.this, MainActivity.class));
            finish();
            return;
        }

        setContentView(R.layout.activity_login);

        userDAO = new UserDAO(this);

        etUsername = findViewById(R.id.et_username);
        etPassword = findViewById(R.id.et_password);
        ivTogglePassword = findViewById(R.id.iv_toggle_password);
        ivMenu = findViewById(R.id.iv_menu);
        layoutCbRemember = findViewById(R.id.layout_cb_remember);
        ivCbRemember = findViewById(R.id.iv_cb_remember);
        cbRemember = findViewById(R.id.cb_remember);
        btnLogin = findViewById(R.id.btn_login);
        tvRegister = findViewById(R.id.tv_register);

        TextView tvForgotPassword = findViewById(R.id.tv_forgot_password);
        if (tvForgotPassword != null) {
            tvForgotPassword.setOnClickListener(v -> {
                startActivity(new Intent(LoginActivity.this, ForgotPasswordActivity.class));
            });
        }

        if (layoutCbRemember != null && ivCbRemember != null) {
            layoutCbRemember.setOnClickListener(v -> {
                isRememberChecked = !isRememberChecked;
                if (cbRemember != null) cbRemember.setChecked(isRememberChecked);
                ivCbRemember.setImageResource(isRememberChecked ? R.drawable.ic_checkbox_checked : R.drawable.ic_checkbox_unchecked);
            });
        }

        if (ivTogglePassword != null) {
            ivTogglePassword.setOnClickListener(v -> togglePasswordVisibility());
        }

        if (ivMenu != null) {
            ivMenu.setOnClickListener(v -> showAboutDialog());
        }

        btnLogin.setOnClickListener(v -> handleLogin());

        tvRegister.setOnClickListener(v -> {
            startActivity(new Intent(LoginActivity.this, RegisterActivity.class));
        });
    }

    private void togglePasswordVisibility() {
        if (isPasswordVisible) {
            etPassword.setInputType(InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_VARIATION_PASSWORD);
            ivTogglePassword.setImageResource(R.drawable.ic_eye_off);
            isPasswordVisible = false;
        } else {
            etPassword.setInputType(InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_VARIATION_VISIBLE_PASSWORD);
            ivTogglePassword.setImageResource(R.drawable.ic_circle);
            isPasswordVisible = true;
        }
        etPassword.setSelection(etPassword.getText().length());
    }

    private void showAboutDialog() {
        new AlertDialog.Builder(this)
                .setTitle("Trà Chưa")
                .setMessage("Trà Chưa - Một chút ngọt. Một chút mơ.\nPhiên bản 1.0\nCửa hàng: 24 Nguyễn Trãi, P. Bến Thành, TP.HCM\nGiờ mở cửa: 08:00 - 22:00")
                .setPositiveButton("Đóng", null)
                .show();
    }

    private void handleLogin() {
        String username = etUsername.getText().toString().trim();
        String password = etPassword.getText().toString();

        if (username.isEmpty() || password.isEmpty()) {
            Toast.makeText(this, "Vui lòng nhập đầy đủ tên đăng nhập và mật khẩu", Toast.LENGTH_SHORT).show();
            return;
        }

        User user = userDAO.login(username, password);
        if (user != null) {
            if (cbRemember == null || cbRemember.isChecked()) {
                sessionManager.saveUser(user);
            }
            Toast.makeText(this, "Đăng nhập thành công! Chào " + user.getFullName(), Toast.LENGTH_SHORT).show();
            startActivity(new Intent(LoginActivity.this, MainActivity.class));
            finish();
        } else {
            Toast.makeText(this, "Tên đăng nhập hoặc mật khẩu không chính xác", Toast.LENGTH_LONG).show();
        }
    }
}
