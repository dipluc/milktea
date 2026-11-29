package vhu.edu.vn;

import android.graphics.Color;
import android.os.Bundle;
import android.text.InputType;
import android.view.View;
import android.widget.Button;
import android.widget.EditText;
import android.widget.ImageView;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;

import vhu.edu.vn.dao.UserDAO;
import vhu.edu.vn.utils.Validator;

public class RegisterActivity extends vhu.edu.vn.ui.common.BaseActivity {

    private TextView tvStatusBadge;
    private EditText etUsername;
    private TextView tvUsernameError;
    private EditText etFullName;
    private TextView tvFullNameError;
    private EditText etPhone;
    private TextView tvPhoneError;
    private View layoutPassword;
    private EditText etPassword;
    private ImageView ivTogglePassword;
    private TextView tvPasswordError;
    private View layoutConfirmPassword;
    private EditText etConfirmPassword;
    private ImageView ivToggleConfirmPassword;
    private TextView tvConfirmPasswordError;
    private Button btnRegister;
    private Button btnToLogin;
    private View btnBack;

    private EditText etEmail;
    private TextView tvEmailError;
    private boolean isPasswordVisible = false;
    private boolean isConfirmPasswordVisible = false;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        vhu.edu.vn.databinding.ActivityRegisterBinding binding = vhu.edu.vn.databinding.ActivityRegisterBinding.inflate(getLayoutInflater());
        setContentView(binding.getRoot());

        etEmail = findViewById(R.id.et_register_email);
        tvEmailError = findViewById(R.id.tv_email_error);

        watch("register",true,(Long id) -> { message(getString(R.string.register_success)); finish(); });
        btnBack = findViewById(R.id.arrow_left);
        tvStatusBadge = findViewById(R.id.tv_status_badge);
        etUsername = findViewById(R.id.et_register_username);
        tvUsernameError = findViewById(R.id.tv_username_error);
        etFullName = findViewById(R.id.et_register_full_name);
        tvFullNameError = findViewById(R.id.tv_full_name_error);
        etPhone = findViewById(R.id.et_register_phone);
        tvPhoneError = findViewById(R.id.tv_phone_error);
        layoutPassword = findViewById(R.id.layout_password);
        etPassword = findViewById(R.id.et_register_password);
        ivTogglePassword = findViewById(R.id.iv_toggle_register_password);
        tvPasswordError = findViewById(R.id.tv_password_error);
        layoutConfirmPassword = findViewById(R.id.layout_confirm_password);
        etConfirmPassword = findViewById(R.id.et_register_confirm_password);
        ivToggleConfirmPassword = findViewById(R.id.iv_toggle_register_confirm_password);
        tvConfirmPasswordError = findViewById(R.id.tv_confirm_password_error);
        btnRegister = findViewById(R.id.btn_register);
        btnToLogin = findViewById(R.id.btn_to_login);

        if (btnBack != null) {
            btnBack.setOnClickListener(v -> finish());
        }

        if (btnToLogin != null) {
            btnToLogin.setOnClickListener(v -> finish());
        }

        if (ivTogglePassword != null) {
            ivTogglePassword.setOnClickListener(v -> togglePassword());
        }

        if (ivToggleConfirmPassword != null) {
            ivToggleConfirmPassword.setOnClickListener(v -> toggleConfirmPassword());
        }

