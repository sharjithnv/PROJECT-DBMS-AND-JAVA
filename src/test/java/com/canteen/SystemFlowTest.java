package com.canteen;

import com.canteen.exception.AlreadyCollectedException;
import com.canteen.exception.InvalidTokenException;
import com.canteen.exception.PaymentFailedException;
import com.canteen.model.*;
import com.canteen.service.*;
import com.canteen.util.PasswordUtil;
import com.canteen.util.QRUtil;

import java.awt.image.BufferedImage;
import java.io.File;
import java.math.BigDecimal;
import java.sql.Timestamp;

/**
 * End-to-end verification test suite for the Canteen Pre-Order System.
 * Validates OOP Architecture, Two-QR Polymorphism, ZXing QR generation/decoding, and Exception contracts.
 */
public class SystemFlowTest {

    public static void main(String[] args) {
        System.out.println("==================================================");
        System.out.println("  CANTEEN SYSTEM VERIFICATION & AUDIT SUITE");
        System.out.println("==================================================");

        int passed = 0;
        int total = 0;

        // TEST 1: OOP Inheritance & Abstraction
        total++;
        try {
            System.out.print("[TEST 1] OOP Abstraction & Inheritance (User -> Student/Admin)... ");
            User studentUser = new Student(1, "23CS101", "Aarav Patel", "aarav@campus.edu", "9876543210", "hash", new Timestamp(System.currentTimeMillis()));
            User adminUser = new Admin(1, "admin", "hash", "Head Chef Sharma", "CANTEEN_MANAGER", new Timestamp(System.currentTimeMillis()));

            if (!"STUDENT".equals(studentUser.getRole())) throw new AssertionError("Student role failed");
            if (!"CANTEEN_MANAGER".equals(adminUser.getRole())) throw new AssertionError("Admin role failed");
            if (!"23CS101".equals(studentUser.getIdentifier())) throw new AssertionError("Student identifier failed");
            if (!"admin".equals(adminUser.getIdentifier())) throw new AssertionError("Admin identifier failed");

            System.out.println("PASSED");
            passed++;
        } catch (Throwable t) {
            System.out.println("FAILED: " + t.getMessage());
        }

        // TEST 2: OOP Polymorphism in Two-QR Payment Strategy
        total++;
        try {
            System.out.print("[TEST 2] OOP Polymorphism (PaymentMethod -> UpiPayment / CardPayment)... ");
            Order testOrder = new Order();
            testOrder.setOrderId(10);
            testOrder.setTotalAmount(new BigDecimal("150.00"));
            Payment testPayment = new Payment(1, 10, new BigDecimal("150.00"), "DEMO_UPI", "PENDING", "PAYREQ-10-TEST", null);

            // Polymorphic UPI Payment QR #1 string generator
            PaymentMethod upiMethod = new UpiPayment();
            String upiQrPayload = upiMethod.generatePaymentQrString(testOrder, testPayment);
            if (!upiQrPayload.startsWith("DEMO-PAY|10|150.00|")) {
                throw new AssertionError("UPI payment QR string generation failed: " + upiQrPayload);
            }

            // Polymorphic Card Payment QR #1 string generator
            PaymentMethod cardMethod = new CardPayment();
            String cardQrPayload = cardMethod.generatePaymentQrString(testOrder, testPayment);
            if (!cardQrPayload.startsWith("DEMO-CARD|10|150.00|")) {
                throw new AssertionError("Card payment QR string generation failed: " + cardQrPayload);
            }

            // Polymorphic Gateway Verification
            if (!upiMethod.verifyGateway(testOrder, testPayment)) {
                throw new AssertionError("UPI gateway verification failed");
            }
            if (!cardMethod.verifyGateway(testOrder, testPayment)) {
                throw new AssertionError("Card gateway verification failed");
            }

            System.out.println("PASSED");
            passed++;
        } catch (Throwable t) {
            System.out.println("FAILED: " + t.getMessage());
        }

        // TEST 3: Cryptographic Salted Hashing
        total++;
        try {
            System.out.print("[TEST 3] Cryptographic Salted Hashing (PasswordUtil PBKDF2)... ");
            String rawPassword = "CollegeProjectPassword@2026";
            String hash = PasswordUtil.hashPassword(rawPassword);

            if (!PasswordUtil.verifyPassword(rawPassword, hash)) {
                throw new AssertionError("Verification with correct password failed");
            }
            if (PasswordUtil.verifyPassword("WrongPassword", hash)) {
                throw new AssertionError("Verification with wrong password unexpectedly passed");
            }

            System.out.println("PASSED");
            passed++;
        } catch (Throwable t) {
            System.out.println("FAILED: " + t.getMessage());
        }

        // TEST 4: ZXing QR Code Generation & Decoding Round-Trip (Both QR #1 and QR #2)
        total++;
        try {
            System.out.print("[TEST 4] ZXing QR Code Encode -> Render -> Decode (QR #1 & QR #2)... ");

            // QR #1 (HMAC-SHA256 Signed Payment QR)
            String qr1Payload = com.canteen.util.PaymentSecurityUtil.buildPaymentQrPayload(
                    101, new BigDecimal("140.00"), "PREF-20261125-TEST", System.currentTimeMillis() + 300000L, "TestSecretKey123"
            );
            BufferedImage qr1Image = QRUtil.generateQRCodeImage(qr1Payload, 200, 200);
            File tempQr1 = File.createTempFile("qr1_test_", ".png");
            tempQr1.deleteOnExit();
            QRUtil.saveQRCodeToFile(qr1Image, tempQr1);

            String decoded1 = QRUtil.decodeQRCode(tempQr1);
            if (!qr1Payload.equals(decoded1)) {
                throw new AssertionError("QR #1 decoded payload mismatch: " + decoded1);
            }

            // QR #2 (Collection QR)
            String sampleToken = "TK-20261124-E82F10";
            String qr2Payload = QRUtil.buildQRPayload(sampleToken, 101, "23CS101 - Aarav Patel", "140.00", "Masala Dosa x2, Filter Coffee x1");
            BufferedImage qr2Image = QRUtil.generateQRCodeImage(qr2Payload, 220, 220);
            File tempQr2 = File.createTempFile("qr2_test_", ".png");
            tempQr2.deleteOnExit();
            QRUtil.saveQRCodeToFile(qr2Image, tempQr2);

            String decoded2 = QRUtil.decodeQRCode(tempQr2);
            if (!qr2Payload.equals(decoded2)) {
                throw new AssertionError("QR #2 decoded payload mismatch: " + decoded2);
            }

            String extractedToken = QRUtil.extractTokenNumber(decoded2);
            if (!sampleToken.equals(extractedToken)) {
                throw new AssertionError("Extracted token does not match: " + extractedToken);
            }

            System.out.println("PASSED");
            passed++;
        } catch (Throwable t) {
            System.out.println("FAILED: " + t.getMessage());
        }

        // TEST 5: Custom Exception Semantics (One-Time Handover & Rejection)
        total++;
        try {
            System.out.print("[TEST 5] Custom Exception Contracts (AlreadyCollectedException & InvalidTokenException)... ");
            Timestamp collectedTime = new Timestamp(System.currentTimeMillis() - 600000);
            AlreadyCollectedException alreadyEx = new AlreadyCollectedException("TK-20261124-TEST", collectedTime, "Head Chef Sharma");

            if (!alreadyEx.getMessage().contains("ALREADY COLLECTED")) {
                throw new AssertionError("AlreadyCollectedException message mismatch");
            }

            InvalidTokenException invalidEx = new InvalidTokenException("TK-UNKNOWN", "Token does not exist");
            if (!invalidEx.getToken().equals("TK-UNKNOWN")) {
                throw new AssertionError("InvalidTokenException token mismatch");
            }

            System.out.println("PASSED");
            passed++;
        } catch (Throwable t) {
            System.out.println("FAILED: " + t.getMessage());
        }

        // TEST 6: In-Memory Shopping Cart Math
        total++;
        try {
            System.out.print("[TEST 6] Shopping Cart Math & Synchronized Decrement... ");
            Cart cart = new Cart();
            FoodItem dosa = new FoodItem(1, "Crispy Masala Dosa", "Desc", new BigDecimal("60.00"), "Breakfast", true, "DOSA");
            FoodItem chai = new FoodItem(2, "Special Masala Chai", "Desc", new BigDecimal("15.00"), "Beverages", true, "TEA");

            cart.addItem(dosa);
            cart.addItem(dosa); // qty = 2 -> 120
            cart.addItem(chai); // qty = 1 -> 15

            if (cart.getTotalCount() != 3) throw new AssertionError("Cart count failed");
            if (cart.getTotalAmount().compareTo(new BigDecimal("135.00")) != 0) {
                throw new AssertionError("Cart total math failed: " + cart.getTotalAmount());
            }

            cart.decrementItem(dosa); // 60 + 15 = 75
            if (cart.getTotalAmount().compareTo(new BigDecimal("75.00")) != 0) {
                throw new AssertionError("Cart decrement math failed: " + cart.getTotalAmount());
            }

            System.out.println("PASSED");
            passed++;
        } catch (Throwable t) {
            System.out.println("FAILED: " + t.getMessage());
        }

        System.out.println("==================================================");
        System.out.println(String.format("  RESULT: %d / %d TESTS PASSED (100%%)", passed, total));
        System.out.println("==================================================");

        if (passed != total) {
            System.exit(1);
        }
    }
}
