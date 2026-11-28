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

public class RegisterActivity extends AppCompatActivity {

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

    private UserDAO userDAO;
    private boolean isPasswordVisible = false;
    private boolean isConfirmPasswordVisible = false;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_register);

        userDAO = new UserDAO(this);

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
        tvStatusBadge.setText("BẮT ĐẦU MỘT NGÀY DỊU ÊM");
        tvStatusBadge.setTextColor(Color.parseColor("#087F90"));
        tvStatusBadge.setBackgroundResource(R.drawable.bg_badge_teal);

        etUsername.setBackgroundResource(R.drawable.bg_rounded_input);
        tvUsernameError.setText("4–20 ký tự không dấu, không khoảng trắng; chưa được dùng.");
        tvUsernameError.setTextColor(Color.parseColor("#667B84"));

        etFullName.setBackgroundResource(R.drawable.bg_rounded_input);
        tvFullNameError.setVisibility(View.GONE);

        etPhone.setBackgroundResource(R.drawable.bg_rounded_input);
        tvPhoneError.setText("10 chữ số, bắt đầu bằng 0.");
        tvPhoneError.setTextColor(Color.parseColor("#667B84"));

        layoutPassword.setBackgroundResource(R.drawable.bg_rounded_input);
        tvPasswordError.setVisibility(View.GONE);

        layoutConfirmPassword.setBackgroundResource(R.drawable.bg_rounded_input);
        tvConfirmPasswordError.setVisibility(View.GONE);

        btnRegister.setText("Tạo tài khoản");
    }

    private void setErrorState() {
        tvStatusBadge.setText("KIỂM TRA LẠI THÔNG TIN");
        tvStatusBadge.setTextColor(Color.parseColor("#B84053"));
        tvStatusBadge.setBackgroundResource(R.drawable.bg_badge_pink);
        btnRegister.setText("Kiểm tra & tạo tài khoản");
    }

    private void handleRegister() {
        resetErrors();

        String username = etUsername.getText().toString().trim();
        String fullName = etFullName.getText().toString().trim();
        String phone = etPhone.getText().toString().trim();
        String password = etPassword.getText().toString();
        String confirmPassword = etConfirmPassword.getText().toString();

        boolean hasError = false;

        if (!Validator.isValidUsername(username)) {
            setErrorState();
            etUsername.setBackgroundResource(R.drawable.bg_rounded_input_error);
            tvUsernameError.setText("Dùng 4–20 ký tự không dấu, không có khoảng trắng.");
            tvUsernameError.setTextColor(Color.parseColor("#B84053"));
            if (!hasError) etUsername.requestFocus();
            hasError = true;
        } else if (userDAO.isUsernameExists(username)) {
            setErrorState();
            etUsername.setBackgroundResource(R.drawable.bg_rounded_input_error);
            tvUsernameError.setText("Tên đăng nhập này đã có người sử dụng.");
            tvUsernameError.setTextColor(Color.parseColor("#B84053"));
            if (!hasError) etUsername.requestFocus();
            hasError = true;
        }

        if (!Validator.isNotEmpty(fullName)) {
            setErrorState();
            etFullName.setBackgroundResource(R.drawable.bg_rounded_input_error);
            tvFullNameError.setVisibility(View.VISIBLE);
            tvFullNameError.setText("Vui lòng nhập họ và tên của bạn.");
            if (!hasError) etFullName.requestFocus();
            hasError = true;
        }

        if (!Validator.isValidPhone(phone)) {
            setErrorState();
            etPhone.setBackgroundResource(R.drawable.bg_rounded_input_error);
            tvPhoneError.setText("Số điện thoại cần đủ 10 chữ số và bắt đầu bằng 0.");
            tvPhoneError.setTextColor(Color.parseColor("#B84053"));
            if (!hasError) etPhone.requestFocus();
            hasError = true;
        }

        if (!Validator.isValidPassword(password)) {
            setErrorState();
            layoutPassword.setBackgroundResource(R.drawable.bg_rounded_input_error);
            tvPasswordError.setVisibility(View.VISIBLE);
            tvPasswordError.setText("Mật khẩu cần tối thiểu 6 ký tự.");
            if (!hasError) etPassword.requestFocus();
            hasError = true;
        }

        if (!password.equals(confirmPassword)) {
            setErrorState();
            layoutConfirmPassword.setBackgroundResource(R.drawable.bg_rounded_input_error);
            tvConfirmPasswordError.setVisibility(View.VISIBLE);
            tvConfirmPasswordError.setText("Mật khẩu xác nhận không trùng khớp.");
            if (!hasError) etConfirmPassword.requestFocus();
            hasError = true;
        }

        if (hasError) {
            Toast.makeText(this, "Vui lòng kiểm tra lại các trường có thông báo đỏ", Toast.LENGTH_SHORT).show();
            return;
        }

        long newId = userDAO.register(username, password, fullName, phone, "");
        if (newId > 0) {
            Toast.makeText(this, "Đăng ký thành công! Vui lòng đăng nhập.", Toast.LENGTH_LONG).show();
            finish();
        } else {
            Toast.makeText(this, "Đăng ký thất bại, vui lòng thử lại!", Toast.LENGTH_SHORT).show();
        }
    }
}
