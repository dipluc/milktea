package vhu.edu.vn.data.repository;
import java.util.List;
import vhu.edu.vn.models.*;
import vhu.edu.vn.dao.ToppingDAO;
import vhu.edu.vn.database.DatabaseHelper;

/** Feature persistence boundary; invoked by TaskViewModel's worker. */
public final class ToppingRepository {
    private final ToppingDAO local;
    public ToppingRepository(DatabaseHelper helper) { local=new ToppingDAO(helper); }
    public List<Topping> getAllToppings() { return local.getAllToppings(); }
    public String getToppingSummaryFromIds(String ids) { return local.getToppingSummaryFromIds(ids); }
    public int calculateToppingsTotal(String ids) { return local.calculateToppingsTotal(ids); }
}
