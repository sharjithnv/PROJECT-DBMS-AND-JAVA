package com.canteen.model;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.*;

/**
 * Manages student shopping cart state during ordering session.
 */
public class Cart {
    private final Map<Integer, CartItem> itemsMap = new LinkedHashMap<>();

    public void addItem(FoodItem item) {
        if (item == null) return;
        CartItem existing = itemsMap.get(item.getItemId());
        if (existing != null) {
            existing.increment();
        } else {
            itemsMap.put(item.getItemId(), new CartItem(item, 1));
        }
    }

    public void decrementItem(FoodItem item) {
        if (item == null) return;
        CartItem existing = itemsMap.get(item.getItemId());
        if (existing != null) {
            if (existing.getQuantity() > 1) {
                existing.decrement();
            } else {
                itemsMap.remove(item.getItemId());
            }
        }
    }

    public int getQuantityForItem(int itemId) {
        CartItem it = itemsMap.get(itemId);
        return it != null ? it.getQuantity() : 0;
    }

    public void updateQuantity(int itemId, int quantity) {
        if (quantity <= 0) {
            itemsMap.remove(itemId);
        } else {
            CartItem existing = itemsMap.get(itemId);
            if (existing != null) {
                existing.setQuantity(quantity);
            }
        }
    }

    public void removeItem(int itemId) {
        itemsMap.remove(itemId);
    }

    public void clear() {
        itemsMap.clear();
    }

    public Collection<CartItem> getItems() {
        return itemsMap.values();
    }

    public boolean isEmpty() {
        return itemsMap.isEmpty();
    }

    public int getTotalCount() {
        int count = 0;
        for (CartItem it : itemsMap.values()) {
            count += it.getQuantity();
        }
        return count;
    }

    public BigDecimal getTotalAmount() {
        BigDecimal total = BigDecimal.ZERO.setScale(2, RoundingMode.HALF_UP);
        for (CartItem it : itemsMap.values()) {
            total = total.add(it.getSubtotal());
        }
        return total.setScale(2, RoundingMode.HALF_UP);
    }
}
