package com.canteen.service;

import java.math.BigDecimal;

/**
 * Result returned by polymorphic PaymentMethod implementations.
 */
public class PaymentResult {
    private final boolean success;
    private final String transactionRef;
    private final String message;
    private final String paymentMode;
    private final BigDecimal amount;

    public PaymentResult(boolean success, String transactionRef, String message, String paymentMode, BigDecimal amount) {
        this.success = success;
        this.transactionRef = transactionRef;
        this.message = message;
        this.paymentMode = paymentMode;
        this.amount = amount;
    }

    public boolean isSuccess() {
        return success;
    }

    public String getTransactionRef() {
        return transactionRef;
    }

    public String getMessage() {
        return message;
    }

    public String getPaymentMode() {
        return paymentMode;
    }

    public BigDecimal getAmount() {
        return amount;
    }

    @Override
    public String toString() {
        return "PaymentResult{" +
                "success=" + success +
                ", mode='" + paymentMode + '\'' +
                ", ref='" + transactionRef + '\'' +
                ", amount=" + amount +
                '}';
    }
}

