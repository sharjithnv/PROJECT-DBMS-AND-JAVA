package com.canteen.dao;

import com.canteen.database.DBConnection;
import com.canteen.model.Payment;

import java.sql.*;

/**
 * Data Access Object for Payment records.
 * Supports pending payment creation, atomic success confirmation, and polling payment status.
 */
public class PaymentDAO {

    private static final String SELECT_FIELDS =
            "payment_id, order_id, amount, payment_mode, payment_status, payment_ref, expires_at, signature, transaction_ref, payment_date";

    public Payment findByOrderId(int orderId) throws SQLException {
        String sql = "SELECT " + SELECT_FIELDS + " FROM payments WHERE order_id = ?";
        try (Connection conn = DBConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, orderId);
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) {
                    return mapResultSetToPayment(rs);
                }
            }
        }
        return null;
    }

    public Payment findByPaymentRef(String paymentRef) throws SQLException {
        String sql = "SELECT " + SELECT_FIELDS + " FROM payments WHERE payment_ref = ?";
        try (Connection conn = DBConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, paymentRef);
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) {
                    return mapResultSetToPayment(rs);
                }
            }
        }
        return null;
    }

    public Payment findByTransactionRef(String txnRef) throws SQLException {
        String sql = "SELECT " + SELECT_FIELDS + " FROM payments WHERE transaction_ref = ?";
        try (Connection conn = DBConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, txnRef);
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) {
                    return mapResultSetToPayment(rs);
                }
            }
        }
        return null;
    }

    /**
     * Fast read-only query for student screen polling every 2 seconds.
     */
    public String getPaymentStatus(int orderId) throws SQLException {
        String sql = "SELECT payment_status FROM payments WHERE order_id = ?";
        try (Connection conn = DBConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, orderId);
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) {
                    return rs.getString("payment_status");
                }
            }
        }
        return null;
    }

    /**
     * Atomically marks payment status as FAILED if cancelled or expired.
     */
    public boolean markPaymentFailed(int orderId) throws SQLException {
        String sql = "UPDATE payments SET payment_status = 'FAILED' WHERE order_id = ? AND payment_status = 'PENDING'";
        try (Connection conn = DBConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, orderId);
            return ps.executeUpdate() > 0;
        }
    }

    private Payment mapResultSetToPayment(ResultSet rs) throws SQLException {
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

