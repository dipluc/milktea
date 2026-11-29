package vhu.edu.vn.models;

import java.util.Collections;
import java.util.Map;

/** Thống kê tổng quan thực đơn và hiệu suất bán đồ uống cho màn hình Quản trị. */
public class DrinkStats {
    private final int totalDrinks;
    private final int activeDrinks;
    private final int outOfStockDrinks;
    private final int totalCupsSold;
    private final int paidRevenue;
    private final int pendingOrActiveOrderValue;
    private final String topDrinkName;
    private final int topDrinkSold;
    private final Map<Long, Integer> soldByDrinkId;

    public DrinkStats(
            int totalDrinks,
            int activeDrinks,
            int outOfStockDrinks,
            int totalCupsSold,
            int paidRevenue,
            int pendingOrActiveOrderValue,
            String topDrinkName,
            int topDrinkSold,
            Map<Long, Integer> soldByDrinkId
    ) {
        this.totalDrinks = totalDrinks;
        this.activeDrinks = activeDrinks;
        this.outOfStockDrinks = outOfStockDrinks;
        this.totalCupsSold = totalCupsSold;
        this.paidRevenue = paidRevenue;
        this.pendingOrActiveOrderValue = pendingOrActiveOrderValue;
        this.topDrinkName = topDrinkName;
        this.topDrinkSold = topDrinkSold;
        this.soldByDrinkId = soldByDrinkId == null ? Collections.emptyMap() : soldByDrinkId;
    }

    public int getTotalDrinks() { return totalDrinks; }
    public int getActiveDrinks() { return activeDrinks; }
    public int getOutOfStockDrinks() { return outOfStockDrinks; }
    public int getTotalCupsSold() { return totalCupsSold; }
    public int getPaidRevenue() { return paidRevenue; }
    public int getPendingOrActiveOrderValue() { return pendingOrActiveOrderValue; }
    public String getTopDrinkName() { return topDrinkName; }
    public int getTopDrinkSold() { return topDrinkSold; }

    public int getSoldCount(long drinkId) {
        Integer count = soldByDrinkId.get(drinkId);
        return count == null ? 0 : count;
    }
}
