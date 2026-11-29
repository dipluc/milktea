package vhu.edu.vn;

import android.os.Bundle;
import android.view.View;
import android.widget.*;
import vhu.edu.vn.models.User;
import vhu.edu.vn.utils.EmailSender;
import vhu.edu.vn.utils.Validator;
import vhu.edu.vn.ui.common.BaseActivity;

public class ForgotPasswordActivity extends BaseActivity {
    private EditText email,otp,password,confirmation;
    private Button send,reset;
    private View otpStep;
    private long targetUserId=-1;
    @Override protected void onCreate(Bundle state) {
        super.onCreate(state);
        vhu.edu.vn.databinding.ActivityForgotPasswordBinding binding=vhu.edu.vn.databinding.ActivityForgotPasswordBinding.inflate(getLayoutInflater());
        setContentView(binding.getRoot());
        email=binding.etEmail; otp=binding.etOtp; password=binding.etNewPassword; confirmation=binding.etConfirmPassword;
        send=binding.btnSendOtp; reset=binding.btnResetPassword; otpStep=binding.layoutOtpStep;
        binding.ivBack.setOnClickListener(v -> finish());
        binding.ivConfigSmtp.setVisibility(View.GONE);
        watch("sendOtp",false,(User user) -> {
            targetUserId=user.getId(); otpStep.setVisibility(View.VISIBLE);
            send.setText(R.string.forgot_resend_otp);
            message(getString(R.string.forgot_otp_sent_toast));
        });
        watch("resetPassword",true,(Boolean ok) -> { if(ok) { message(getString(R.string.forgot_success_toast)); finish(); } });
        tasks.result("sendOtp").observe(this,result -> send.setEnabled(!result.loading));
        tasks.result("resetPassword").observe(this,result -> reset.setEnabled(!result.loading));
        send.setOnClickListener(v -> sendCode());
        reset.setOnClickListener(v -> resetPassword());
    }
    private void sendCode() {
        String identifier=email.getText().toString().trim();
        if(identifier.isEmpty()) { email.setError(getString(R.string.forgot_err_identifier_empty)); return; }
        otp.setText(""); otpStep.setVisibility(View.GONE);
        android.content.Context app=getApplicationContext();
        String errNotFound = getString(R.string.forgot_err_account_not_found);
        String errNoEmail = getString(R.string.forgot_err_no_email);
        String errSendFailed = getString(R.string.forgot_err_send_failed);
        vhu.edu.vn.domain.OtpChallenge challenge=tasks.otp;
        tasks.submit("sendOtp",repo -> {
            User user=repo.users.getUserByUsernameOrEmail(identifier);
            if(user==null) throw new IllegalArgumentException(errNotFound);
            if(!Validator.isValidEmail(user.getEmail())) throw new IllegalStateException(errNoEmail);
            String code=challenge.issue(user.getId(),System.currentTimeMillis());
            try { EmailSender.sendOtp(app,user.getEmail(),code); challenge.delivered(); }
            catch(Exception e) {
                challenge.failed();
                throw new IllegalStateException(e instanceof IllegalStateException?e.getMessage():errSendFailed);
            }
            return user;
        });
    }
    private void resetPassword() {
        if(targetUserId<=0) { message(getString(R.string.forgot_err_send_otp_first)); return; }
        String code=otp.getText().toString().trim(), next=password.getText().toString(), again=confirmation.getText().toString();
        if(!Validator.isValidPassword(next)) { password.setError(getString(R.string.forgot_err_pass_min)); return; }
        if(!next.equals(again)) { confirmation.setError(getString(R.string.forgot_err_pass_mismatch)); return; }
        long userId=targetUserId;
        String errOtp = getString(R.string.forgot_err_otp_invalid);
        String errUpdate = getString(R.string.forgot_err_update_failed);
        vhu.edu.vn.domain.OtpChallenge challenge=tasks.otp;
        tasks.submit("resetPassword",repo -> {
            if(!challenge.verify(userId,code,System.currentTimeMillis())) throw new IllegalArgumentException(errOtp);
            boolean ok=repo.users.resetPassword(userId,next);
            if(!ok) throw new IllegalStateException(errUpdate);
            challenge.consume(); return true;
        });
    }
}
