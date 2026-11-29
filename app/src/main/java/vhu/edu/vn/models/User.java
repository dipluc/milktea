package vhu.edu.vn.models;

import java.io.Serializable;

public class User implements Serializable {
    private long id;
    private String username;
    private String passwordHash;
    private String salt;
    private String fullName;
    private String phone;
    private String address;
    private String email;
    private int role; // 0 = Customer, 1 = Admin
    private boolean isActive = true;

    public User() {}

    public User(long id, String username, String passwordHash, String salt, String fullName, String phone, String address, int role) {
        this(id, username, passwordHash, salt, fullName, phone, address, "", role);
    }

    public User(long id, String username, String passwordHash, String salt, String fullName, String phone, String address, String email, int role) {
        this(id, username, passwordHash, salt, fullName, phone, address, email, role, true);
    }

    public User(long id, String username, String passwordHash, String salt, String fullName, String phone, String address, String email, int role, boolean isActive) {
        this.id = id;
        this.username = username;
        this.passwordHash = passwordHash;
        this.salt = salt;
        this.fullName = fullName;
        this.phone = phone;
        this.address = address;
        this.email = email;
        this.role = role;
        this.isActive = isActive;
    }

    public long getId() { return id; }
    public void setId(long id) { this.id = id; }

    public String getUsername() { return username; }
    public void setUsername(String username) { this.username = username; }

    public String getPasswordHash() { return passwordHash; }
    public void setPasswordHash(String passwordHash) { this.passwordHash = passwordHash; }

    public String getSalt() { return salt; }
    public void setSalt(String salt) { this.salt = salt; }

    public String getFullName() { return fullName; }
    public void setFullName(String fullName) { this.fullName = fullName; }

    public String getPhone() { return phone; }
    public void setPhone(String phone) { this.phone = phone; }

    public String getAddress() { return address; }
    public void setAddress(String address) { this.address = address; }

    public String getEmail() { return email; }
    public void setEmail(String email) { this.email = email; }

    public int getRole() { return role; }
    public void setRole(int role) { this.role = role; }

    public boolean isAdmin() { return role == 1; }

    public boolean isActive() { return isActive; }
    public void setActive(boolean active) { isActive = active; }
}
