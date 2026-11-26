package com.canteen;

import com.canteen.model.Cart;
import com.canteen.model.FoodItem;

import java.math.BigDecimal;

/**
 * Validates the exact user test scenario:
 * 1. Add 3 items using +
 * 2. Reduce one item using -
 * 3. Remove one item
 * 4. Verify live total updates correctly
 */
public class MenuCardCartSyncTest {

    public static void main(String[] args) {
        System.out.println("==================================================");
        System.out.println("  MENU CARD & CART INTERACTIVE SYNC TEST");
        System.out.println("==================================================");

        Cart cart = new Cart();

        FoodItem dosa = new FoodItem(1, "Crispy Masala Dosa", "Description", new BigDecimal("60.00"), "Breakfast", true, "DOSA");
        FoodItem chai = new FoodItem(2, "Special Masala Chai", "Description", new BigDecimal("15.00"), "Beverages", true, "TEA");
        FoodItem sandwich = new FoodItem(3, "Grilled Veg Cheese Sandwich", "Description", new BigDecimal("50.00"), "Snacks", true, "SANDWICH");

        // Action 1: Add 3 items using + (Dosa x1, Chai x1, Sandwich x1)
        System.out.println("\n[ACTION 1] Adding 3 items using [+]...");
        cart.addItem(dosa);
        cart.addItem(chai);
        cart.addItem(sandwich);

        System.out.println("  - Dosa qty: " + cart.getQuantityForItem(dosa.getItemId()));
        System.out.println("  - Chai qty: " + cart.getQuantityForItem(chai.getItemId()));
        System.out.println("  - Sandwich qty: " + cart.getQuantityForItem(sandwich.getItemId()));
        System.out.println("  - Total Count: " + cart.getTotalCount());
        System.out.println("  - Bill Total: ₹" + cart.getTotalAmount());

        if (cart.getTotalCount() != 3) {
            throw new AssertionError("Expected total count 3, got: " + cart.getTotalCount());
        }
        // 60 + 15 + 50 = 125.00
        if (cart.getTotalAmount().compareTo(new BigDecimal("125.00")) != 0) {
            throw new AssertionError("Expected 125.00, got: " + cart.getTotalAmount());
        }
        System.out.println("  ✔ ACTION 1 PASSED: Total = ₹125.00 (3 items)");

        // Action 2: Add 1 more Dosa (qty=2), then reduce one using [-]
        System.out.println("\n[ACTION 2] Increasing Dosa to 2, then reducing one using [-]...");
        cart.addItem(dosa); // Dosa now 2 (Total: 185.00, 4 items)
        System.out.println("  - Dosa after [+]: " + cart.getQuantityForItem(dosa.getItemId()) + " (Total: ₹" + cart.getTotalAmount() + ")");
        cart.decrementItem(dosa); // Dosa reduced back to 1 (Total: 125.00, 3 items)
        System.out.println("  - Dosa after [-]: " + cart.getQuantityForItem(dosa.getItemId()) + " (Total: ₹" + cart.getTotalAmount() + ")");

        if (cart.getQuantityForItem(dosa.getItemId()) != 1) {
            throw new AssertionError("Expected Dosa qty 1, got: " + cart.getQuantityForItem(dosa.getItemId()));
        }
        if (cart.getTotalAmount().compareTo(new BigDecimal("125.00")) != 0) {
            throw new AssertionError("Expected 125.00, got: " + cart.getTotalAmount());
        }
        System.out.println("  ✔ ACTION 2 PASSED: Dosa reduced by 1, Total = ₹125.00");

        // Action 3: Reduce Chai using [-] down to 0 (should remove Chai from cart)
        System.out.println("\n[ACTION 3] Reducing Chai using [-] down to 0 (auto-remove)...");
        cart.decrementItem(chai); // Chai is removed
        System.out.println("  - Chai qty after [-]: " + cart.getQuantityForItem(chai.getItemId()));
        System.out.println("  - Total Count: " + cart.getTotalCount());
        System.out.println("  - Bill Total: ₹" + cart.getTotalAmount());

        if (cart.getQuantityForItem(chai.getItemId()) != 0) {
            throw new AssertionError("Expected Chai qty 0, got: " + cart.getQuantityForItem(chai.getItemId()));
        }
        // 60 (Dosa) + 50 (Sandwich) = 110.00
        if (cart.getTotalAmount().compareTo(new BigDecimal("110.00")) != 0) {
            throw new AssertionError("Expected 110.00, got: " + cart.getTotalAmount());
        }
        System.out.println("  ✔ ACTION 3 PASSED: Chai removed at 0, Total = ₹110.00");

        // Action 4: Explicit Remove of Sandwich
        System.out.println("\n[ACTION 4] Removing Sandwich explicitly from Cart...");
        cart.removeItem(sandwich.getItemId());
        System.out.println("  - Sandwich qty after remove: " + cart.getQuantityForItem(sandwich.getItemId()));
        System.out.println("  - Total Count: " + cart.getTotalCount());
        System.out.println("  - Bill Total: ₹" + cart.getTotalAmount());

        if (cart.getQuantityForItem(sandwich.getItemId()) != 0) {
            throw new AssertionError("Expected Sandwich qty 0");
        }
        // Only Dosa remains = 60.00
        if (cart.getTotalAmount().compareTo(new BigDecimal("60.00")) != 0) {
            throw new AssertionError("Expected 60.00, got: " + cart.getTotalAmount());
        }
        if (cart.getTotalCount() != 1) {
            throw new AssertionError("Expected total count 1, got: " + cart.getTotalCount());
        }
        System.out.println("  ✔ ACTION 4 PASSED: Only Dosa remains, Total = ₹60.00 (1 item)");

        System.out.println("\n==================================================");
        System.out.println("  ALL CART & QUANTITY SYNC CHECKS PASSED (100%)");
        System.out.println("==================================================");
    }
}

