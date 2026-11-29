package vhu.edu.vn.ui.common;

import android.content.Context;
import android.os.Bundle;
import android.view.View;
import android.view.ViewGroup;
import android.widget.Toast;
import androidx.appcompat.app.AppCompatActivity;
import androidx.lifecycle.ViewModelProvider;
import java.util.function.Consumer;
import vhu.edu.vn.utils.LocaleHelper;
import vhu.edu.vn.utils.SessionManager;

public abstract class BaseActivity extends AppCompatActivity {
    protected TaskViewModel tasks;
    private String appliedLanguage;

    @Override protected void attachBaseContext(Context newBase) {
        super.attachBaseContext(LocaleHelper.wrap(newBase));
    }

    @Override protected void onCreate(Bundle state) {
        appliedLanguage = LocaleHelper.getLanguage(this);
        new SessionManager(this).applyTheme();
        super.onCreate(state);
        // Cho hiệu ứng vào/ra chạy chồng nhau thay vì tuần tự -> bớt khựng khi chuyển màn.
        getWindow().setAllowEnterTransitionOverlap(true);
        getWindow().setAllowReturnTransitionOverlap(true);
        tasks=new ViewModelProvider(this).get(TaskViewModel.class);
    }

    @Override protected void onResume() {
        super.onResume();
        if (appliedLanguage != null && !appliedLanguage.equals(LocaleHelper.getLanguage(this))) {
            recreate();
        }
    }
    protected <T> void load(String key,TaskViewModel.Work<T> work,Consumer<T> render) {
        tasks.submitLatest(key,work);
        watch(key,false,render);
    }
    protected <T> void watch(String key,boolean event,Consumer<T> render) {
        tasks.result(key).removeObservers(this);
        tasks.result(key).observe(this,state -> {
            if(state==null) return;
            updateProgress();
            if(state.loading) return;
            if(event && state.consumed) return;
            if(state.error!=null) {
                if(!state.consumed) Toast.makeText(this,state.error,Toast.LENGTH_LONG).show();
                state.consumed=true;
                return;
            }
            if(event) state.consumed=true;
            @SuppressWarnings("unchecked") T value=(T)state.value;
            render.accept(value);
        });
    }
    protected <T> void action(String key,View button,TaskViewModel.Work<T> work,Consumer<T> success) {
        watch(key,true,success);
        tasks.result(key).observe(this,state -> { if(button!=null) button.setEnabled(!state.loading); });
        tasks.submit(key,work);
    }
    private android.widget.ProgressBar progress;
    @Override public void setContentView(View view) {
        androidx.activity.EdgeToEdge.enable(this);
        super.setContentView(view);
        int left=view.getPaddingLeft(),top=view.getPaddingTop(),right=view.getPaddingRight(),bottom=view.getPaddingBottom();
        view.setFitsSystemWindows(false);
        androidx.core.view.ViewCompat.setOnApplyWindowInsetsListener(view,(v,insets)->{
            androidx.core.graphics.Insets bars=insets.getInsets(androidx.core.view.WindowInsetsCompat.Type.systemBars()|androidx.core.view.WindowInsetsCompat.Type.ime());
            v.setPadding(left+bars.left,top+bars.top,right+bars.right,bottom+bars.bottom);
            return androidx.core.view.WindowInsetsCompat.CONSUMED;
        });
        progress=new android.widget.ProgressBar(this,null,android.R.attr.progressBarStyleHorizontal);
        progress.setIndeterminate(true); progress.setVisibility(View.GONE);
        android.widget.FrameLayout.LayoutParams params=new android.widget.FrameLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT,Math.round(3*getResources().getDisplayMetrics().density));
        params.gravity=android.view.Gravity.TOP;
        addContentView(progress,params);
    }
    private void updateProgress() {
        if(progress!=null) progress.setVisibility(tasks.isBusy()?View.VISIBLE:View.GONE);
    }
    protected void message(String message) { Toast.makeText(this,message,Toast.LENGTH_LONG).show(); }

    /** Chuyển sang màn hình khác với hiệu ứng bong bóng glow của thanh điều hướng trượt liền mạch giữa 2 màn. */
    protected void navigateWithGlowTransition(Class<?> target, View glowBubble) {
        navigateWithGlowTransition(new android.content.Intent(this, target), glowBubble);
    }

    protected void navigateWithGlowTransition(android.content.Intent intent, View glowBubble) {
        android.os.Bundle options = androidx.core.app.ActivityOptionsCompat.makeSceneTransitionAnimation(
                this, glowBubble, "navGlowBubble").toBundle();
        startActivity(intent, options);
        finish();
    }
    protected boolean requireLogin() {
        if(new SessionManager(this).isLoggedIn()) return true;
        android.content.Intent intent=new android.content.Intent(this,vhu.edu.vn.LoginActivity.class);
        intent.setFlags(android.content.Intent.FLAG_ACTIVITY_NEW_TASK|android.content.Intent.FLAG_ACTIVITY_CLEAR_TASK);
        startActivity(intent); finish(); return false;
    }
}
