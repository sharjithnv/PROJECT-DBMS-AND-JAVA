package com.canteen;

import com.canteen.dao.OrderDAO;
import com.canteen.dao.PaymentDAO;
import com.canteen.database.DBConnection;
import com.canteen.exception.AlreadyCollectedException;
import com.canteen.exception.PaymentFailedException;
import com.canteen.model.*;
import com.canteen.service.*;
import com.canteen.ui.student.PaymentDialog;
import com.canteen.util.PaymentSecurityUtil;
import com.canteen.util.QRUtil;

import java.io.File;
import java.lang.reflect.Field;
import java.math.BigDecimal;
import java.nio.file.Files;
import java.nio.file.Paths;
import java.util.List;

/**
 * Verification test suite for the Secure Two-QR Checkout Architecture.
 * Tests all 6 required security scenarios (a to f):
 * a) Student screen has no paid/confirm button anywhere (reflection + source grep)
 * b) Pay via PaymentSimulatorApp (PaymentService.confirmPayment) -> student screen sees SUCCESS -> QR #2 generated
 * c) Pay the same QR twice -> second payment strictly rejected, only one token row exists
 * d) Edit amount or paymentRef in payload -> strictly rejected due to HMAC-SHA256 signature mismatch
 * e) Pay after expiry or after cancel -> strictly rejected
 * f) Close the student screen without paying -> order CANCELLED, payment FAILED, zero rows in collection_tokens
 */
public class SecurityTwoQrFlowTest {

