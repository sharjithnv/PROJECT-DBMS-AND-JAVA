package com.canteen.model;

import java.math.BigDecimal;
import java.math.RoundingMode;

/**
 * Aggregated analytics for the Admin Dashboard.
 */
public class DashboardStats {
    private int totalOrdersToday;
    private BigDecimal totalRevenueToday;
    private int pendingOrders;
    private int collectedOrdersToday;
    private int totalFoodItems;
    private int registeredStudents;

    public DashboardStats() {
        this.totalRevenueToday = BigDecimal.ZERO.setScale(2, RoundingMode.HALF_UP);
    }

    public int getTotalOrdersToday() {
        return totalOrdersToday;
    }

    public void setTotalOrdersToday(int totalOrdersToday) {
        this.totalOrdersToday = totalOrdersToday;
    }

    public BigDecimal getTotalRevenueToday() {
        return totalRevenueToday;
    }

    public void setTotalRevenueToday(BigDecimal totalRevenueToday) {
        this.totalRevenueToday = totalRevenueToday != null ? totalRevenueToday.setScale(2, RoundingMode.HALF_UP) : BigDecimal.ZERO.setScale(2, RoundingMode.HALF_UP);
    }

    public int getPendingOrders() {
        return pendingOrders;
    }

    public void setPendingOrders(int pendingOrders) {
        this.pendingOrders = pendingOrders;
    }

    public int getCollectedOrdersToday() {
        return collectedOrdersToday;
    }

    public void setCollectedOrdersToday(int collectedOrdersToday) {
        this.collectedOrdersToday = collectedOrdersToday;
    }

    public int getTotalFoodItems() {
        return totalFoodItems;
    }

    public void setTotalFoodItems(int totalFoodItems) {
        this.totalFoodItems = totalFoodItems;
    }

    public int getRegisteredStudents() {
        return registeredStudents;
    }

    public void setRegisteredStudents(int registeredStudents) {
        this.registeredStudents = registeredStudents;
    }
}

