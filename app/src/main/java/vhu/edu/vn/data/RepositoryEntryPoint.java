package vhu.edu.vn.data;
@dagger.hilt.EntryPoint
@dagger.hilt.InstallIn(dagger.hilt.components.SingletonComponent.class)
public interface RepositoryEntryPoint {
    AppRepository repository();
}
