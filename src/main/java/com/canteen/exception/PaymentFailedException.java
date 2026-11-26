package com.canteen.exception;

/**
 * Thrown when simulated payment fails (e.g., declined card, invalid UPI format, demo gateway simulation).
 */
public class PaymentFailedException extends CanteenException {
    private final String paymentMode;
    private final String failureReason;

    public PaymentFailedException(String paymentMode, String failureReason) {
        super(String.format("Payment via %s failed: %s", paymentMode, failureReason));
        this.paymentMode = paymentMode;
        this.failureReason = failureReason;
    }

    public String getPaymentMode() {
        return paymentMode;
    }

    public String getFailureReason() {
        return failureReason;
    }
}

