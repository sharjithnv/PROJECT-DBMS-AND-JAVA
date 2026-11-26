package com.canteen.service;

import java.math.BigDecimal;
import java.sql.Timestamp;

/**
 * Encapsulates confirmed payment transaction details returned by PaymentGateway.
 */
public class PaymentConfirmation {

    private final int orderId;
    private final BigDecimal amount;
    private final String paymentRef;
    private final String transactionRef;
    private final Timestamp paymentDate;
    private final String payerRef;

    public PaymentConfirmation(int orderId, BigDecimal amount, String paymentRef, String transactionRef, Timestamp paymentDate, String payerRef) {
        this.orderId = orderId;
        this.amount = amount;
        this.paymentRef = paymentRef;
        this.transactionRef = transactionRef;
        this.paymentDate = paymentDate;
        this.payerRef = payerRef;
    }

    public int getOrderId() {
        return orderId;
    }

    public BigDecimal getAmount() {
        return amount;
    }

    public String getPaymentRef() {
        return paymentRef;
    }

    public String getTransactionRef() {
        return transactionRef;
    }

    public Timestamp getPaymentDate() {
        return paymentDate;
    }

    public String getPayerRef() {
        return payerRef;
    }
}
