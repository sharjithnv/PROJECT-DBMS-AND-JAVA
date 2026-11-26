package com.canteen.service;

import com.canteen.dao.PaymentDAO;
import com.canteen.exception.PaymentFailedException;
import com.canteen.model.Payment;

import java.sql.SQLException;

/**
 * Service orchestrating payment gateway operations and polling payment statuses.
 * Enforces server-only payment confirmation via PaymentGateway.
 * The student UI only reads payment_status; it has ZERO ability to mark payments SUCCESS.
 */
public class PaymentService {

    private final PaymentDAO paymentDAO = new PaymentDAO();
    private final PaymentGateway gateway;

    public PaymentService() {
        this(new SimulatedGateway());
    }

    public PaymentService(PaymentGateway gateway) {
        this.gateway = gateway != null ? gateway : new SimulatedGateway();
    }

    /**
     * Confirms a payment transaction using the QR #1 payload.
     * Can ONLY be invoked by a payer (e.g. PaymentSimulatorApp or UPI callback),
     * NEVER by the student ordering screen.
     *
     * @param qrPayload Raw payload encoded in Payment QR #1
     * @param payerRef  Identifier of the payer (e.g. student@okcampus)
     * @return Confirmed transaction details
     */
    public PaymentConfirmation confirmPayment(String qrPayload, String payerRef)
            throws PaymentFailedException, SQLException {
        return gateway.confirmPayment(qrPayload, payerRef);
    }

    /**
     * Read-only polling method for student desktop screen.
     * Returns "PENDING", "SUCCESS", or "FAILED".
     */
    public String getPaymentStatus(int orderId) throws SQLException {
        return paymentDAO.getPaymentStatus(orderId);
    }

    /**
     * Read-only query to fetch the payment record for display upon confirmation.
     */
    public Payment getPaymentForOrder(int orderId) throws SQLException {
        return paymentDAO.findByOrderId(orderId);
    }

    public PaymentGateway getGateway() {
        return gateway;
    }
}
