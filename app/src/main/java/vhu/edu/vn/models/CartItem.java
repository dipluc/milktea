package vhu.edu.vn.models;

import java.io.Serializable;

public class CartItem implements Serializable {
    private long id;
    private long userId;
    private long drinkId;
    private String size; // "S", "M", "L"
    private int sugar; // 0, 30, 50, 70, 100
    private int ice; // 0, 30, 50, 70, 100
    private String toppingIds; // "1,2,5"
    private int quantity;
    private String note;

    // Display / joined fields
    private Drink drink;
    private String toppingSummary;
    private int unitPrice;

    public CartItem() {}

    public CartItem(long id, long userId, long drinkId, String size, int sugar, int ice, String toppingIds, int quantity, String note) {
        this.id = id;
        this.userId = userId;
        this.drinkId = drinkId;
        this.size = size;
        this.sugar = sugar;
        this.ice = ice;
        this.toppingIds = toppingIds;
        this.quantity = quantity;
        this.note = note;
    }

    public long getId() { return id; }
    public void setId(long id) { this.id = id; }

    public long getUserId() { return userId; }
    public void setUserId(long userId) { this.userId = userId; }

    public long getDrinkId() { return drinkId; }
    public void setDrinkId(long drinkId) { this.drinkId = drinkId; }

    public String getSize() { return size; }
    public void setSize(String size) { this.size = size; }

    public int getSugar() { return sugar; }
    public void setSugar(int sugar) { this.sugar = sugar; }

    public int getIce() { return ice; }
    public void setIce(int ice) { this.ice = ice; }

    public String getToppingIds() { return toppingIds; }
    public void setToppingIds(String toppingIds) { this.toppingIds = toppingIds; }

    public int getQuantity() { return quantity; }
    public void setQuantity(int quantity) { this.quantity = quantity; }

    public String getNote() { return note; }
    public void setNote(String note) { this.note = note; }

    public Drink getDrink() { return drink; }
    public void setDrink(Drink drink) { this.drink = drink; }

    public String getToppingSummary() { return toppingSummary; }
    public void setToppingSummary(String toppingSummary) { this.toppingSummary = toppingSummary; }

    public int getUnitPrice() { return unitPrice; }
    public void setUnitPrice(int unitPrice) { this.unitPrice = unitPrice; }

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
        if (note != null && !note.isEmpty()) sb.append("\nGhi chú: ").append(note);
        return sb.toString();
    }

    public String getOptionsSummary(android.content.Context context) {
        if (context == null) return getOptionsSummary();
        StringBuilder sb = new StringBuilder();
        sb.append(context.getString(vhu.edu.vn.R.string.fmt_options_summary, size, sugar, ice));
        if (toppingSummary != null && !toppingSummary.trim().isEmpty()) {
            sb.append("\n+ ").append(vhu.edu.vn.utils.LocaleHelper.translateToppingSummary(context, toppingSummary));
        }
        if (note != null && !note.isEmpty()) {
            sb.append(context.getString(vhu.edu.vn.R.string.fmt_options_note, note));
        }
        return sb.toString();
    }
}
