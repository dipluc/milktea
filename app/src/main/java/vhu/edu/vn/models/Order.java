package vhu.edu.vn.models;

import java.io.Serializable;
import java.util.List;

public class Order implements Serializable {
    public static final int STATUS_PENDING = 0;   // Chờ xác nhận
    public static final int STATUS_PREPARING = 1; // Đang pha chế
    public static final int STATUS_DELIVERING = 2;// Đang giao / Sẵn sàng
    public static final int STATUS_COMPLETED = 3; // Hoàn thành
    public static final int STATUS_CANCELLED = 4; // Đã hủy

    private long id;
    private long userId;
    private String createdAt;
    private String pickupTime;
    private String receiverName;
    private String phone;
    private String address;
    private String paymentMethod;
    private int status;
    private int totalAmount;

    private List<OrderItem> orderItems;

    public Order() {}

    public Order(long id, long userId, String createdAt, String pickupTime, String receiverName, String phone, String address, String paymentMethod, int status, int totalAmount) {
        this.id = id;
        this.userId = userId;
        this.createdAt = createdAt;
        this.pickupTime = pickupTime;
        this.receiverName = receiverName;
        this.phone = phone;
        this.address = address;
        this.paymentMethod = paymentMethod;
        this.status = status;
        this.totalAmount = totalAmount;
    }

    public long getId() { return id; }
    public void setId(long id) { this.id = id; }

    public long getUserId() { return userId; }
    public void setUserId(long userId) { this.userId = userId; }

    public String getCreatedAt() { return createdAt; }
    public void setCreatedAt(String createdAt) { this.createdAt = createdAt; }

    public String getPickupTime() { return pickupTime; }
    public void setPickupTime(String pickupTime) { this.pickupTime = pickupTime; }

    public String getReceiverName() { return receiverName; }
    public void setReceiverName(String receiverName) { this.receiverName = receiverName; }

    public String getPhone() { return phone; }
    public void setPhone(String phone) { this.phone = phone; }

    public String getAddress() { return address; }
    public void setAddress(String address) { this.address = address; }

    public String getPaymentMethod() { return paymentMethod; }
    public void setPaymentMethod(String paymentMethod) { this.paymentMethod = paymentMethod; }

    public int getStatus() { return status; }
    public void setStatus(int status) { this.status = status; }

    public int getTotalAmount() { return totalAmount; }
    public void setTotalAmount(int totalAmount) { this.totalAmount = totalAmount; }

    public List<OrderItem> getOrderItems() { return orderItems; }
    public void setOrderItems(List<OrderItem> orderItems) { this.orderItems = orderItems; }

    public String getOrderCode() {
        return String.format("#TC-%04d", id);
    }

    public String getStatusText() {
        switch (status) {
            case STATUS_PENDING: return "Chờ xác nhận";
            case STATUS_PREPARING: return "Đang pha chế";
            case STATUS_DELIVERING: return "Đang giao hàng";
            case STATUS_COMPLETED: return "Hoàn thành";
            case STATUS_CANCELLED: return "Đã hủy";
            default: return "Không xác định";
        }
    }
}
