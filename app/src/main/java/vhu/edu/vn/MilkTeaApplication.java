package vhu.edu.vn;

import android.content.Context;

import vhu.edu.vn.utils.LocaleHelper;

@dagger.hilt.android.HiltAndroidApp
public class MilkTeaApplication extends android.app.Application {
    @Override
    protected void attachBaseContext(Context base) {
        super.attachBaseContext(LocaleHelper.wrap(base));
    }

    @Override
    public void onCreate() {
        super.onCreate();
        LocaleHelper.applyToApplication(this);
    }
}