        if (btnRegister != null) {
            btnRegister.setOnClickListener(v -> handleRegister());
        }
    }

    private void togglePassword() {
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

    private void toggleConfirmPassword() {
        if (isConfirmPasswordVisible) {
            etConfirmPassword.setInputType(InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_VARIATION_PASSWORD);
            ivToggleConfirmPassword.setImageResource(R.drawable.ic_eye_off);
            isConfirmPasswordVisible = false;
        } else {
            etConfirmPassword.setInputType(InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_VARIATION_VISIBLE_PASSWORD);
            ivToggleConfirmPassword.setImageResource(R.drawable.ic_circle);
            isConfirmPasswordVisible = true;
        }
        etConfirmPassword.setSelection(etConfirmPassword.getText().length());
    }

    private void resetErrors() {
        tvStatusBadge.setText(R.string.register_badge);
        tvStatusBadge.setTextColor(Color.parseColor("#087F90"));
        tvStatusBadge.setBackgroundResource(R.drawable.bg_badge_teal);

        etUsername.setBackgroundResource(R.drawable.bg_rounded_input);
        tvUsernameError.setText(R.string.register_username_help);
        tvUsernameError.setTextColor(Color.parseColor("#667B84"));

        etFullName.setBackgroundResource(R.drawable.bg_rounded_input);
        tvFullNameError.setVisibility(View.GONE);

        etPhone.setBackgroundResource(R.drawable.bg_rounded_input);
        tvPhoneError.setText(R.string.register_phone_help);
        tvPhoneError.setTextColor(Color.parseColor("#667B84"));

        etEmail.setBackgroundResource(R.drawable.bg_rounded_input);
        etEmail.setError(null);
        if (tvEmailError != null) {
            tvEmailError.setText(R.string.register_email_help);
            tvEmailError.setTextColor(Color.parseColor("#667B84"));
        }

        layoutPassword.setBackgroundResource(R.drawable.bg_rounded_input);
        tvPasswordError.setVisibility(View.GONE);

        layoutConfirmPassword.setBackgroundResource(R.drawable.bg_rounded_input);
        tvConfirmPasswordError.setVisibility(View.GONE);

        btnRegister.setText(R.string.register_submit);
    }

    private void setErrorState() {
        tvStatusBadge.setText(R.string.register_badge_check);
        tvStatusBadge.setTextColor(Color.parseColor("#B84053"));
        tvStatusBadge.setBackgroundResource(R.drawable.bg_badge_pink);
        btnRegister.setText(R.string.register_submit_check);
    }

    private void handleRegister() {
        resetErrors();

        String username = etUsername.getText().toString().trim();
        String fullName = etFullName.getText().toString().trim();
        String phone = etPhone.getText().toString().trim();
        String email = etEmail.getText().toString().trim();
        String password = etPassword.getText().toString();
        String confirmPassword = etConfirmPassword.getText().toString();

        boolean hasError = false;

        if (!Validator.isValidUsername(username)) {
            setErrorState();
            etUsername.setBackgroundResource(R.drawable.bg_rounded_input_error);
            tvUsernameError.setText(R.string.register_username_error);
            tvUsernameError.setTextColor(Color.parseColor("#B84053"));
            if (!hasError) etUsername.requestFocus();
            hasError = true;
        }

        if (!Validator.isNotEmpty(fullName)) {
            setErrorState();
            etFullName.setBackgroundResource(R.drawable.bg_rounded_input_error);
            tvFullNameError.setVisibility(View.VISIBLE);
            tvFullNameError.setText(R.string.register_fullname_error);
            if (!hasError) etFullName.requestFocus();
            hasError = true;
        }

        if (!Validator.isValidPhone(phone)) {
            setErrorState();
            etPhone.setBackgroundResource(R.drawable.bg_rounded_input_error);
            tvPhoneError.setText(R.string.register_phone_error);
            tvPhoneError.setTextColor(Color.parseColor("#B84053"));
            if (!hasError) etPhone.requestFocus();
            hasError = true;
        }

        if (!Validator.isValidEmail(email)) {
            setErrorState();
            etEmail.setBackgroundResource(R.drawable.bg_rounded_input_error);
            if (tvEmailError != null) {
                tvEmailError.setText(R.string.register_email_error);
                tvEmailError.setTextColor(Color.parseColor("#B84053"));
            }
            if (!hasError) etEmail.requestFocus();
            hasError = true;
        }

        if (!Validator.isValidPassword(password)) {
            setErrorState();
            layoutPassword.setBackgroundResource(R.drawable.bg_rounded_input_error);
            tvPasswordError.setVisibility(View.VISIBLE);
            tvPasswordError.setText(R.string.register_password_error);
            if (!hasError) etPassword.requestFocus();
            hasError = true;
        }

        if (!password.equals(confirmPassword)) {
            setErrorState();
            layoutConfirmPassword.setBackgroundResource(R.drawable.bg_rounded_input_error);
            tvConfirmPasswordError.setVisibility(View.VISIBLE);
            tvConfirmPasswordError.setText(R.string.register_confirm_error);
            if (!hasError) etConfirmPassword.requestFocus();
            hasError = true;
        }

        if (hasError) {
            Toast.makeText(this, R.string.register_fix_fields, Toast.LENGTH_SHORT).show();
            return;
        }

        String errUserTaken = getString(R.string.register_error_username_taken);
        String errEmailTaken = getString(R.string.register_error_email_taken);
        String errFailed = getString(R.string.register_error_failed);
        action("register",btnRegister,repo -> {
            if(repo.users.isUsernameExists(username)) throw new IllegalArgumentException(errUserTaken);
            if(repo.users.isEmailExists(email, -1)) throw new IllegalArgumentException(errEmailTaken);
            long id=repo.users.registerWithEmail(username,password,fullName,phone,"",email);
            if(id<=0) throw new IllegalStateException(errFailed);
            return id;
        },id -> { message(getString(R.string.register_success)); finish(); });
    }
}
