package vhu.edu.vn.data.repository;
import java.util.List;
import vhu.edu.vn.models.*;
import vhu.edu.vn.dao.UserDAO;
import vhu.edu.vn.database.DatabaseHelper;

/** Feature persistence boundary; invoked by TaskViewModel's worker. */
public final class UserRepository {
    private final UserDAO local;
    public UserRepository(DatabaseHelper helper) { local=new UserDAO(helper); }
    public boolean isEmailExists(String email,long excludingUserId) { return local.isEmailExists(email,excludingUserId); }
    public boolean updateProfile(long userId,String fullName,String phone,String address,String email) { return local.updateProfile(userId,fullName,phone,address,email); }
    public boolean isUsernameExists(String username) { return local.isUsernameExists(username); }
    public long register(String username, String password, String fullName, String phone, String address) { return local.register(username,password,fullName,phone,address); }
    public long registerWithEmail(String username, String password, String fullName, String phone, String address, String email) { return local.registerWithEmail(username,password,fullName,phone,address,email); }
    public User login(String username, String password) { return local.login(username,password); }
    public User loginIgnoringActiveState(String username, String password) { return local.loginIgnoringActiveState(username,password); }
    public List<Customer> getAllCustomers() { return local.getAllCustomers(); }
    public boolean setActive(long userId, boolean active) { return local.setActive(userId,active); }
    public User getUserByUsernameOrEmail(String identifier) { return local.getUserByUsernameOrEmail(identifier); }
    public User getUserById(long userId) { return local.getUserById(userId); }
    public boolean updateProfile(long userId, String fullName, String phone, String address) { return local.updateProfile(userId,fullName,phone,address); }
    public boolean changePassword(long userId, String oldPassword, String newPassword) { return local.changePassword(userId,oldPassword,newPassword); }
    public boolean resetPassword(long userId, String newPassword) { return local.resetPassword(userId,newPassword); }
}
