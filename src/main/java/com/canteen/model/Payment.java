package com.canteen.model;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.sql.Timestamp;

/**
 * Payment transaction record associated with an order.
 */
public class Payment {
    private int paymentId;
    private int orderId;
    private BigDecimal amount;
    private String paymentMode;    // DEMO_UPI, CAMPUS_CARD
    private String paymentStatus;  // SUCCESS, FAILED, PENDING
    private String paymentRef;     // Random one-time payment reference (e.g. PREF-...)
    private Timestamp expiresAt;   // Expiration timestamp (5 minutes)
    private String signature;      // Server-side HMAC-SHA256 signature of QR #1
    private String transactionRef; // Confirmed transaction ref (e.g. TXN-UPI-...)
    private Timestamp paymentDate;

    public Payment() {
        this.amount = BigDecimal.ZERO.setScale(2, RoundingMode.HALF_UP);
    }

    public Payment(int paymentId, int orderId, BigDecimal amount, String paymentMode, String paymentStatus, String transactionRef, Timestamp paymentDate) {
        this.paymentId = paymentId;
        this.orderId = orderId;
        this.amount = amount != null ? amount.setScale(2, RoundingMode.HALF_UP) : BigDecimal.ZERO.setScale(2, RoundingMode.HALF_UP);
        this.paymentMode = paymentMode;
        this.paymentStatus = paymentStatus;
        this.transactionRef = transactionRef;
        this.paymentDate = paymentDate;
    }

    public Payment(int paymentId, int orderId, BigDecimal amount, String paymentMode, String paymentStatus,
                   String paymentRef, Timestamp expiresAt, String signature, String transactionRef, Timestamp paymentDate) {
        this.paymentId = paymentId;
        this.orderId = orderId;
        this.amount = amount != null ? amount.setScale(2, RoundingMode.HALF_UP) : BigDecimal.ZERO.setScale(2, RoundingMode.HALF_UP);
        this.paymentMode = paymentMode;
        this.paymentStatus = paymentStatus;
        this.paymentRef = paymentRef;
        this.expiresAt = expiresAt;
        this.signature = signature;
        this.transactionRef = transactionRef;
        this.paymentDate = paymentDate;
    }

    public int getPaymentId() {
        return paymentId;
    }

    public void setPaymentId(int paymentId) {
        this.paymentId = paymentId;
    }

    public int getOrderId() {
        return orderId;
    }

    public void setOrderId(int orderId) {
        this.orderId = orderId;
    }

    public BigDecimal getAmount() {
        return amount;
    }

    public void setAmount(BigDecimal amount) {
        this.amount = amount != null ? amount.setScale(2, RoundingMode.HALF_UP) : BigDecimal.ZERO.setScale(2, RoundingMode.HALF_UP);
    }

    public String getPaymentMode() {
        return paymentMode;
    }

    public void setPaymentMode(String paymentMode) {
        this.paymentMode = paymentMode;
    }

    public String getPaymentStatus() {
        return paymentStatus;
    }

    public void setPaymentStatus(String paymentStatus) {
        this.paymentStatus = paymentStatus;
    }

    public String getPaymentRef() {
        return paymentRef;
    }

    public void setPaymentRef(String paymentRef) {
        this.paymentRef = paymentRef;
    }

    public Timestamp getExpiresAt() {
        return expiresAt;
    }

    public void setExpiresAt(Timestamp expiresAt) {
        this.expiresAt = expiresAt;
    }

    public String getSignature() {
        return signature;
    }

    public void setSignature(String signature) {
        this.signature = signature;
    }

    public String getTransactionRef() {
        return transactionRef;
    }

    public void setTransactionRef(String transactionRef) {
        this.transactionRef = transactionRef;
    }

    public Timestamp getPaymentDate() {
        return paymentDate;
    }

    public void setPaymentDate(Timestamp paymentDate) {
        this.paymentDate = paymentDate;
    }

    public boolean isSuccessful() {
        return "SUCCESS".equalsIgnoreCase(paymentStatus);
    }

    @Override
    public String toString() {
        return "Payment{" +
                "mode='" + paymentMode + '\'' +
                ", status='" + paymentStatus + '\'' +
                ", ref='" + transactionRef + '\'' +
                ", amount=" + amount +
                '}';
    }
}

