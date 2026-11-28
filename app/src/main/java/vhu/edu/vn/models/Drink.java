package vhu.edu.vn.models;

import java.io.Serializable;

public class Drink implements Serializable {
    private long id;
    private long categoryId;
    private String name;
    private String description;
    private int basePrice;
    private String imageUri;
    private int isAvailable; // 1 = Available, 0 = Out of stock / disabled
    private boolean isFavorite; // Joined or checked dynamically

    public Drink() {}

    public Drink(long id, long categoryId, String name, String description, int basePrice, String imageUri, int isAvailable) {
        this.id = id;
        this.categoryId = categoryId;
        this.name = name;
        this.description = description;
        this.basePrice = basePrice;
        this.imageUri = imageUri;
        this.isAvailable = isAvailable;
    }

    public long getId() { return id; }
    public void setId(long id) { this.id = id; }

    public long getCategoryId() { return categoryId; }
    public void setCategoryId(long categoryId) { this.categoryId = categoryId; }

    public String getName() { return name; }
    public void setName(String name) { this.name = name; }

    public String getDescription() { return description; }
    public void setDescription(String description) { this.description = description; }

    public int getBasePrice() { return basePrice; }
    public void setBasePrice(int basePrice) { this.basePrice = basePrice; }

    public String getImageUri() { return imageUri; }
    public void setImageUri(String imageUri) { this.imageUri = imageUri; }

    public int getIsAvailable() { return isAvailable; }
    public void setIsAvailable(int isAvailable) { this.isAvailable = isAvailable; }

    public boolean isAvailable() { return isAvailable == 1; }

    public boolean isFavorite() { return isFavorite; }
    public void setFavorite(boolean favorite) { isFavorite = favorite; }
}
