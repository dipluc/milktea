package vhu.edu.vn.data.repository;
import java.util.List;
import vhu.edu.vn.models.*;
import vhu.edu.vn.dao.CartDAO;
import vhu.edu.vn.database.DatabaseHelper;

/** Feature persistence boundary; invoked by TaskViewModel's worker. */
public final class CartRepository {
    private final CartDAO local;
    public CartRepository(DatabaseHelper helper) { local=new CartDAO(helper); }
    public long addToCart(CartItem item) { return local.addToCart(item); }
    public long updateItem(CartItem item) { return local.updateItem(item); }
    public boolean updateQuantity(long id, long userId, int quantity) { return local.updateQuantity(id,userId,quantity); }
    public boolean deleteCartItem(long id, long userId) { return local.deleteCartItem(id,userId); }
    public void clearCart(long userId) { local.clearCart(userId); }
    public CartItem getCartItem(long id, long userId) { return local.getCartItem(id,userId); }
    public List<CartItem> getCartItems(long userId) { return local.getCartItems(userId); }
    public int getCartTotal(long userId) { return local.getCartTotal(userId); }
    public int getCartItemCount(long userId) { return local.getCartItemCount(userId); }
}
