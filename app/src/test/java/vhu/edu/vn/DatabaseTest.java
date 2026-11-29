package vhu.edu.vn;
@org.junit.runner.RunWith(org.robolectric.RobolectricTestRunner.class)
@org.robolectric.annotation.Config(sdk=35,application=android.app.Application.class)
public class DatabaseTest extends DatabaseContract {
    @Override protected android.content.Context context() { return org.robolectric.RuntimeEnvironment.getApplication(); }
}
