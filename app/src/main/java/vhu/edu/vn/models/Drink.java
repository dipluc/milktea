package vhu.edu.vn.models;

import java.io.Serializable;

import vhu.edu.vn.domain.Pricing;

public class Drink implements Serializable {
    private long id;
    private long categoryId;
    private String name;
    private String description;
    private int basePrice;
    private int discountPercent; // 0..100
    private String imageUri;
    private int isAvailable; // 1 = Available, 0 = Out of stock / disabled
    private boolean isFavorite; // Joined or checked dynamically

    public Drink() {}

    public Drink(long id, long categoryId, String name, String description, int basePrice, String imageUri, int isAvailable) {
        this(id, categoryId, name, description, basePrice, 0, imageUri, isAvailable);
    }

    public Drink(long id, long categoryId, String name, String description, int basePrice, int discountPercent, String imageUri, int isAvailable) {
        this.id = id;
        this.categoryId = categoryId;
        this.name = name;
        this.description = description;
        this.basePrice = basePrice;
        this.discountPercent = Pricing.normalizeDiscountPercent(discountPercent);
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

    public int getDiscountPercent() { return discountPercent; }
    public void setDiscountPercent(int discountPercent) {
        this.discountPercent = Pricing.normalizeDiscountPercent(discountPercent);
    }

    public boolean hasDiscount() { return discountPercent > 0; }

    public int getDiscountedBasePrice() {
        return Pricing.discountedBasePrice(basePrice, discountPercent);
    }

    public String getDealHotBadgeText() {
        return discountPercent > 0 ? "DEAL HOT -" + discountPercent + "%" : "";
    }

    public String getImageUri() { return imageUri; }
    public void setImageUri(String imageUri) { this.imageUri = imageUri; }

    public int getIsAvailable() { return isAvailable; }
    public void setIsAvailable(int isAvailable) { this.isAvailable = isAvailable; }

    public boolean isAvailable() { return isAvailable == 1; }

    public boolean isFavorite() { return isFavorite; }
    public void setFavorite(boolean favorite) { isFavorite = favorite; }
}
