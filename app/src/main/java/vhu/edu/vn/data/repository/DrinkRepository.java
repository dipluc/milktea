package vhu.edu.vn.data.repository;
import java.util.List;
import vhu.edu.vn.models.*;
import vhu.edu.vn.dao.DrinkDAO;
import vhu.edu.vn.database.DatabaseHelper;

/** Feature persistence boundary; invoked by TaskViewModel's worker. */
public final class DrinkRepository {
    private final DrinkDAO local;
    public DrinkRepository(DatabaseHelper helper) { local=new DrinkDAO(helper); }
    public List<Drink> getAllDrinks(long userId, boolean onlyAvailable) { return local.getAllDrinks(userId,onlyAvailable); }
    public List<Drink> getDrinksByCategory(long categoryId, long userId) { return local.getDrinksByCategory(categoryId,userId); }
    public List<Drink> searchDrinks(String query, long categoryId, long userId, boolean onlyFavorites) { return local.searchDrinks(query,categoryId,userId,onlyFavorites); }
    public List<Drink> getBestSellingDrinks(long userId, int limit) { return local.getBestSellingDrinks(userId,limit); }
    public List<Drink> getFavoriteDrinks(long userId) { return local.getFavoriteDrinks(userId); }
    public Drink getDrinkById(long id, long userId) { return local.getDrinkById(id,userId); }
    public long insertDrink(Drink drink) { return local.insertDrink(drink); }
    public boolean updateDrink(Drink drink) { return local.updateDrink(drink); }
    public boolean deleteDrink(long id) { return local.deleteDrink(id); }
    public boolean setAvailability(long id, boolean isAvailable) { return local.setAvailability(id,isAvailable); }
    public DrinkStats getDrinkStats() { return local.getDrinkStats(); }
}
