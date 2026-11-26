package com.canteen.service;

import com.canteen.exception.PaymentFailedException;
import com.canteen.model.Order;
import com.canteen.model.Payment;

/**
 * Demo UPI payment provider implementing PaymentMethod.
 * Generates Payment QR #1 payload and simulates UPI gateway verification.
 */
public class UpiPayment implements PaymentMethod {

    @Override
    public String generatePaymentQrString(Order order, Payment payment) {
        String txnRef = payment != null ? payment.getTransactionRef() : "PENDING";
        return String.format("DEMO-PAY|%d|%s|%s",
                order.getOrderId(),
                order.getTotalAmount().toPlainString(),
                txnRef);
    }

    @Override
    public boolean verifyGateway(Order order, Payment payment) throws PaymentFailedException {
        if (order == null || order.getTotalAmount() == null) {
            throw new PaymentFailedException("DEMO_UPI", "Invalid order amount for UPI verification.");
        }
        // Simulated gateway approval
        return true;
    }

    @Override
    public String getMethodName() {
        return "Demo UPI (Google Pay / PhonePe / Paytm)";
    }

    @Override
    public String getModeCode() {
        return "DEMO_UPI";
    }
}
