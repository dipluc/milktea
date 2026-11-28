package vhu.edu.vn;

import android.os.Bundle;
import android.text.TextUtils;
import android.view.LayoutInflater;
import android.view.View;
import android.widget.Button;
import android.widget.EditText;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.app.AppCompatActivity;

import vhu.edu.vn.dao.UserDAO;
import vhu.edu.vn.models.User;
import vhu.edu.vn.utils.EmailSender;

public class ForgotPasswordActivity extends AppCompatActivity {

    private ImageView ivBack;
    private ImageView ivConfigSmtp;
    private EditText etEmail;
    private Button btnSendOtp;
    private LinearLayout layoutOtpStep;
    private EditText etOtp;
    private EditText etNewPassword;
    private EditText etConfirmPassword;
    private Button btnResetPassword;
    private TextView tvSmtpStatus;
    private TextView tvConfigHint;

    private UserDAO userDAO;
    private User targetUser;
    private String generatedOtp = "";

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_forgot_password);

        userDAO = new UserDAO(this);

        ivBack = findViewById(R.id.iv_back);
        ivConfigSmtp = findViewById(R.id.iv_config_smtp);
        etEmail = findViewById(R.id.et_email);
        btnSendOtp = findViewById(R.id.btn_send_otp);
        layoutOtpStep = findViewById(R.id.layout_otp_step);
        etOtp = findViewById(R.id.et_otp);
        etNewPassword = findViewById(R.id.et_new_password);
        etConfirmPassword = findViewById(R.id.et_confirm_password);
        btnResetPassword = findViewById(R.id.btn_reset_password);
        tvSmtpStatus = findViewById(R.id.tv_smtp_status);
        tvConfigHint = findViewById(R.id.tv_config_hint);

        ivBack.setOnClickListener(v -> finish());

        View.OnClickListener configSmtpListener = v -> showSmtpConfigDialog();
        ivConfigSmtp.setOnClickListener(configSmtpListener);
        tvConfigHint.setOnClickListener(configSmtpListener);

        updateSmtpStatusUI();

        btnSendOtp.setOnClickListener(v -> handleSendOtp());
        btnResetPassword.setOnClickListener(v -> handleResetPassword());
    }

    private void updateSmtpStatusUI() {
        String smtpUser = EmailSender.getSmtpUser(this);
        if (!TextUtils.isEmpty(smtpUser)) {
            tvSmtpStatus.setText("Đang dùng Gmail SMTP: " + smtpUser);
        } else {
            tvSmtpStatus.setText("Chế độ: Gửi OTP giả lập + Mã thông báo trực tiếp trên ứng dụng");
        }
    }

    private void showSmtpConfigDialog() {
        AlertDialog.Builder builder = new AlertDialog.Builder(this);
        builder.setTitle("⚙ Cấu hình Gmail SMTP thật");

        LinearLayout layout = new LinearLayout(this);
        layout.setOrientation(LinearLayout.VERTICAL);
        layout.setPadding(40, 20, 40, 10);

        TextView tvDesc = new TextView(this);
        tvDesc.setText("Nhập Gmail và Mật khẩu ứng dụng (App Password 16 ký tự) của Google để gửi Email thật:");
        tvDesc.setTextSize(13);
        layout.addView(tvDesc);

        final EditText etSmtpUser = new EditText(this);
        etSmtpUser.setHint("Gmail của bạn (VD: trachua@gmail.com)");
        etSmtpUser.setText(EmailSender.getSmtpUser(this));
        layout.addView(etSmtpUser);

        final EditText etSmtpPass = new EditText(this);
        etSmtpPass.setHint("Mật khẩu ứng dụng (App Password)");
        etSmtpPass.setText(EmailSender.getSmtpPass(this));
        layout.addView(etSmtpPass);

        builder.setView(layout);

        builder.setPositiveButton("Lưu cấu hình", (dialog, which) -> {
            String user = etSmtpUser.getText().toString().trim();
            String pass = etSmtpPass.getText().toString().trim();
            EmailSender.saveSmtpConfig(this, user, pass);
            updateSmtpStatusUI();
            Toast.makeText(this, "Đã lưu cấu hình Email thành công!", Toast.LENGTH_SHORT).show();
        });

        builder.setNegativeButton("Xóa cấu hình", (dialog, which) -> {
            EmailSender.saveSmtpConfig(this, "", "");
            updateSmtpStatusUI();
            Toast.makeText(this, "Đã chuyển sang chế độ giả lập thông báo OTP!", Toast.LENGTH_SHORT).show();
        });

        builder.setNeutralButton("Hủy", (dialog, which) -> dialog.dismiss());
        builder.show();
    }

    private void handleSendOtp() {
        String input = etEmail.getText().toString().trim();
        if (TextUtils.isEmpty(input)) {
            etEmail.setError("Vui lòng nhập Email hoặc Tên đăng nhập");
            return;
        }

        targetUser = userDAO.getUserByUsernameOrEmail(input);
        if (targetUser == null) {
            Toast.makeText(this, "Không tìm thấy tài khoản với Email/Tên đăng nhập này!", Toast.LENGTH_LONG).show();
            return;
        }

        String recipientEmail = !TextUtils.isEmpty(targetUser.getEmail()) ? targetUser.getEmail() : (targetUser.getUsername() + "@gmail.com");

        // Tạo mã OTP 6 chữ số ngẫu nhiên
        int randomCode = (int) (Math.random() * 900000) + 100000;
        generatedOtp = String.valueOf(randomCode);

        btnSendOtp.setEnabled(false);
        btnSendOtp.setText("Đang gửi mã OTP...");

        EmailSender.sendOtpEmail(this, recipientEmail, generatedOtp, new EmailSender.EmailCallback() {
            @Override
            public void onSuccess(boolean isRealEmailSent, String message) {
                btnSendOtp.setEnabled(true);
                btnSendOtp.setText("Gửi lại mã OTP");
                layoutOtpStep.setVisibility(View.VISIBLE);

                AlertDialog.Builder dialogBuilder = new AlertDialog.Builder(ForgotPasswordActivity.this);
                dialogBuilder.setTitle("✉ Mã OTP Đã Được Tạo");
                dialogBuilder.setMessage("Tài khoản: " + targetUser.getUsername() + "\nEmail nhận: " + recipientEmail + "\n\n" +
                        (isRealEmailSent ? "Email thật đã được gửi thành công!" : "Mã OTP xác thực thử nghiệm của bạn là: " + generatedOtp));
                dialogBuilder.setPositiveButton("Đã hiểu", (dialog, which) -> {
                    etOtp.setText(generatedOtp); // Tự động điền mã OTP thử nghiệm để trải nghiệm nhanh
                });
                dialogBuilder.show();
            }

            @Override
            public void onError(String errorMessage) {
                btnSendOtp.setEnabled(true);
                btnSendOtp.setText("Thử lại gửi OTP");
                Toast.makeText(ForgotPasswordActivity.this, errorMessage, Toast.LENGTH_LONG).show();
            }
        });
    }

    private void handleResetPassword() {
        if (targetUser == null || TextUtils.isEmpty(generatedOtp)) {
            Toast.makeText(this, "Vui lòng bấm 'Gửi mã xác nhận OTP' trước!", Toast.LENGTH_SHORT).show();
            return;
        }

        String inputOtp = etOtp.getText().toString().trim();
        String newPassword = etNewPassword.getText().toString().trim();
        String confirmPassword = etConfirmPassword.getText().toString().trim();

        if (TextUtils.isEmpty(inputOtp)) {
            etOtp.setError("Vui lòng nhập mã OTP");
            return;
        }

        if (!inputOtp.equals(generatedOtp)) {
            etOtp.setError("Mã OTP không chính xác!");
            Toast.makeText(this, "Mã OTP không chính xác!", Toast.LENGTH_SHORT).show();
            return;
        }

        if (TextUtils.isEmpty(newPassword) || newPassword.length() < 6) {
            etNewPassword.setError("Mật khẩu mới phải từ 6 ký tự trở lên");
            return;
        }

        if (!newPassword.equals(confirmPassword)) {
            etConfirmPassword.setError("Mật khẩu xác nhận không khớp!");
            return;
        }

        boolean success = userDAO.resetPassword(targetUser.getId(), newPassword);
        if (success) {
            Toast.makeText(this, "Đặt lại mật khẩu thành công! Bạn có thể đăng nhập bằng mật khẩu mới.", Toast.LENGTH_LONG).show();
            finish();
        } else {
            Toast.makeText(this, "Lỗi cập nhật mật khẩu, vui lòng thử lại!", Toast.LENGTH_SHORT).show();
        }
    }
}
