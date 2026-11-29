package vhu.edu.vn;
public class MilkTeaTestRunner extends androidx.test.runner.AndroidJUnitRunner {
    @Override public android.app.Application newApplication(ClassLoader cl,String name,android.content.Context context)
            throws InstantiationException,IllegalAccessException,ClassNotFoundException {
        return super.newApplication(cl,dagger.hilt.android.testing.HiltTestApplication.class.getName(),context);
    }
}
