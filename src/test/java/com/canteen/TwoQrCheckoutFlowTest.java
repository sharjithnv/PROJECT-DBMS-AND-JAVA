package com.canteen;

import com.canteen.dao.OrderDAO;
import com.canteen.exception.AlreadyCollectedException;
import com.canteen.exception.InvalidTokenException;
import com.canteen.model.*;
import com.canteen.service.*;
import com.canteen.util.QRUtil;

import java.math.BigDecimal;
import java.util.List;

/**
 * Validates the strict 4 verification cases for the Two-QR Checkout Flow:
 * Case a) Pay successfully -> QR #2 appears -> admin scan works -> second scan rejected
 * Case b) Cancel at the payment screen -> no token row in collection_tokens
 * Case c) Let the timer expire -> order CANCELLED, no QR #2
 * Case d) Try opening the collection QR for an unpaid order -> blocked
 */
public class TwoQrCheckoutFlowTest {

    public static void main(String[] args) {
        System.out.println("================================================================");
        System.out.println("  TWO-QR CHECKOUT FLOW VERIFICATION (4 TEST CASES)");
        System.out.println("================================================================");

        try {
            AuthService authService = new AuthService();
            MenuService menuService = new MenuService();
            OrderService orderService = new OrderService();
            HandoverService handoverService = new HandoverService();
            OrderDAO orderDAO = new OrderDAO();

            Student student = authService.loginStudent("23CS101", "student123");
            Admin admin = authService.loginAdmin("admin", "admin123");
            List<FoodItem> menu = menuService.getAvailableMenu();

            FoodItem item1 = menu.get(0);
            FoodItem item2 = menu.get(1);

            // ==========================================================
            // CASE A: Pay successfully -> QR #2 appears -> admin scan works -> second scan rejected
            // ==========================================================
            System.out.println("\n[CASE A] Full Successful Two-QR Flow:");
            Cart cartA = new Cart();
            cartA.addItem(item1);
            cartA.addItem(item2);

            // 1. Initiate order (Stage 1) -> PENDING_PAYMENT, payment PENDING, no collection token
            System.out.print("  [1] Creating Order with status PENDING_PAYMENT... ");
            Order orderA = orderService.createPendingOrder(student, cartA, "Case A Test", "DEMO_UPI");
            if (!"PENDING_PAYMENT".equals(orderA.getStatus())) {
                throw new AssertionError("Expected status PENDING_PAYMENT, got: " + orderA.getStatus());
            }
            if (orderA.getTokenNumber() != null) {
                throw new AssertionError("token_number must be null before payment, got: " + orderA.getTokenNumber());
            }
            System.out.println("PASSED: Order #" + orderA.getOrderId() + " created in PENDING_PAYMENT status.");

            // 2. Generate QR #1 (Payment QR)
            System.out.print("  [2] Generating Payment QR #1 string... ");
            String qr1 = orderService.getPaymentQrPayload(orderA);
            if (!qr1.startsWith("PAY|" + orderA.getOrderId() + "|")) {
                throw new AssertionError("QR #1 string format mismatch: " + qr1);
            }
            System.out.println("PASSED: " + qr1);

            // 3. Confirm Payment via PaymentGateway -> marks payment SUCCESS
            System.out.print("  [3] Confirming payment via PaymentService.confirmPayment... ");
            PaymentService paymentService = new PaymentService();
            paymentService.confirmPayment(qr1, "aarav@okcampus");
            Order paidOrderA = orderService.confirmPaidOrderAndGenerateToken(orderA.getOrderId());
            if (!"PLACED".equals(paidOrderA.getStatus())) {
                throw new AssertionError("Expected order status PLACED, got: " + paidOrderA.getStatus());
            }
            if (paidOrderA.getTokenNumber() == null || !paidOrderA.getTokenNumber().startsWith("TK-")) {
                throw new AssertionError("Expected valid token number starting with TK-, got: " + paidOrderA.getTokenNumber());
            }
            if (paidOrderA.getToken() == null || paidOrderA.getToken().getQrCodeData() == null) {
                throw new AssertionError("Collection QR #2 row was not created!");
            }
            System.out.println("PASSED: Order #" + paidOrderA.getOrderId() + " is PLACED with Token " + paidOrderA.getTokenNumber());

            // 4. Admin Scan & Handover
            System.out.print("  [4] Admin verifying Collection Token at handover counter... ");
            Order verifiedOrder = handoverService.verifyToken(paidOrderA.getTokenNumber());
            if (verifiedOrder.getOrderId() != paidOrderA.getOrderId()) {
                throw new AssertionError("Handover verification failed to match order ID");
            }
            System.out.println("PASSED: Verified for " + verifiedOrder.getStudentName());

            System.out.print("  [5] Admin confirming handover (Atomic collection update)... ");
            boolean collected = handoverService.confirmHandover(paidOrderA.getTokenNumber(), admin.getAdminId());
            if (!collected) {
                throw new AssertionError("Handover confirmation returned false");
            }
            System.out.println("PASSED: is_collected marked TRUE.");

            // 5. Second Scan Rejected
            System.out.print("  [6] Attempting second scan of same token (Must be rejected)... ");
            boolean secondScanBlocked = false;
            try {
                handoverService.verifyToken(paidOrderA.getTokenNumber());
            } catch (AlreadyCollectedException ex) {
                secondScanBlocked = true;
                System.out.println("PASSED: Blocked with message -> " + ex.getMessage());
            }
            if (!secondScanBlocked) {
                throw new AssertionError("CRITICAL: Second scan was NOT rejected!");
            }
            System.out.println("✔ CASE A COMPLETE: All criteria satisfied.");

            // ==========================================================
            // CASE B: Cancel at the payment screen -> no token row in collection_tokens
            // ==========================================================
            System.out.println("\n[CASE B] Cancel at the Payment Screen:");
            Cart cartB = new Cart();
            cartB.addItem(item1);

            System.out.print("  [1] Creating Order in PENDING_PAYMENT... ");
            Order orderB = orderService.createPendingOrder(student, cartB, "Case B Test", "DEMO_UPI");
            System.out.println("PASSED: Order #" + orderB.getOrderId());

            System.out.print("  [2] Student clicks 'Cancel' at Payment QR #1 screen... ");
            orderService.cancelPendingOrder(orderB.getOrderId(), "Cancelled by student");

            Order cancelledOrderB = orderDAO.findById(orderB.getOrderId());
            if (!"CANCELLED".equals(cancelledOrderB.getStatus())) {
                throw new AssertionError("Expected order status CANCELLED, got: " + cancelledOrderB.getStatus());
            }
            if (!"FAILED".equals(cancelledOrderB.getPayment().getPaymentStatus())) {
                throw new AssertionError("Expected payment status FAILED, got: " + cancelledOrderB.getPayment().getPaymentStatus());
            }

            // Verify no token row exists in collection_tokens
            if (cancelledOrderB.getToken() != null) {
                throw new AssertionError("CRITICAL: Collection token must NOT exist for cancelled order!");
            }
            System.out.println("PASSED: Order status = CANCELLED, Payment = FAILED, collection_tokens count = 0.");
            System.out.println("✔ CASE B COMPLETE: No token created.");

            // ==========================================================
            // CASE C: Let the timer expire -> order CANCELLED, no QR #2
            // ==========================================================
            System.out.println("\n[CASE C] Countdown Timer Expiration:");
            Cart cartC = new Cart();
            cartC.addItem(item2);

            System.out.print("  [1] Creating Order in PENDING_PAYMENT... ");
            Order orderC = orderService.createPendingOrder(student, cartC, "Case C Test", "DEMO_UPI");
            System.out.println("PASSED: Order #" + orderC.getOrderId());

            System.out.print("  [2] Simulating 5-minute countdown timer expiration... ");
            orderService.cancelPendingOrder(orderC.getOrderId(), "Payment timeout: 5 minutes expired");

            Order expiredOrderC = orderDAO.findById(orderC.getOrderId());
            if (!"CANCELLED".equals(expiredOrderC.getStatus())) {
                throw new AssertionError("Expected order status CANCELLED after timeout, got: " + expiredOrderC.getStatus());
            }
            if (!"FAILED".equals(expiredOrderC.getPayment().getPaymentStatus())) {
                throw new AssertionError("Expected payment status FAILED after timeout, got: " + expiredOrderC.getPayment().getPaymentStatus());
            }
            if (expiredOrderC.getToken() != null) {
                throw new AssertionError("CRITICAL: QR #2 / collection token must NOT exist for timed-out order!");
            }
            System.out.println("PASSED: Order #" + orderC.getOrderId() + " marked CANCELLED, no QR #2 generated.");
            System.out.println("✔ CASE C COMPLETE: Timer expiration handled correctly.");

            // ==========================================================
            // CASE D: Try opening the collection QR for an unpaid order -> blocked
            // ==========================================================
            System.out.println("\n[CASE D] Attempt to Access Collection QR for Unpaid Order:");
            Cart cartD = new Cart();
            cartD.addItem(item1);

            System.out.print("  [1] Creating unpaid Order in PENDING_PAYMENT... ");
            Order orderD = orderService.createPendingOrder(student, cartD, "Case D Test", "DEMO_UPI");
            System.out.println("PASSED: Unpaid Order #" + orderD.getOrderId());

            System.out.print("  [2] Calling orderService.getCollectionTokenForPaidOrder(orderId)... ");
            boolean accessBlocked = false;
            try {
                orderService.getCollectionTokenForPaidOrder(orderD.getOrderId());
            } catch (IllegalStateException expected) {
                accessBlocked = true;
                System.out.println("PASSED: Successfully Blocked -> " + expected.getMessage());
            }
            if (!accessBlocked) {
                throw new AssertionError("CRITICAL: Accessing collection QR for unpaid order was NOT blocked!");
            }

            // Also test for cancelled order
            System.out.print("  [3] Calling orderService.getCollectionTokenForPaidOrder on CANCELLED order #" + orderB.getOrderId() + "... ");
            boolean cancelledBlocked = false;
            try {
                orderService.getCollectionTokenForPaidOrder(orderB.getOrderId());
            } catch (IllegalStateException expected) {
                cancelledBlocked = true;
                System.out.println("PASSED: Successfully Blocked -> " + expected.getMessage());
            }
            if (!cancelledBlocked) {
                throw new AssertionError("CRITICAL: Accessing collection QR for cancelled order was NOT blocked!");
            }

            System.out.println("✔ CASE D COMPLETE: Opening Collection QR for unpaid orders is strictly blocked.");

            System.out.println("\n================================================================");
            System.out.println("  ALL 4 TWO-QR CHECKOUT VERIFICATION CASES PASSED (100%)");
            System.out.println("================================================================");

        } catch (Exception e) {
            System.err.println("\nTEST FAILED WITH EXCEPTION:");
            e.printStackTrace();
            System.exit(1);
        }
    }
}

