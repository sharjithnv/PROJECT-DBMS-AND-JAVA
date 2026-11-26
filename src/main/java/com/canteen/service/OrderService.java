package com.canteen.service;

import com.canteen.dao.OrderDAO;
import com.canteen.database.DBConnection;
import com.canteen.exception.CanteenException;
import com.canteen.model.*;
import com.canteen.util.PaymentSecurityUtil;
import com.canteen.util.QRUtil;

import java.security.SecureRandom;
import java.sql.SQLException;
import java.sql.Timestamp;
import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.List;
import java.util.UUID;

/**
 * Service managing two-stage checkout flow, pending order creation,
 * server-confirmed collection token generation, and order history.
 * The student UI never marks payment as SUCCESS.
 */
public class OrderService {

    private final OrderDAO orderDAO = new OrderDAO();
    private static final SecureRandom RANDOM = new SecureRandom();

    /**
     * STAGE 1: Creates order in PENDING_PAYMENT status and payment in PENDING status.
     * Generates a random one-time payment_ref and a 5-minute expiration timestamp.
     * Computes server-side HMAC-SHA256 signature for Payment QR #1.
     * Does NOT create a collection token or QR #2 yet.
     */
    public Order createPendingOrder(Student student, Cart cart, String specialNotes, String paymentMode)
            throws CanteenException, SQLException {

        if (student == null) {
            throw new CanteenException("Authentication error: Please log in to complete purchase.");
        }
        if (cart == null || cart.isEmpty()) {
            throw new CanteenException("Cart is empty. Please add items before checking out.");
        }

        // Build order in PENDING_PAYMENT status
        Order order = new Order();
        order.setStudentId(student.getStudentId());
        order.setStudentRollNo(student.getRollNo());
        order.setStudentName(student.getFullName());
        order.setStudentPhone(student.getPhone());
        order.setTotalAmount(cart.getTotalAmount());
        order.setStatus("PENDING_PAYMENT");
        order.setTokenNumber(null);
        order.setSpecialNotes(specialNotes);

        // Snapshot items
        for (CartItem cartItem : cart.getItems()) {
            FoodItem food = cartItem.getFoodItem();
            OrderItem orderItem = new OrderItem(
                    food.getItemId(),
                    food.getName(),
                    food.getPrice(),
                    cartItem.getQuantity()
            );
            order.addItem(orderItem);
        }

        // Build Payment in PENDING status with random one-time payment_ref and 5-min expiry
        Payment payment = new Payment();
        payment.setAmount(order.getTotalAmount());
        payment.setPaymentMode(paymentMode != null ? paymentMode : "DEMO_UPI");
        payment.setPaymentStatus("PENDING");

        String datePart = new SimpleDateFormat("yyyyMMdd").format(new Date());
        String randRef = UUID.randomUUID().toString().substring(0, 8).toUpperCase();
        String paymentRef = "PREF-" + datePart + "-" + randRef;
        long expiryTime = System.currentTimeMillis() + 5 * 60 * 1000L; // 5 minutes

        payment.setPaymentRef(paymentRef);
        payment.setExpiresAt(new Timestamp(expiryTime));

        order.setPayment(payment);

        // Save order and payment atomically in ONE transaction
        orderDAO.createPendingOrderAtomic(order, payment);

        return order;
    }

    /**
     * Builds the Payment QR #1 string for the given pending order.
     * Format: PAY|orderId|amount|paymentRef|expiry|signature
     */
    public String getPaymentQrPayload(Order order) {
        if (order == null || order.getPayment() == null) {
            return null;
        }
        Payment p = order.getPayment();
        String secret = DBConnection.getProperty("payment.hmac.secret", "CanteenSecurePaymentSecretKey2026!@#");
        return PaymentSecurityUtil.buildPaymentQrPayload(
                order.getOrderId(),
                p.getAmount(),
                p.getPaymentRef(),
                p.getExpiresAt().getTime(),
                secret
        );
    }

    /**
     * STAGE 2: Called ONLY after student polling sees payment_status = SUCCESS in database.
     * In ONE transaction:
     * - Strictly verifies payment_status == SUCCESS
     * - Generates unique token number
     * - Generates Collection QR #2 payload
     * - Inserts collection_tokens row (is_collected = false)
     * - Sets order status to PLACED
     */
    public Order confirmPaidOrderAndGenerateToken(int orderId) throws SQLException {
        Order order = orderDAO.findById(orderId);
        if (order == null) {
            throw new IllegalStateException("Order #" + orderId + " not found.");
        }

        // Idempotency guard: If already placed with token, return existing order
        if (order.getTokenNumber() != null && order.getToken() != null) {
            return order;
        }

        // Generate unique collection token number: TK-YYYYMMDD-XXXXXX
        String tokenNumber = generateUniqueTokenNumber();

        // Build QR #2 data string (Collection QR representing all paid items)
        String qrData = QRUtil.buildQRPayload(
                tokenNumber,
                order.getOrderId(),
                order.getStudentRollNo() + " - " + order.getStudentName(),
                order.getTotalAmount().toPlainString(),
                order.getItemsSummary()
        );

        // In ONE database transaction: set status = PLACED, assign token_number, insert collection_tokens
        CollectionToken token = orderDAO.confirmOrderAndCreateCollectionTokenAtomic(orderId, tokenNumber, qrData);

        order.setStatus("PLACED");
        order.setTokenNumber(token.getTokenNumber());
        order.setToken(token);

        return order;
    }

    /**
     * Cancels an order when timer expires or student cancels at payment screen.
     */
    public boolean cancelPendingOrder(int orderId, String reason) throws SQLException {
        return orderDAO.cancelPendingOrderAtomic(orderId);
    }

    /**
     * Strictly retrieves the Collection Token for an order.
     * Blocks and throws IllegalStateException if the order is unpaid or pending.
     */
    public CollectionToken getCollectionTokenForPaidOrder(int orderId) throws SQLException {
        return orderDAO.getCollectionTokenForPaidOrder(orderId);
    }

    public List<Order> getStudentOrderHistory(int studentId) throws SQLException {
        return orderDAO.findOrdersByStudent(studentId);
    }

    public List<Order> getAllOrders(String statusFilter, String searchTerm) throws SQLException {
        return orderDAO.findAllOrders(statusFilter, searchTerm);
    }

    public boolean updateOrderStatus(int orderId, String newStatus) throws SQLException {
        return orderDAO.updateOrderStatus(orderId, newStatus);
    }

    public Order getOrderByToken(String tokenNumber) throws SQLException {
        return orderDAO.findByTokenNumber(tokenNumber);
    }

    public Order getOrderById(int orderId) throws SQLException {
        return orderDAO.findById(orderId);
    }

    private String generateUniqueTokenNumber() {
        String datePart = new SimpleDateFormat("yyyyMMdd").format(new Date());
        byte[] randomBytes = new byte[3];
        RANDOM.nextBytes(randomBytes);
        StringBuilder sb = new StringBuilder();
        for (byte b : randomBytes) {
            sb.append(String.format("%02X", b));
        }
        return "TK-" + datePart + "-" + sb.toString();
    }
}
