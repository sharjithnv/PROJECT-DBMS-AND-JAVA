package com.canteen.dao;

import com.canteen.database.DBConnection;
import com.canteen.model.*;

import java.sql.*;
import java.util.ArrayList;
import java.util.List;

/**
 * Data Access Object for Orders, Order Items, and Two-Stage Checkout.
 */
public class OrderDAO {

    /**
     * STAGE 1: Creates an order with status PENDING_PAYMENT and payment with status PENDING.
     * Does NOT create a collection token or QR #2 yet.
     */
    public boolean createPendingOrderAtomic(Order order, Payment payment) throws SQLException {
        String insertOrderSql = "INSERT INTO orders (student_id, total_amount, status, token_number, special_notes) VALUES (?, ?, 'PENDING_PAYMENT', NULL, ?)";
        String insertItemSql = "INSERT INTO order_items (order_id, item_id, item_name, unit_price, quantity, subtotal) VALUES (?, ?, ?, ?, ?, ?)";
        String insertPaymentSql = "INSERT INTO payments (order_id, amount, payment_mode, payment_status, payment_ref, expires_at, signature, transaction_ref, payment_date) VALUES (?, ?, ?, 'PENDING', ?, ?, ?, NULL, NULL)";

        Connection conn = null;
        try {
            conn = DBConnection.getConnection();
            conn.setAutoCommit(false); // Begin ACID Transaction

            int orderId;
            // 1. Insert Order in PENDING_PAYMENT status
            try (PreparedStatement psOrder = conn.prepareStatement(insertOrderSql, Statement.RETURN_GENERATED_KEYS)) {
                psOrder.setInt(1, order.getStudentId());
                psOrder.setBigDecimal(2, order.getTotalAmount());
                psOrder.setString(3, order.getSpecialNotes());

                psOrder.executeUpdate();
                try (ResultSet keys = psOrder.getGeneratedKeys()) {
                    if (keys.next()) {
                        orderId = keys.getInt(1);
                        order.setOrderId(orderId);
                        order.setStatus("PENDING_PAYMENT");
                    } else {
                        throw new SQLException("Failed to retrieve generated order_id.");
                    }
                }
            }

            // 2. Insert Order Items (Preserving snapshots)
            try (PreparedStatement psItem = conn.prepareStatement(insertItemSql)) {
                for (OrderItem item : order.getItems()) {
                    item.setOrderId(orderId);
                    psItem.setInt(1, orderId);
                    if (item.getItemId() != null && item.getItemId() > 0) {
                        psItem.setInt(2, item.getItemId());
                    } else {
                        psItem.setNull(2, Types.INTEGER);
                    }
                    psItem.setString(3, item.getItemName());
                    psItem.setBigDecimal(4, item.getUnitPrice());
                    psItem.setInt(5, item.getQuantity());
                    psItem.setBigDecimal(6, item.getSubtotal());
                    psItem.addBatch();
                }
                psItem.executeBatch();
            }

            // 3. Compute HMAC-SHA256 signature with generated orderId if needed
            if (payment.getSignature() == null || payment.getSignature().isEmpty()) {
                String secret = DBConnection.getProperty("payment.hmac.secret", "CanteenSecurePaymentSecretKey2026!@#");
                String formattedAmount = payment.getAmount().setScale(2, java.math.RoundingMode.HALF_UP).toPlainString();
                String dataToSign = "PAY|" + orderId + "|" + formattedAmount + "|" + payment.getPaymentRef() + "|" + payment.getExpiresAt().getTime();
                String signature = com.canteen.util.PaymentSecurityUtil.computeHmacSha256(dataToSign, secret);
                payment.setSignature(signature);
            }

            // 4. Insert Payment in PENDING status
            payment.setOrderId(orderId);
            payment.setPaymentStatus("PENDING");
            try (PreparedStatement psPayment = conn.prepareStatement(insertPaymentSql, Statement.RETURN_GENERATED_KEYS)) {
                psPayment.setInt(1, orderId);
                psPayment.setBigDecimal(2, payment.getAmount());
                psPayment.setString(3, payment.getPaymentMode());
                psPayment.setString(4, payment.getPaymentRef());
                psPayment.setTimestamp(5, payment.getExpiresAt());
                psPayment.setString(6, payment.getSignature());

                psPayment.executeUpdate();
                try (ResultSet keys = psPayment.getGeneratedKeys()) {
                    if (keys.next()) {
                        payment.setPaymentId(keys.getInt(1));
                    }
                }
            }

            // No collection_tokens row is created here!
            conn.commit();
            return true;
        } catch (SQLException ex) {
            if (conn != null) {
                try {
                    conn.rollback();
                } catch (SQLException rollbackEx) {
                    ex.addSuppressed(rollbackEx);
                }
            }
            throw ex;
        } finally {
            if (conn != null) {
                try {
                    conn.setAutoCommit(true);
                    conn.close();
                } catch (SQLException ignored) {
                }
            }
        }
    }

