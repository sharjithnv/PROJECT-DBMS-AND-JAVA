package com.canteen.service;

import com.canteen.exception.PaymentFailedException;

import java.sql.SQLException;

/**
 * Pluggable Payment Gateway Interface for server-side payment confirmation.
 * Allows SimulatedGateway, mobile app callbacks, or third-party gateways (UPI/Razorpay)
 * to confirm payments without modifying the student desktop UI.
 */
public interface PaymentGateway {

    /**
     * Confirms payment using the QR #1 payload and payer information.
     * Validates HMAC-SHA256 signature, expiry, order status, and amount.
     * Executes atomic update: payment_status = SUCCESS.
     *
     * @param qrPayload raw QR #1 payload string ("PAY|orderId|amount|paymentRef|expiry|signature")
     * @param payerRef identifier of the payer (e.g. "student@okcampus")
     * @return PaymentConfirmation containing confirmed transaction details
     * @throws PaymentFailedException if signature is invalid, expired, cancelled, or already paid
     * @throws SQLException on database connectivity error
     */
    PaymentConfirmation confirmPayment(String qrPayload, String payerRef)
            throws PaymentFailedException, SQLException;
}
