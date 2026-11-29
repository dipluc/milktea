package vhu.edu.vn.data.repository;
import java.util.List;
import vhu.edu.vn.models.*;
import vhu.edu.vn.dao.OrderDAO;
import vhu.edu.vn.database.DatabaseHelper;

/** Feature persistence boundary; invoked by TaskViewModel's worker. */
public final class OrderRepository {
    private final OrderDAO local;
    public OrderRepository(DatabaseHelper helper) { local=new OrderDAO(helper); }
    public long createOrder(Order order, List<CartItem> reviewed) { return local.createOrder(order,reviewed); }
    public List<Order> getOrdersByUser(long userId,int status) { return local.getOrdersByUser(userId,status); }
    public List<Order> getAllOrders(int status) { return local.getAllOrders(status); }
    public Order getOrderById(long id) { return local.getOrderById(id); }
    public List<OrderItem> getOrderItems(long id) { return local.getOrderItems(id); }
    public boolean updateOrderStatus(long id,int next,long actor) { return local.updateOrderStatus(id,next,actor); }
    public boolean cancelOrder(long id,long userId) { return local.cancelOrder(id,userId); }
    public boolean updatePayment(long id,long actor,boolean confirm) { return local.updatePayment(id,actor,confirm); }
    public int getTotalSpent(long userId) { return local.getTotalSpent(userId); }
    public int getTotalRevenue() { return local.getTotalRevenue(); }
}