    /**
     * STAGE 2: ONLY executed when payment_status = SUCCESS.
     * In ONE transaction:
     * 1. Confirms payment_status is SUCCESS
     * 2. Sets order status to PLACED
     * 3. Sets token_number on order
     * 4. Creates collection_tokens row (is_collected = FALSE)
     */
    public CollectionToken confirmOrderAndCreateCollectionTokenAtomic(int orderId, String tokenNumber, String qrData) throws SQLException {
        String checkPaymentSql = "SELECT payment_status FROM payments WHERE order_id = ?";
        String checkTokenSql = "SELECT token_id, order_id, token_number, qr_code_data, is_collected, collected_at, collected_by_admin FROM collection_tokens WHERE order_id = ?";
        String updateOrderSql = "UPDATE orders SET status = 'PLACED', token_number = ? WHERE order_id = ? AND status = 'PENDING_PAYMENT'";
        String insertTokenSql = "INSERT INTO collection_tokens (order_id, token_number, qr_code_data, is_collected) VALUES (?, ?, ?, FALSE)";

        Connection conn = null;
        try {
            conn = DBConnection.getConnection();
            conn.setAutoCommit(false); // Begin ACID Transaction

            // 1. Strict validation: Verify payment is SUCCESS in database
            try (PreparedStatement psCheck = conn.prepareStatement(checkPaymentSql)) {
                psCheck.setInt(1, orderId);
                try (ResultSet rs = psCheck.executeQuery()) {
                    if (!rs.next() || !"SUCCESS".equalsIgnoreCase(rs.getString("payment_status"))) {
                        throw new IllegalStateException("CRITICAL: Cannot create Collection QR #2 for unpaid order #" + orderId);
                    }
                }
            }

            // 2. Prevent duplicate token row
            try (PreparedStatement psTokenCheck = conn.prepareStatement(checkTokenSql)) {
                psTokenCheck.setInt(1, orderId);
                try (ResultSet rs = psTokenCheck.executeQuery()) {
                    if (rs.next()) {
                        // Already exists, return existing token
                        CollectionToken existing = new CollectionToken(
                                rs.getInt("token_id"),
                                rs.getInt("order_id"),
                                rs.getString("token_number"),
                                rs.getString("qr_code_data"),
                                rs.getBoolean("is_collected"),
                                rs.getTimestamp("collected_at"),
                                (Integer) rs.getObject("collected_by_admin")
                        );
                        conn.commit();
                        return existing;
                    }
                }
            }

            // 3. Update Order status to PLACED and assign token_number
            try (PreparedStatement psUpdate = conn.prepareStatement(updateOrderSql)) {
                psUpdate.setString(1, tokenNumber);
                psUpdate.setInt(2, orderId);
                psUpdate.executeUpdate();
            }

            // 4. Insert Collection Token row
            CollectionToken token = new CollectionToken();
            token.setOrderId(orderId);
            token.setTokenNumber(tokenNumber);
            token.setQrCodeData(qrData);
            token.setCollected(false);

            try (PreparedStatement psInsert = conn.prepareStatement(insertTokenSql, Statement.RETURN_GENERATED_KEYS)) {
                psInsert.setInt(1, orderId);
                psInsert.setString(2, tokenNumber);
                psInsert.setString(3, qrData);

                psInsert.executeUpdate();
                try (ResultSet keys = psInsert.getGeneratedKeys()) {
                    if (keys.next()) {
                        token.setTokenId(keys.getInt(1));
                    }
                }
            }

            conn.commit();
            return token;
        } catch (SQLException | RuntimeException ex) {
            if (conn != null) {
                try {
                    conn.rollback();
                } catch (SQLException rollbackEx) {
                    ex.addSuppressed(rollbackEx);
                }
            }
            throw ex;
        } finally {
            if (conn != null) {
                try {
                    conn.setAutoCommit(true);
                    conn.close();
                } catch (SQLException ignored) {
                }
            }
        }
    }

