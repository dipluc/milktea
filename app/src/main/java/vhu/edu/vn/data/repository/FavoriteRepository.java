package vhu.edu.vn.data.repository;
import java.util.List;
import vhu.edu.vn.models.*;
import vhu.edu.vn.dao.FavoriteDAO;
import vhu.edu.vn.database.DatabaseHelper;

/** Feature persistence boundary; invoked by TaskViewModel's worker. */
public final class FavoriteRepository {
    private final FavoriteDAO local;
    public FavoriteRepository(DatabaseHelper helper) { local=new FavoriteDAO(helper); }
    public boolean isFavorite(long userId, long drinkId) { return local.isFavorite(userId,drinkId); }
    public boolean toggleFavorite(long userId, long drinkId) { return local.toggleFavorite(userId,drinkId); }
    public List<Long> getFavoriteDrinkIds(long userId) { return local.getFavoriteDrinkIds(userId); }
}