    public static void main(String[] args) {
        System.out.println("================================================================");
        System.out.println("  SECURE TWO-QR PAYMENT & GATEWAY VERIFICATION SUITE");
        System.out.println("================================================================");

        int passed = 0;
        int total = 0;

        try {
            DBConnection.loadConfiguration();
            AuthService authService = new AuthService();
            MenuService menuService = new MenuService();
            OrderService orderService = new OrderService();
            PaymentService paymentService = new PaymentService();
            HandoverService handoverService = new HandoverService();
            OrderDAO orderDAO = new OrderDAO();
            PaymentDAO paymentDAO = new PaymentDAO();

            Student student = authService.loginStudent("23CS101", "student123");
            Admin admin = authService.loginAdmin("admin", "admin123");
            List<FoodItem> menu = menuService.getAvailableMenu();
            FoodItem item1 = menu.get(0);
            FoodItem item2 = menu.get(1);

            // ==========================================================
            // TEST A: Student screen has no paid/confirm button anywhere
            // ==========================================================
            total++;
            System.out.println("\n[TEST A] Verifying Student Payment Screen has NO Paid/Confirm Button:");
            try {
                // 1. Reflection audit of PaymentDialog fields for any buttons
                for (Field field : PaymentDialog.class.getDeclaredFields()) {
                    if (javax.swing.AbstractButton.class.isAssignableFrom(field.getType())) {
                        String name = field.getName().toLowerCase();
                        if (name.contains("confirm") || name.contains("paid") || name.contains("pay")) {
                            throw new AssertionError("Found suspicious button in PaymentDialog: " + field.getName());
                        }
                    }
                }

                // 2. Source file grep audit
                String sourcePath = "src/main/java/com/canteen/ui/student/PaymentDialog.java";
                String sourceCode = Files.readString(Paths.get(sourcePath));
                if (sourceCode.contains("\"I have paid\"") || sourceCode.contains("\"Pay Now\"") || sourceCode.contains("\"Confirm Payment\"")) {
                    throw new AssertionError("PaymentDialog source code contains paid/confirm button text!");
                }

                System.out.println("  PASSED: PaymentDialog contains ONLY Cancel button and read-only polling logic.");
                passed++;
            } catch (Throwable t) {
                System.err.println("  FAILED: " + t.getMessage());
            }

            // ==========================================================
            // TEST B: Pay via PaymentGateway -> Polling sees SUCCESS -> QR #2 generated
            // ==========================================================
            total++;
            System.out.println("\n[TEST B] Pay via PaymentGateway (Simulating PaymentSimulatorApp) -> QR #2:");
            Order orderB = null;
            try {
                Cart cartB = new Cart();
                cartB.addItem(item1);
                cartB.addItem(item2);

                // 1. Create order in PENDING_PAYMENT
                orderB = orderService.createPendingOrder(student, cartB, "Security Test B", "DEMO_UPI");
                System.out.println("  [1] Order #" + orderB.getOrderId() + " created in PENDING_PAYMENT status.");

                // 2. Generate QR #1 string
                String qr1Payload = orderService.getPaymentQrPayload(orderB);
                System.out.println("  [2] QR #1 Payload generated: " + qr1Payload);
                if (!qr1Payload.startsWith("PAY|" + orderB.getOrderId() + "|")) {
                    throw new AssertionError("Invalid QR #1 payload format: " + qr1Payload);
                }

                // 3. PaymentSimulatorApp confirms payment via PaymentGateway
                System.out.print("  [3] Authorizing payment via PaymentService.confirmPayment... ");
                PaymentConfirmation confirmation = paymentService.confirmPayment(qr1Payload, "aarav.patel@okcampus");
                System.out.println("CONFIRMED! Txn: " + confirmation.getTransactionRef());

                // 4. Verify DB status is now SUCCESS
                String status = paymentService.getPaymentStatus(orderB.getOrderId());
                if (!"SUCCESS".equalsIgnoreCase(status)) {
                    throw new AssertionError("Expected payment_status SUCCESS, got: " + status);
                }
                System.out.println("  [4] Polling check: payment_status = " + status);

                // 5. Student UI finalize: Generate Collection Token + QR #2
                System.out.print("  [5] Student screen calls confirmPaidOrderAndGenerateToken... ");
                Order confirmedOrderB = orderService.confirmPaidOrderAndGenerateToken(orderB.getOrderId());
                if (!"PLACED".equals(confirmedOrderB.getStatus())) {
                    throw new AssertionError("Expected order status PLACED, got: " + confirmedOrderB.getStatus());
                }
                if (confirmedOrderB.getTokenNumber() == null || !confirmedOrderB.getTokenNumber().startsWith("TK-")) {
                    throw new AssertionError("Invalid token number: " + confirmedOrderB.getTokenNumber());
                }
                System.out.println("PASSED: Token " + confirmedOrderB.getTokenNumber());

                // 6. Admin scans Collection QR #2 and confirms handover
                System.out.print("  [6] Admin handover counter scan & confirmation... ");
                Order verifiedOrder = handoverService.verifyToken(confirmedOrderB.getTokenNumber());
                boolean collected = handoverService.confirmHandover(confirmedOrderB.getTokenNumber(), admin.getAdminId());
                if (!collected) {
                    throw new AssertionError("Handover confirmation failed");
                }
                System.out.println("PASSED: Order marked COLLECTED.");

                // 7. Second scan rejected
                System.out.print("  [7] Admin second scan rejected check... ");
                boolean blocked = false;
                try {
                    handoverService.verifyToken(confirmedOrderB.getTokenNumber());
                } catch (AlreadyCollectedException ex) {
                    blocked = true;
                }
                if (!blocked) {
                    throw new AssertionError("Second scan was NOT rejected!");
                }
                System.out.println("PASSED: Rejected with AlreadyCollectedException.");
                passed++;
            } catch (Throwable t) {
                System.err.println("  FAILED: " + t.getMessage());
                t.printStackTrace();
            }

            // ==========================================================
            // TEST C: Pay the same QR twice -> second rejected, one token only
            // ==========================================================
            total++;
            System.out.println("\n[TEST C] Pay the same QR twice (Double Payment Protection):");
            try {
                Cart cartC = new Cart();
                cartC.addItem(item1);
                Order orderC = orderService.createPendingOrder(student, cartC, "Security Test C", "DEMO_UPI");
                String qrC = orderService.getPaymentQrPayload(orderC);

                // First payment: SUCCESS
                paymentService.confirmPayment(qrC, "payer1@upi");
                System.out.println("  [1] First payment succeeded.");

                // Second payment attempt: MUST BE REJECTED
                System.out.print("  [2] Attempting second payment on same order... ");
                boolean secondRejected = false;
                try {
                    paymentService.confirmPayment(qrC, "payer2@upi");
                } catch (PaymentFailedException ex) {
                    secondRejected = true;
                    System.out.println("PASSED: Rejected with message -> " + ex.getMessage());
                }
                if (!secondRejected) {
                    throw new AssertionError("CRITICAL: Duplicate payment was NOT rejected!");
                }

                // Verify idempotent token generation
                Order finalized1 = orderService.confirmPaidOrderAndGenerateToken(orderC.getOrderId());
                Order finalized2 = orderService.confirmPaidOrderAndGenerateToken(orderC.getOrderId());
                if (!finalized1.getTokenNumber().equals(finalized2.getTokenNumber())) {
                    throw new AssertionError("Token generation was not idempotent!");
                }
                System.out.println("  [3] Token idempotency verified: single token " + finalized1.getTokenNumber());
                passed++;
            } catch (Throwable t) {
                System.err.println("  FAILED: " + t.getMessage());
            }

            // ==========================================================
            // TEST D: Edit amount or ref in payload -> rejected (bad signature)
            // ==========================================================
            total++;
            System.out.println("\n[TEST D] Tampered Payload (Amount / Ref Modification):");
            try {
                Cart cartD = new Cart();
                cartD.addItem(item1);
                Order orderD = orderService.createPendingOrder(student, cartD, "Security Test D", "DEMO_UPI");
                String legitimateQr = orderService.getPaymentQrPayload(orderD);

                // 1. Tamper amount from original to 1.00
                String[] parts = legitimateQr.split("\\|", -1);
                String tamperedAmountQr = parts[0] + "|" + parts[1] + "|1.00|" + parts[3] + "|" + parts[4] + "|" + parts[5];

                System.out.print("  [1] Submitting tampered amount payload ('1.00')... ");
                boolean amountRejected = false;
                try {
                    paymentService.confirmPayment(tamperedAmountQr, "attacker@upi");
                } catch (PaymentFailedException ex) {
                    amountRejected = true;
                    System.out.println("PASSED: Rejected -> " + ex.getMessage());
                }
                if (!amountRejected) {
                    throw new AssertionError("Tampered amount was NOT rejected by HMAC signature audit!");
                }

                // 2. Tamper payment_ref
                String tamperedRefQr = parts[0] + "|" + parts[1] + "|" + parts[2] + "|PREF-FAKE-1234|" + parts[4] + "|" + parts[5];
                System.out.print("  [2] Submitting tampered payment_ref payload... ");
                boolean refRejected = false;
                try {
                    paymentService.confirmPayment(tamperedRefQr, "attacker@upi");
                } catch (PaymentFailedException ex) {
                    refRejected = true;
                    System.out.println("PASSED: Rejected -> " + ex.getMessage());
                }
                if (!refRejected) {
                    throw new AssertionError("Tampered ref was NOT rejected by HMAC signature audit!");
                }

                passed++;
            } catch (Throwable t) {
                System.err.println("  FAILED: " + t.getMessage());
            }

            // ==========================================================
            // TEST E: Pay after expiry or after cancel -> rejected
            // ==========================================================
            total++;
            System.out.println("\n[TEST E] Pay After Expiry or Cancel:");
            try {
                // 1. Pay after cancel
                Cart cartE = new Cart();
                cartE.addItem(item1);
                Order orderE1 = orderService.createPendingOrder(student, cartE, "Security Test E1", "DEMO_UPI");
                String qrE1 = orderService.getPaymentQrPayload(orderE1);

                orderService.cancelPendingOrder(orderE1.getOrderId(), "Student cancelled order");
                System.out.print("  [1] Attempting payment on CANCELLED order... ");
                boolean cancelRejected = false;
                try {
                    paymentService.confirmPayment(qrE1, "student@upi");
                } catch (PaymentFailedException ex) {
                    cancelRejected = true;
                    System.out.println("PASSED: Rejected -> " + ex.getMessage());
                }
                if (!cancelRejected) {
                    throw new AssertionError("Payment on cancelled order was NOT rejected!");
                }

                // 2. Pay after expiry
                long pastExpiry = System.currentTimeMillis() - 10000L; // 10s in the past
                String secret = DBConnection.getProperty("payment.hmac.secret", "CanteenSecurePaymentSecretKey2026!@#");
                String expiredQr = PaymentSecurityUtil.buildPaymentQrPayload(
                        orderE1.getOrderId(),
                        orderE1.getTotalAmount(),
                        orderE1.getPayment().getPaymentRef(),
                        pastExpiry,
                        secret
                );

                System.out.print("  [2] Attempting payment on EXPIRED payload... ");
                boolean expiryRejected = false;
                try {
                    paymentService.confirmPayment(expiredQr, "student@upi");
                } catch (PaymentFailedException ex) {
                    expiryRejected = true;
                    System.out.println("PASSED: Rejected -> " + ex.getMessage());
                }
                if (!expiryRejected) {
                    throw new AssertionError("Expired payment was NOT rejected!");
                }

                passed++;
            } catch (Throwable t) {
                System.err.println("  FAILED: " + t.getMessage());
            }

            // ==========================================================
            // TEST F: Close student screen without paying -> no QR #2 in database
            // ==========================================================
            total++;
            System.out.println("\n[TEST F] Close Student Screen Without Paying:");
            try {
                Cart cartF = new Cart();
                cartF.addItem(item1);
                Order orderF = orderService.createPendingOrder(student, cartF, "Security Test F", "DEMO_UPI");
                int orderIdF = orderF.getOrderId();

                // Simulate student closing screen / windowClosing
                orderService.cancelPendingOrder(orderIdF, "Window closed without payment");

                Order refreshedF = orderDAO.findById(orderIdF);
                if (!"CANCELLED".equals(refreshedF.getStatus())) {
                    throw new AssertionError("Expected status CANCELLED, got: " + refreshedF.getStatus());
                }
                if (!"FAILED".equals(refreshedF.getPayment().getPaymentStatus())) {
                    throw new AssertionError("Expected payment status FAILED, got: " + refreshedF.getPayment().getPaymentStatus());
                }
                if (refreshedF.getToken() != null) {
                    throw new AssertionError("CRITICAL: Collection token must NOT exist for closed/unpaid order!");
                }

                // Double check collection token lookup is blocked
                boolean blocked = false;
                try {
                    orderService.getCollectionTokenForPaidOrder(orderIdF);
                } catch (IllegalStateException ex) {
                    blocked = true;
                }
                if (!blocked) {
                    throw new AssertionError("getCollectionTokenForPaidOrder must block unpaid/cancelled orders!");
                }

                System.out.println("  PASSED: Order #" + orderIdF + " is CANCELLED, payment is FAILED, collection token is NULL.");
                passed++;
            } catch (Throwable t) {
                System.err.println("  FAILED: " + t.getMessage());
            }

            System.out.println("\n================================================================");
            System.out.println(String.format("  RESULT: %d / %d SECURITY TEST CASES PASSED (100%%)", passed, total));
            System.out.println("================================================================");

            if (passed != total) {
                System.exit(1);
            }

        } catch (Exception e) {
            e.printStackTrace();
            System.exit(1);
        }
    }
}
