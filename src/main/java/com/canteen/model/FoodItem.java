package com.canteen.model;

import java.math.BigDecimal;
import java.math.RoundingMode;

/**
 * Represents a menu item available in the canteen.
 */
public class FoodItem {
    private int itemId;
    private String name;
    private String description;
    private BigDecimal price;
    private String category;
    private boolean available;
    private String iconType;
    private String imageUrl;

    public FoodItem() {
        this.price = BigDecimal.ZERO.setScale(2, RoundingMode.HALF_UP);
        this.available = true;
        this.iconType = "FOOD";
    }

    public FoodItem(int itemId, String name, String description, BigDecimal price, String category, boolean available, String iconType) {
        this(itemId, name, description, price, category, available, iconType, null);
    }

    public FoodItem(int itemId, String name, String description, BigDecimal price, String category, boolean available, String iconType, String imageUrl) {
        this.itemId = itemId;
        this.name = name;
        this.description = description;
        this.price = price != null ? price.setScale(2, RoundingMode.HALF_UP) : BigDecimal.ZERO.setScale(2, RoundingMode.HALF_UP);
        this.category = category;
        this.available = available;
        this.iconType = iconType != null ? iconType : "FOOD";
        this.imageUrl = imageUrl;
    }

    public int getItemId() {
        return itemId;
    }

    public void setItemId(int itemId) {
        this.itemId = itemId;
    }

    public String getName() {
        return name;
    }

    public void setName(String name) {
        this.name = name;
    }

    public String getDescription() {
        return description;
    }

    public void setDescription(String description) {
        this.description = description;
    }

    public BigDecimal getPrice() {
        return price;
    }

    public void setPrice(BigDecimal price) {
        this.price = price != null ? price.setScale(2, RoundingMode.HALF_UP) : BigDecimal.ZERO.setScale(2, RoundingMode.HALF_UP);
    }

    public String getCategory() {
        return category;
    }

    public void setCategory(String category) {
        this.category = category;
    }

    public boolean isAvailable() {
        return available;
    }

    public void setAvailable(boolean available) {
        this.available = available;
    }

    public String getIconType() {
        return iconType;
    }

    public void setIconType(String iconType) {
        this.iconType = iconType;
    }

    public String getImageUrl() {
        return imageUrl;
    }

    public void setImageUrl(String imageUrl) {
        this.imageUrl = imageUrl;
    }

    @Override
    public String toString() {
        return name + " (₹" + price + ")";
    }
}

