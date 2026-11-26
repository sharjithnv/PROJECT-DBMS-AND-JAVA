package com.canteen.service;

import com.canteen.dao.OrderDAO;
import com.canteen.dao.PaymentDAO;
import com.canteen.database.DBConnection;
import com.canteen.exception.PaymentFailedException;
import com.canteen.model.Order;
import com.canteen.model.Payment;
import com.canteen.util.PaymentSecurityUtil;
import com.canteen.util.PaymentSecurityUtil.ParsedPaymentQr;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.UUID;

/**
 * Server-side implementation of PaymentGateway.
 * Strictly verifies cryptographic HMAC signature, expiration timestamp,
 * order/amount integrity, and prevents double payments via atomic database transactions.
 */
public class SimulatedGateway implements PaymentGateway {

    private final PaymentDAO paymentDAO = new PaymentDAO();
    private final OrderDAO orderDAO = new OrderDAO();

    @Override
    public PaymentConfirmation confirmPayment(String qrPayload, String payerRef)
            throws PaymentFailedException, SQLException {

        if (payerRef == null || payerRef.trim().isEmpty()) {
            payerRef = "student@campuspay";
        }

        // 1. Parse QR #1 Payload format
        ParsedPaymentQr parsed;
        try {
            parsed = PaymentSecurityUtil.parsePaymentQrPayload(qrPayload);
        } catch (IllegalArgumentException ex) {
            throw new PaymentFailedException("INVALID_FORMAT", "Payload format rejected: " + ex.getMessage());
        }

        // 2. Cryptographic HMAC-SHA256 signature verification
        String secret = DBConnection.getProperty("payment.hmac.secret", "CanteenSecurePaymentSecretKey2026!@#");
        if (!parsed.isSignatureValid(secret)) {
            throw new PaymentFailedException("TAMPERED_PAYLOAD",
                    "CRITICAL: Cryptographic HMAC signature rejected! QR payload has been tampered with or corrupted.");
        }

        // 3. Expiration verification (5 minutes)
        if (parsed.isExpired()) {
            throw new PaymentFailedException("PAYMENT_EXPIRED",
                    "Payment rejected: QR code expired at " + new Date(parsed.getExpiryEpochMillis()) + " (5-minute countdown elapsed).");
        }

        int orderId = parsed.getOrderId();

        // 4. Database Pre-Checks
        Order order = orderDAO.findById(orderId);
        if (order == null) {
            throw new PaymentFailedException("ORDER_NOT_FOUND", "No matching order found for ID #" + orderId);
        }

        if ("CANCELLED".equalsIgnoreCase(order.getStatus())) {
            throw new PaymentFailedException("ORDER_CANCELLED", "Order #" + orderId + " was CANCELLED. Payment cannot be accepted.");
        }

        Payment payment = paymentDAO.findByOrderId(orderId);
        if (payment == null) {
            throw new PaymentFailedException("PAYMENT_NOT_FOUND", "No payment record found for Order #" + orderId);
        }

        if (!parsed.getPaymentRef().equalsIgnoreCase(payment.getPaymentRef())) {
            throw new PaymentFailedException("PAYMENT_REF_MISMATCH",
                    "Payment reference mismatch: QR ref does not match active payment order.");
        }

        if (parsed.getAmount().compareTo(order.getTotalAmount()) != 0 || parsed.getAmount().compareTo(payment.getAmount()) != 0) {
            throw new PaymentFailedException("AMOUNT_MISMATCH",
                    "Amount mismatch! QR Amount ₹" + parsed.getAmount() + " does not match Order Amount ₹" + order.getTotalAmount());
        }

        if ("SUCCESS".equalsIgnoreCase(payment.getPaymentStatus())) {
            throw new PaymentFailedException("ALREADY_PAID",
                    "Order #" + orderId + " is ALREADY PAID (Ref: " + payment.getTransactionRef() + "). Duplicate payment rejected.");
        }

        if ("FAILED".equalsIgnoreCase(payment.getPaymentStatus())) {
            throw new PaymentFailedException("PAYMENT_FAILED",
                    "Payment status is FAILED for Order #" + orderId + ". Please initiate a new order.");
        }

        if (!"PENDING".equalsIgnoreCase(payment.getPaymentStatus())) {
            throw new PaymentFailedException("INVALID_STATUS",
                    "Invalid payment status '" + payment.getPaymentStatus() + "' for Order #" + orderId);
        }

        // 5. Atomic Update in Database: UPDATE ... WHERE payment_status = 'PENDING'
        String timePart = new SimpleDateFormat("yyyyMMddHHmmss").format(new Date());
        String randPart = UUID.randomUUID().toString().substring(0, 6).toUpperCase();
        String confirmedTxnRef = "TXN-UPI-" + timePart + "-" + randPart;

        String updateSql = "UPDATE payments " +
                "SET payment_status = 'SUCCESS', transaction_ref = ?, payment_date = CURRENT_TIMESTAMP " +
                "WHERE order_id = ? AND payment_ref = ? AND payment_status = 'PENDING'";

        try (Connection conn = DBConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(updateSql)) {
            ps.setString(1, confirmedTxnRef);
            ps.setInt(2, orderId);
            ps.setString(3, parsed.getPaymentRef());

            int affected = ps.executeUpdate();
            if (affected == 0) {
                // Determine why the atomic update failed
                Payment current = paymentDAO.findByOrderId(orderId);
                if (current != null && "SUCCESS".equalsIgnoreCase(current.getPaymentStatus())) {
                    throw new PaymentFailedException("ALREADY_PAID",
                            "Order #" + orderId + " was just confirmed by another transaction. Duplicate payment rejected.");
                } else if (current != null && current.getExpiresAt() != null && System.currentTimeMillis() > current.getExpiresAt().getTime()) {
                    throw new PaymentFailedException("PAYMENT_EXPIRED",
                    "Payment window expired right before confirmation could be processed.");
                } else {
                    throw new PaymentFailedException("CONCURRENT_REJECTION",
                            "Could not confirm payment: order state has changed or was cancelled.");
                }
            }
        }

        // 6. Return confirmed payment details
        Payment refreshed = paymentDAO.findByOrderId(orderId);
        return new PaymentConfirmation(
                orderId,
                refreshed.getAmount(),
                refreshed.getPaymentRef(),
                confirmedTxnRef,
                refreshed.getPaymentDate(),
                payerRef
        );
    }
}
