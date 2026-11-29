package vhu.edu.vn;
@dagger.hilt.android.testing.HiltAndroidTest
@org.junit.runner.RunWith(androidx.test.ext.junit.runners.AndroidJUnit4.class)
public class DatabaseDeviceTest extends DatabaseContract {
    @org.junit.Rule
    public dagger.hilt.android.testing.HiltAndroidRule hiltRule = new dagger.hilt.android.testing.HiltAndroidRule(this);

    @Override protected android.content.Context context() { return androidx.test.platform.app.InstrumentationRegistry.getInstrumentation().getTargetContext(); }
}
