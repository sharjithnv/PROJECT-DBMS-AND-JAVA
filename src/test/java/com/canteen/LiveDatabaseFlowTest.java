package com.canteen;

import com.canteen.exception.AlreadyCollectedException;
import com.canteen.exception.InvalidTokenException;
import com.canteen.model.*;
import com.canteen.service.*;
import com.canteen.util.QRUtil;

import java.math.BigDecimal;
import java.util.List;

/**
 * End-to-end integration test validating the complete lifecycle against live MySQL canteen_db:
 * 1. Student login
 * 2. Menu fetch
 * 3. Cart addition
 * 4. Atomic checkout & simulated payment
 * 5. QR code generation & ZXing decode
 * 6. Admin token verification
 * 7. Admin atomic handover confirmation
 * 8. Second scan rejection (AlreadyCollectedException)
 * 9. Invalid token rejection (InvalidTokenException)
 */
public class LiveDatabaseFlowTest {

    public static void main(String[] args) {
        System.out.println("================================================================");
        System.out.println("  LIVE MYSQL END-TO-END PRE-ORDER FLOW VERIFICATION");
        System.out.println("================================================================");

        try {
            AuthService authService = new AuthService();
            MenuService menuService = new MenuService();
            OrderService orderService = new OrderService();
            HandoverService handoverService = new HandoverService();

            // STEP 1: Student Login
            System.out.print("[STEP 1] Authenticating Student '23CS101' against MySQL... ");
            Student student = authService.loginStudent("23CS101", "student123");
            if (student == null) {
                throw new IllegalStateException("Student authentication failed against canteen_db");
            }
            System.out.println("PASSED: Welcome " + student.getFullName());

            // STEP 2: Fetch Menu
            System.out.print("[STEP 2] Fetching active food menu from food_items table... ");
            List<FoodItem> menu = menuService.getAvailableMenu();
            if (menu.isEmpty()) {
                throw new IllegalStateException("No available food items found in canteen_db");
            }
            System.out.println("PASSED: Retrieved " + menu.size() + " active menu items");

            // STEP 3: Add Items to Cart
            System.out.print("[STEP 3] Adding items to Cart & calculating total bill... ");
            Cart cart = new Cart();
            FoodItem item1 = menu.get(0); // e.g. Masala Dosa
            FoodItem item2 = menu.get(menu.size() - 1); // e.g. Alphonso Mango Lassi
            cart.addItem(item1);
            cart.addItem(item1); // 2 qty
            cart.addItem(item2); // 1 qty

            BigDecimal expectedTotal = item1.getPrice().multiply(BigDecimal.valueOf(2)).add(item2.getPrice());
            if (cart.getTotalAmount().compareTo(expectedTotal) != 0) {
                throw new IllegalStateException("Cart calculation mismatch: " + cart.getTotalAmount() + " vs " + expectedTotal);
            }
            System.out.println("PASSED: Total = ₹" + cart.getTotalAmount() + " (" + cart.getTotalCount() + " items)");

            // STEP 4: Checkout & Simulated Payment via PaymentGateway
            System.out.print("[STEP 4] Executing checkout and payment confirmation via PaymentGateway... ");
            PaymentDetails paymentDetails = new PaymentDetails();
            paymentDetails.setDemoUpiId("aarav.patel@okcampus");
            paymentDetails.setSpecialNotes("Less spicy sambar, please.");

            Order pendingOrder = orderService.createPendingOrder(student, cart, paymentDetails.getSpecialNotes(), "DEMO_UPI");
            String qr1 = orderService.getPaymentQrPayload(pendingOrder);
            PaymentService paymentService = new PaymentService();
            paymentService.confirmPayment(qr1, "aarav.patel@okcampus");
            Order placedOrder = orderService.confirmPaidOrderAndGenerateToken(pendingOrder.getOrderId());

            if (placedOrder == null || placedOrder.getOrderId() <= 0) {
                throw new IllegalStateException("Checkout failed to return a persisted Order with generated ID");
            }
            if (placedOrder.getToken() == null || placedOrder.getTokenNumber() == null) {
                throw new IllegalStateException("Order did not receive a valid collection token");
            }
            System.out.println("PASSED: Order #" + placedOrder.getOrderId() + " placed! Token: " + placedOrder.getTokenNumber());

            // STEP 5: QR Code Verification (ZXing Encode -> Decode)
            System.out.print("[STEP 5] Verifying ZXing QR Code data payload... ");
            String qrData = placedOrder.getToken().getQrCodeData();
            String extractedToken = QRUtil.extractTokenNumber(qrData);
            if (!placedOrder.getTokenNumber().equals(extractedToken)) {
                throw new IllegalStateException("Extracted token mismatch: " + extractedToken);
            }
            System.out.println("PASSED: ZXing payload matches token " + extractedToken);

            // STEP 6: Admin Login & Handover Lookup
            System.out.print("[STEP 6] Admin 'admin' verifying token for handover... ");
            Admin admin = authService.loginAdmin("admin", "admin123");
            if (admin == null) {
                throw new IllegalStateException("Admin login failed");
            }

            Order verifiedOrder = handoverService.verifyToken(placedOrder.getTokenNumber());
            if (verifiedOrder == null || verifiedOrder.getOrderId() != placedOrder.getOrderId()) {
                throw new IllegalStateException("Handover lookup failed for token " + placedOrder.getTokenNumber());
            }
            System.out.println("PASSED: Verified Order #" + verifiedOrder.getOrderId() + " for student " + verifiedOrder.getStudentName());

            // STEP 7: Confirm Handover (Atomic collection update)
            System.out.print("[STEP 7] Admin confirming physical handover (Atomic UPDATE)... ");
            boolean handoverSuccess = handoverService.confirmHandover(placedOrder.getTokenNumber(), admin.getAdminId());
            if (!handoverSuccess) {
                throw new IllegalStateException("Handover confirmation returned false");
            }
            System.out.println("PASSED: Token is now marked is_collected = TRUE");

            // STEP 8: Second Scan Must Be Rejected (AlreadyCollectedException)
            System.out.print("[STEP 8] Attempting 2nd scan of same token (Must be rejected)... ");
            boolean secondScanBlocked = false;
            try {
                handoverService.verifyToken(placedOrder.getTokenNumber());
            } catch (AlreadyCollectedException expected) {
                secondScanBlocked = true;
                System.out.println("PASSED (Successfully Blocked): " + expected.getMessage());
            }

            if (!secondScanBlocked) {
                throw new IllegalStateException("CRITICAL: Second scan was NOT rejected!");
            }

            // STEP 9: Invalid Token Check (InvalidTokenException)
            System.out.print("[STEP 9] Attempting lookup of invalid fake token... ");
            boolean invalidTokenBlocked = false;
            try {
                handoverService.verifyToken("TK-FAKE-999999");
            } catch (InvalidTokenException expected) {
                invalidTokenBlocked = true;
                System.out.println("PASSED (Successfully Rejected): " + expected.getMessage());
            }

            if (!invalidTokenBlocked) {
                throw new IllegalStateException("CRITICAL: Invalid token was NOT rejected!");
            }

            System.out.println("================================================================");
            System.out.println("  ALL 9 LIVE DATABASE FLOW STEPS PASSED SUCCESSFULLY (100%)");
            System.out.println("================================================================");

        } catch (Exception e) {
            System.err.println("\nTEST FAILED WITH EXCEPTION:");
            e.printStackTrace();
            System.exit(1);
        }
    }
}

