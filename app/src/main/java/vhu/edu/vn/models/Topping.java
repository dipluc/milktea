package vhu.edu.vn.models;

import java.io.Serializable;

public class Topping implements Serializable {
    private long id;
    private String name;
    private int price;
    private boolean selected;

    public Topping() {}

    public Topping(long id, String name, int price) {
        this.id = id;
        this.name = name;
        this.price = price;
    }

    public long getId() { return id; }
    public void setId(long id) { this.id = id; }

    public String getName() { return name; }
    public void setName(String name) { this.name = name; }

    public int getPrice() { return price; }
    public void setPrice(int price) { this.price = price; }

    public boolean isSelected() { return selected; }
    public void setSelected(boolean selected) { this.selected = selected; }
}
