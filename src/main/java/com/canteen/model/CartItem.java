package com.canteen.model;

import java.math.BigDecimal;
import java.math.RoundingMode;

/**
 * An item in the student's active shopping cart.
 */
public class CartItem {
    private final FoodItem foodItem;
    private int quantity;

    public CartItem(FoodItem foodItem, int quantity) {
        if (foodItem == null) {
            throw new IllegalArgumentException("Food item cannot be null");
        }
        this.foodItem = foodItem;
        this.quantity = Math.max(1, quantity);
    }

    public FoodItem getFoodItem() {
        return foodItem;
    }

    public int getQuantity() {
        return quantity;
    }

    public void setQuantity(int quantity) {
        this.quantity = quantity;
    }

    public void increment() {
        this.quantity++;
    }

    public void decrement() {
        if (this.quantity > 1) {
            this.quantity--;
        }
    }

    public BigDecimal getSubtotal() {
        return foodItem.getPrice().multiply(BigDecimal.valueOf(quantity)).setScale(2, RoundingMode.HALF_UP);
    }
}

