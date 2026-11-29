package vhu.edu.vn.models;

import java.io.Serializable;

/** Dòng dữ liệu rút gọn cho màn Quản lý khách hàng (chỉ role = Customer). */
public class Customer implements Serializable {
    private final long id;
    private final String username;
    private final String fullName;
    private final String phone;
    private final String email;
    private final String address;
    private boolean active;
    private final int orderCount;
    private final int totalSpent;

    public Customer(long id, String username, String fullName, String phone, String email,
                    String address, boolean active, int orderCount) {
        this(id, username, fullName, phone, email, address, active, orderCount, 0);
    }

    public Customer(long id, String username, String fullName, String phone, String email,
                    String address, boolean active, int orderCount, int totalSpent) {
        this.id = id;
        this.username = username;
        this.fullName = fullName;
        this.phone = phone;
        this.email = email;
        this.address = address;
        this.active = active;
        this.orderCount = orderCount;
        this.totalSpent = totalSpent;
    }

    public long getId() { return id; }
    public String getUsername() { return username; }
    public String getFullName() { return fullName; }
    public String getPhone() { return phone; }
    public String getEmail() { return email; }
    public String getAddress() { return address; }
    public boolean isActive() { return active; }
    public void setActive(boolean active) { this.active = active; }
    public int getOrderCount() { return orderCount; }
    public int getTotalSpent() { return totalSpent; }
}
