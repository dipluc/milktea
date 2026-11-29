package vhu.edu.vn;
import android.os.Bundle;
import vhu.edu.vn.ui.common.BaseActivity;
import vhu.edu.vn.utils.EmailSender;
import vhu.edu.vn.utils.SessionManager;
public class SmtpSettingsActivity extends BaseActivity {
    @Override protected void onCreate(Bundle state) {
        super.onCreate(state);
        if(!new SessionManager(this).isAdmin()) { finish(); return; }
        vhu.edu.vn.databinding.ActivitySmtpSettingsBinding binding=vhu.edu.vn.databinding.ActivitySmtpSettingsBinding.inflate(getLayoutInflater());
        setContentView(binding.getRoot());
        android.content.Context app=getApplicationContext();
        binding.back.setOnClickListener(v->finish());
        load("smtpUser",repo -> EmailSender.getSmtpUser(app),user -> {
            binding.smtpUser.setText(user);
            binding.smtpPassword.setHint(getString(user.isEmpty() ? R.string.smtp_pass_hint_new : R.string.smtp_pass_hint_saved));
        });
        binding.saveSmtp.setOnClickListener(v->{
            String user=binding.smtpUser.getText().toString().trim(),pass=binding.smtpPassword.getText().toString();
            action("smtpSave",binding.saveSmtp,repo->{ EmailSender.saveSmtpConfig(app,user,pass); return true; },ok->{ message(getString(R.string.smtp_saved_toast)); finish(); });
        });
        binding.clearSmtp.setOnClickListener(v->action("smtpSave",binding.clearSmtp,repo->{ EmailSender.saveSmtpConfig(app,"",""); return true; },ok->{ message(getString(R.string.smtp_cleared_toast)); finish(); }));
        watch("smtpSave",true,(Boolean ok)->finish());
    }
}
