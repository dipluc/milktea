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

public class LoginActivity extends vhu.edu.vn.ui.common.BaseActivity {

    private EditText etUsername;
    private EditText etPassword;
    private ImageView ivTogglePassword;
    private ImageView ivMenu;
    private View layoutCbRemember;
    private ImageView ivCbRemember;
    private CheckBox cbRemember;
    private Button btnLogin;
    private TextView tvRegister;

    private SessionManager sessionManager;
    private boolean isPasswordVisible = false;
    private boolean isRememberChecked = true;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);

        sessionManager = new SessionManager(this);
        sessionManager.applyTheme();

        // Nếu đã đăng nhập trước đó và được ghi nhớ, chuyển thẳng vào màn hình chính theo vai trò
        if (sessionManager.isLoggedIn()) {
            startActivity(new Intent(LoginActivity.this, getHomeActivityClass(sessionManager.isAdmin())));
            finish();
            return;
        }

        vhu.edu.vn.databinding.ActivityLoginBinding binding = vhu.edu.vn.databinding.ActivityLoginBinding.inflate(getLayoutInflater());
        setContentView(binding.getRoot());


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
            ivMenu.setOnClickListener(v -> vhu.edu.vn.utils.LocaleHelper.showLanguageDialog(this));
        }

        btnLogin.setOnClickListener(v -> handleLogin());
        watch("login",true,(User user) -> completeLogin(user));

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

    private void handleLogin() {
        String username=etUsername.getText().toString().trim(), password=etPassword.getText().toString();
        if(username.isEmpty() || password.isEmpty()) { message(getString(R.string.login_error_empty)); return; }
        action("login",btnLogin,repo -> repo.users.loginIgnoringActiveState(username,password),this::completeLogin);
    }
    private void completeLogin(User user) {
        if(user==null) { etPassword.setError(getString(R.string.login_error_invalid)); return; }
        if(!user.isActive()) { message(getString(R.string.login_error_locked)); return; }
        sessionManager.saveUser(user,isRememberChecked);
        Intent intent=new Intent(this,getHomeActivityClass(user.getRole() == 1));
        intent.setFlags(Intent.FLAG_ACTIVITY_NEW_TASK|Intent.FLAG_ACTIVITY_CLEAR_TASK);
        startActivity(intent); finish();
    }

    private Class<?> getHomeActivityClass(boolean isAdmin) {
        return isAdmin ? ManageDrinkActivity.class : MainActivity.class;
    }
}
