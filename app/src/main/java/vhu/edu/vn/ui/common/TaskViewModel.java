package vhu.edu.vn.ui.common;

import android.app.Application;
import androidx.lifecycle.AndroidViewModel;
import androidx.lifecycle.MutableLiveData;
import java.util.HashMap;
import java.util.Map;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import vhu.edu.vn.data.AppRepository;
import vhu.edu.vn.data.RepositoryEntryPoint;
import dagger.hilt.android.EntryPointAccessors;

public final class TaskViewModel extends AndroidViewModel {
    public interface Work<T> { T run(AppRepository repository) throws Exception; }
    public static final class State {
        public final boolean loading;
        public final Object value;
        public final String error;
        public boolean consumed;
        State(boolean loading,Object value,String error) { this.loading=loading; this.value=value; this.error=error; }
    }
    private final Map<String,MutableLiveData<State>> results=new HashMap<>();
    private final java.util.concurrent.ConcurrentHashMap<String,Long> versions=new java.util.concurrent.ConcurrentHashMap<>();
    public final MutableLiveData<Boolean> busy=new MutableLiveData<>(false);
    private final ExecutorService worker=Executors.newSingleThreadExecutor();
    private final AppRepository repository;
    public final androidx.lifecycle.SavedStateHandle saved = new androidx.lifecycle.SavedStateHandle();
    public final vhu.edu.vn.domain.OtpChallenge otp = new vhu.edu.vn.domain.OtpChallenge();
    public TaskViewModel(Application app) {
        super(app);
        repository=EntryPointAccessors.fromApplication(app,RepositoryEntryPoint.class).repository();
    }
    public MutableLiveData<State> result(String key) {
        MutableLiveData<State> result=results.get(key);
        if(result==null) { result=new MutableLiveData<>(); results.put(key,result); }
        return result;
    }
    public <T> void submit(String key,Work<T> work) { submit(key,work,false); }
    public <T> void submitLatest(String key,Work<T> work) { submit(key,work,true); }
    private <T> void submit(String key,Work<T> work,boolean latest) {
        MutableLiveData<State> output=result(key);
        State current=output.getValue();
        if(!latest && current!=null && current.loading) return;
        long version=versions.merge(key,1L,Long::sum);
        busy.setValue(true);
        output.setValue(new State(true,null,null));
        worker.execute(() -> {
            try {
                T value=work.run(repository);
                if(versions.get(key)==version) output.postValue(new State(false,value,null));
            }
            catch(Exception e) {
                String rawMessage = e.getMessage();
                String message = (e instanceof IllegalArgumentException || e instanceof IllegalStateException)
                    && rawMessage != null && !rawMessage.trim().isEmpty()
                    ? rawMessage : getApplication().getString(vhu.edu.vn.R.string.error_generic_action);
                if(versions.get(key)==version) output.postValue(new State(false,null,message));
            }
        });
    }
    public boolean isBusy() {
        for(MutableLiveData<State> result:results.values()) if(result.getValue()!=null && result.getValue().loading) return true;
        return false;
    }
    @Override protected void onCleared() { worker.shutdown(); }
}
