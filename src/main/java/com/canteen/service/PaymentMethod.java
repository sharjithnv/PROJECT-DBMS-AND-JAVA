package com.canteen.service;

import com.canteen.exception.PaymentFailedException;
import com.canteen.model.Order;
import com.canteen.model.Payment;

/**
 * Polymorphic payment method abstraction.
 * Allows simulated gateway integration or future real payment gateway providers.
 */
public interface PaymentMethod {
    /**
     * Formats the payload string for Payment QR #1.
     * e.g. "DEMO-PAY|orderId|amount|transactionRef"
     */
    String generatePaymentQrString(Order order, Payment payment);

    /**
     * Verifies the payment with the gateway.
     *
     * @param order   Order to verify
     * @param payment Payment record to verify
     * @return true if approved
     * @throws PaymentFailedException if verification fails
     */
    boolean verifyGateway(Order order, Payment payment) throws PaymentFailedException;

    String getMethodName();

    String getModeCode();
}