    /**
     * Cancels an order that timed out or was cancelled by the student before payment.
     * Sets order status to CANCELLED and payment to FAILED in one transaction.
     */
    public boolean cancelPendingOrderAtomic(int orderId) throws SQLException {
        String updateOrderSql = "UPDATE orders SET status = 'CANCELLED' WHERE order_id = ? AND status = 'PENDING_PAYMENT'";
        String updatePaymentSql = "UPDATE payments SET payment_status = 'FAILED' WHERE order_id = ? AND payment_status = 'PENDING'";

        Connection conn = null;
        try {
            conn = DBConnection.getConnection();
            conn.setAutoCommit(false);

            try (PreparedStatement psOrder = conn.prepareStatement(updateOrderSql)) {
                psOrder.setInt(1, orderId);
                psOrder.executeUpdate();
            }

            try (PreparedStatement psPayment = conn.prepareStatement(updatePaymentSql)) {
                psPayment.setInt(1, orderId);
                psPayment.executeUpdate();
            }

            conn.commit();
            return true;
        } catch (SQLException ex) {
            if (conn != null) {
                try {
                    conn.rollback();
                } catch (SQLException ignored) {
                }
            }
            throw ex;
        } finally {
            if (conn != null) {
                try {
                    conn.setAutoCommit(true);
                    conn.close();
                } catch (SQLException ignored) {
                }
            }
        }
    }

