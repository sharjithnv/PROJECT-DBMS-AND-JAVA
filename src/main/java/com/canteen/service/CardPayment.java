package com.canteen.service;

import com.canteen.exception.PaymentFailedException;
import com.canteen.model.Order;
import com.canteen.model.Payment;

/**
 * Campus Dining Card payment provider implementing PaymentMethod.
 * Generates Payment QR #1 payload and simulates smart card wallet deduction.
 */
public class CardPayment implements PaymentMethod {

    @Override
    public String generatePaymentQrString(Order order, Payment payment) {
        String txnRef = payment != null ? payment.getTransactionRef() : "PENDING";
        return String.format("DEMO-CARD|%d|%s|%s",
                order.getOrderId(),
                order.getTotalAmount().toPlainString(),
                txnRef);
    }

    @Override
    public boolean verifyGateway(Order order, Payment payment) throws PaymentFailedException {
        if (order == null || order.getTotalAmount() == null) {
            throw new PaymentFailedException("CAMPUS_CARD", "Invalid order amount for Campus Card verification.");
        }
        // Simulated campus wallet balance deduction approval
        return true;
    }

    @Override
    public String getMethodName() {
        return "Campus Dining Smart Card";
    }

    @Override
    public String getModeCode() {
        return "CAMPUS_CARD";
    }
}
