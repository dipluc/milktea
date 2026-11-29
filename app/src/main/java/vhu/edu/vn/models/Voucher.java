package vhu.edu.vn.models;

import java.io.Serializable;

public class Voucher implements Serializable {
    public static final String TYPE_FIXED = "FIXED";
    public static final String TYPE_PERCENT = "PERCENT";

    private long id;
    private String code;
    private String title;
    private String description;
    private String discountType;
    private int discountValue;
    private int maxDiscount;
    private int minOrderAmount;
    private int usageLimit;
    private int usedCount;
    private int isActive;

    public Voucher() {}

    public Voucher(
            long id,
            String code,
            String title,
            String description,
            String discountType,
            int discountValue,
            int maxDiscount,
            int minOrderAmount,
            int usageLimit,
            int usedCount,
            int isActive
    ) {
        this.id = id;
        this.code = code;
        this.title = title;
        this.description = description;
        this.discountType = discountType;
        this.discountValue = discountValue;
        this.maxDiscount = maxDiscount;
        this.minOrderAmount = minOrderAmount;
        this.usageLimit = usageLimit;
        this.usedCount = usedCount;
        this.isActive = isActive;
    }

    public long getId() { return id; }
    public void setId(long id) { this.id = id; }

    public String getCode() { return code; }
    public void setCode(String code) { this.code = code; }

    public String getTitle() { return title; }
    public void setTitle(String title) { this.title = title; }

    public String getDescription() { return description == null ? "" : description; }
    public void setDescription(String description) { this.description = description; }

    public String getDiscountType() { return discountType; }
    public void setDiscountType(String discountType) { this.discountType = discountType; }

    public int getDiscountValue() { return discountValue; }
    public void setDiscountValue(int discountValue) { this.discountValue = discountValue; }

    public int getMaxDiscount() { return maxDiscount; }
    public void setMaxDiscount(int maxDiscount) { this.maxDiscount = maxDiscount; }

    public int getMinOrderAmount() { return minOrderAmount; }
    public void setMinOrderAmount(int minOrderAmount) { this.minOrderAmount = minOrderAmount; }

    public int getUsageLimit() { return usageLimit; }
    public void setUsageLimit(int usageLimit) { this.usageLimit = usageLimit; }

    public int getUsedCount() { return usedCount; }
    public void setUsedCount(int usedCount) { this.usedCount = usedCount; }

    public int getIsActive() { return isActive; }
    public void setIsActive(int isActive) { this.isActive = isActive; }

    public boolean isActive() { return isActive == 1; }
    public void setActive(boolean active) { this.isActive = active ? 1 : 0; }

    public boolean isPercent() { return TYPE_PERCENT.equals(discountType); }

    public boolean hasRemainingUses() {
        return usageLimit <= 0 || usedCount < usageLimit;
    }
}