    /**
     * Strictly retrieves the Collection Token ONLY if the order payment is SUCCESS.
     * Throws IllegalStateException if unpaid, preventing any leak or regeneration.
     */
    public CollectionToken getCollectionTokenForPaidOrder(int orderId) throws SQLException {
        String sql = "SELECT p.payment_status, ct.token_id, ct.order_id, ct.token_number, ct.qr_code_data, " +
                "ct.is_collected, ct.collected_at, ct.collected_by_admin, a.full_name AS admin_name " +
                "FROM orders o " +
                "JOIN payments p ON o.order_id = p.order_id " +
                "LEFT JOIN collection_tokens ct ON o.order_id = ct.order_id " +
                "LEFT JOIN admins a ON ct.collected_by_admin = a.admin_id " +
                "WHERE o.order_id = ?";

        try (Connection conn = DBConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, orderId);
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) {
                    String payStatus = rs.getString("payment_status");
                    if (!"SUCCESS".equalsIgnoreCase(payStatus)) {
                        throw new IllegalStateException("BLOCKED: Cannot open Collection QR for unpaid or pending order #" + orderId);
                    }

                    if (rs.getObject("token_id") == null) {
                        return null; // Not yet generated
                    }

                    CollectionToken token = new CollectionToken(
                            rs.getInt("token_id"),
                            rs.getInt("order_id"),
                            rs.getString("token_number"),
                            rs.getString("qr_code_data"),
                            rs.getBoolean("is_collected"),
                            rs.getTimestamp("collected_at"),
                            (Integer) rs.getObject("collected_by_admin")
                    );
                    token.setCollectedByAdminName(rs.getString("admin_name"));
                    return token;
                }
            }
        }
        return null;
    }

    public Order findById(int orderId) throws SQLException {
        String sql = "SELECT o.order_id, o.student_id, s.roll_no, s.full_name, s.phone, o.total_amount, o.status, " +
                "o.token_number, o.special_notes, o.created_at " +
                "FROM orders o JOIN students s ON o.student_id = s.student_id WHERE o.order_id = ?";

        try (Connection conn = DBConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, orderId);
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) {
                    Order order = mapResultSetToOrder(rs);
                    order.setItems(findItemsByOrderId(conn, orderId));
                    order.setPayment(findPaymentByOrderId(conn, orderId));
                    order.setToken(findTokenByOrderId(conn, orderId));
                    return order;
                }
            }
        }
        return null;
    }

    public Order findByTokenNumber(String tokenNumber) throws SQLException {
        String sql = "SELECT o.order_id, o.student_id, s.roll_no, s.full_name, s.phone, o.total_amount, o.status, " +
                "o.token_number, o.special_notes, o.created_at " +
                "FROM orders o JOIN students s ON o.student_id = s.student_id WHERE o.token_number = ?";

        try (Connection conn = DBConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, tokenNumber.trim());
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) {
                    Order order = mapResultSetToOrder(rs);
                    order.setItems(findItemsByOrderId(conn, order.getOrderId()));
                    order.setPayment(findPaymentByOrderId(conn, order.getOrderId()));
                    order.setToken(findTokenByOrderId(conn, order.getOrderId()));
                    return order;
                }
            }
        }
        return null;
    }

    public List<Order> findOrdersByStudent(int studentId) throws SQLException {
        List<Order> list = new ArrayList<>();
        String sql = "SELECT o.order_id, o.student_id, s.roll_no, s.full_name, s.phone, o.total_amount, o.status, " +
                "o.token_number, o.special_notes, o.created_at " +
                "FROM orders o JOIN students s ON o.student_id = s.student_id " +
                "WHERE o.student_id = ? ORDER BY o.created_at DESC";

        try (Connection conn = DBConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, studentId);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    Order order = mapResultSetToOrder(rs);
                    order.setItems(findItemsByOrderId(conn, order.getOrderId()));
                    order.setPayment(findPaymentByOrderId(conn, order.getOrderId()));
                    order.setToken(findTokenByOrderId(conn, order.getOrderId()));
                    list.add(order);
                }
            }
        }
        return list;
    }

    public List<Order> findAllOrders(String statusFilter, String searchTerm) throws SQLException {
        List<Order> list = new ArrayList<>();
        StringBuilder sql = new StringBuilder(
                "SELECT o.order_id, o.student_id, s.roll_no, s.full_name, s.phone, o.total_amount, o.status, " +
                        "o.token_number, o.special_notes, o.created_at " +
                        "FROM orders o JOIN students s ON o.student_id = s.student_id WHERE 1=1 ");

        if (statusFilter != null && !statusFilter.equalsIgnoreCase("ALL")) {
            sql.append("AND o.status = ? ");
        }
        if (searchTerm != null && !searchTerm.trim().isEmpty()) {
            sql.append("AND (o.token_number LIKE ? OR LOWER(s.roll_no) LIKE ? OR LOWER(s.full_name) LIKE ?) ");
        }
        sql.append("ORDER BY o.created_at DESC");

        try (Connection conn = DBConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql.toString())) {
            int idx = 1;
            if (statusFilter != null && !statusFilter.equalsIgnoreCase("ALL")) {
                ps.setString(idx++, statusFilter);
            }
            if (searchTerm != null && !searchTerm.trim().isEmpty()) {
                String term = "%" + searchTerm.trim().toLowerCase() + "%";
                ps.setString(idx++, "%" + searchTerm.trim() + "%");
                ps.setString(idx++, term);
                ps.setString(idx++, term);
            }

            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    Order order = mapResultSetToOrder(rs);
                    order.setItems(findItemsByOrderId(conn, order.getOrderId()));
                    order.setPayment(findPaymentByOrderId(conn, order.getOrderId()));
                    order.setToken(findTokenByOrderId(conn, order.getOrderId()));
                    list.add(order);
                }
            }
        }
        return list;
    }

    public boolean updateOrderStatus(int orderId, String newStatus) throws SQLException {
        String sql = "UPDATE orders SET status = ? WHERE order_id = ?";
        try (Connection conn = DBConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, newStatus);
            ps.setInt(2, orderId);
            return ps.executeUpdate() > 0;
        }
    }

    private List<OrderItem> findItemsByOrderId(Connection conn, int orderId) throws SQLException {
        List<OrderItem> items = new ArrayList<>();
        String sql = "SELECT order_item_id, order_id, item_id, item_name, unit_price, quantity, subtotal FROM order_items WHERE order_id = ?";
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, orderId);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    items.add(new OrderItem(
                            rs.getInt("order_item_id"),
                            rs.getInt("order_id"),
                            (Integer) rs.getObject("item_id"),
                            rs.getString("item_name"),
                            rs.getBigDecimal("unit_price"),
                            rs.getInt("quantity"),
                            rs.getBigDecimal("subtotal")
                    ));
                }
            }
        }
        return items;
    }

    private Payment findPaymentByOrderId(Connection conn, int orderId) throws SQLException {
        String sql = "SELECT payment_id, order_id, amount, payment_mode, payment_status, payment_ref, expires_at, signature, transaction_ref, payment_date FROM payments WHERE order_id = ?";
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, orderId);
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) {
                    return new Payment(
                            rs.getInt("payment_id"),
                            rs.getInt("order_id"),
                            rs.getBigDecimal("amount"),
                            rs.getString("payment_mode"),
                            rs.getString("payment_status"),
                            rs.getString("payment_ref"),
                            rs.getTimestamp("expires_at"),
                            rs.getString("signature"),
                            rs.getString("transaction_ref"),
                            rs.getTimestamp("payment_date")
                    );
                }
            }
        }
        return null;
    }

    private CollectionToken findTokenByOrderId(Connection conn, int orderId) throws SQLException {
        String sql = "SELECT ct.token_id, ct.order_id, ct.token_number, ct.qr_code_data, ct.is_collected, " +
                "ct.collected_at, ct.collected_by_admin, a.full_name AS admin_name " +
                "FROM collection_tokens ct LEFT JOIN admins a ON ct.collected_by_admin = a.admin_id WHERE ct.order_id = ?";
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, orderId);
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) {
                    CollectionToken token = new CollectionToken(
                            rs.getInt("token_id"),
                            rs.getInt("order_id"),
                            rs.getString("token_number"),
                            rs.getString("qr_code_data"),
                            rs.getBoolean("is_collected"),
                            rs.getTimestamp("collected_at"),
                            (Integer) rs.getObject("collected_by_admin")
                    );
                    token.setCollectedByAdminName(rs.getString("admin_name"));
                    return token;
                }
            }
        }
        return null;
    }

    private Order mapResultSetToOrder(ResultSet rs) throws SQLException {
        Order o = new Order(
                rs.getInt("order_id"),
                rs.getInt("student_id"),
                rs.getBigDecimal("total_amount"),
                rs.getString("status"),
                rs.getString("token_number"),
                rs.getString("special_notes"),
                rs.getTimestamp("created_at")
        );
        o.setStudentRollNo(rs.getString("roll_no"));
        o.setStudentName(rs.getString("full_name"));
        o.setStudentPhone(rs.getString("phone"));
        return o;
    }
}
