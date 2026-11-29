package vhu.edu.vn.data.repository;
import java.util.List;
import vhu.edu.vn.models.*;
import vhu.edu.vn.dao.CategoryDAO;
import vhu.edu.vn.database.DatabaseHelper;

/** Feature persistence boundary; invoked by TaskViewModel's worker. */
public final class CategoryRepository {
    private final CategoryDAO local;
    public CategoryRepository(DatabaseHelper helper) { local=new CategoryDAO(helper); }
    public List<Category> getAllCategories() { return local.getAllCategories(); }
    public Category getCategoryById(long id) { return local.getCategoryById(id); }
}
