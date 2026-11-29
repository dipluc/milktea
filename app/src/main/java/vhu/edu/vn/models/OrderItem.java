package vhu.edu.vn.models;

import java.io.Serializable;

public class OrderItem implements Serializable {
    private long id;
    private long orderId;
    private long drinkId;
    private String drinkName;
    private String size;
    private int sugar;
    private int ice;
    private String toppingSummary;
    private int unitPrice;
    private int quantity;
    private String note = "";
    private String imageUri = "";
    public String getImageUri() { return imageUri; }
    public void setImageUri(String value) { imageUri = value; }
    public String getNote() { return note; }
    public void setNote(String note) { this.note = note == null ? "" : note; }

    public OrderItem() {}

    public OrderItem(long id, long orderId, long drinkId, String drinkName, String size, int sugar, int ice, String toppingSummary, int unitPrice, int quantity) {
        this.id = id;
        this.orderId = orderId;
        this.drinkId = drinkId;
        this.drinkName = drinkName;
        this.size = size;
        this.sugar = sugar;
        this.ice = ice;
        this.toppingSummary = toppingSummary;
        this.unitPrice = unitPrice;
        this.quantity = quantity;
    }

    public long getId() { return id; }
    public void setId(long id) { this.id = id; }

    public long getOrderId() { return orderId; }
    public void setOrderId(long orderId) { this.orderId = orderId; }

    public long getDrinkId() { return drinkId; }
    public void setDrinkId(long drinkId) { this.drinkId = drinkId; }

    public String getDrinkName() { return drinkName; }
    public void setDrinkName(String drinkName) { this.drinkName = drinkName; }

    public String getSize() { return size; }
    public void setSize(String size) { this.size = size; }

    public int getSugar() { return sugar; }
    public void setSugar(int sugar) { this.sugar = sugar; }

    public int getIce() { return ice; }
    public void setIce(int ice) { this.ice = ice; }

    public String getToppingSummary() { return toppingSummary; }
    public void setToppingSummary(String toppingSummary) { this.toppingSummary = toppingSummary; }

    public int getUnitPrice() { return unitPrice; }
    public void setUnitPrice(int unitPrice) { this.unitPrice = unitPrice; }

    public int getQuantity() { return quantity; }
    public void setQuantity(int quantity) { this.quantity = quantity; }

    public int getLineTotal() {
        return Math.multiplyExact(unitPrice, quantity);
    }

    public String getOptionsSummary() {
        StringBuilder sb = new StringBuilder();
        sb.append(size)
          .append(" · ").append(sugar).append("% đường")
          .append(" · ").append(ice).append("% đá");
        if (toppingSummary != null && !toppingSummary.trim().isEmpty()) {
            sb.append("\n+ ").append(toppingSummary);
        }
        if (!note.isEmpty()) sb.append("\nGhi chú: ").append(note);
        return sb.toString();
    }

    public String getOptionsSummary(android.content.Context context) {
        if (context == null) return getOptionsSummary();
        StringBuilder sb = new StringBuilder();
        sb.append(context.getString(vhu.edu.vn.R.string.fmt_options_summary, size, sugar, ice));
        if (toppingSummary != null && !toppingSummary.trim().isEmpty()) {
            sb.append("\n+ ").append(vhu.edu.vn.utils.LocaleHelper.translateToppingSummary(context, toppingSummary));
        }
        if (!note.isEmpty()) {
            sb.append(context.getString(vhu.edu.vn.R.string.fmt_options_note, note));
        }
        return sb.toString();
    }
}
