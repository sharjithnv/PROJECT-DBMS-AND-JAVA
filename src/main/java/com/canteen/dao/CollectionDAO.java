package com.canteen.dao;

import com.canteen.database.DBConnection;
import com.canteen.exception.AlreadyCollectedException;
import com.canteen.exception.InvalidTokenException;
import com.canteen.model.CollectionToken;
import com.canteen.model.Order;

import java.sql.*;

/**
 * Data Access Object for Collection Tokens and Handover Verification.
 * Enforces one-time QR usage using single atomic UPDATE ... WHERE is_collected = FALSE.
 */
public class CollectionDAO {

    private final OrderDAO orderDAO = new OrderDAO();

    /**
     * Looks up token and order information before confirmation.
     *
     * @param tokenNumber token string
     * @return Order with all details
     * @throws InvalidTokenException    if token does not exist or payment is not SUCCESS
     * @throws AlreadyCollectedException if token has already been marked collected
     */
    public Order verifyTokenForHandover(String tokenNumber) throws InvalidTokenException, AlreadyCollectedException, SQLException {
        if (tokenNumber == null || tokenNumber.trim().isEmpty()) {
            throw new InvalidTokenException("", "Token number cannot be empty.");
        }

        String cleanToken = tokenNumber.trim();
        if (cleanToken.startsWith("DEMO-PAY") || cleanToken.startsWith("DEMO-CARD") || cleanToken.startsWith("PAY|")) {
            throw new InvalidTokenException(cleanToken, "REJECTED: Scanned code is Payment QR #1, not Collection QR #2. Cannot handover an order using Payment QR.");
        }
        Order order = orderDAO.findByTokenNumber(cleanToken);

        if (order == null || order.getToken() == null) {
            throw new InvalidTokenException(cleanToken, "Invalid Token: No matching order found for '" + cleanToken + "'.");
        }

        // Check if payment was successful
        if (order.getPayment() == null || !order.getPayment().isSuccessful()) {
            throw new InvalidTokenException(cleanToken, "Unpaid Order: Cannot handover an order with pending/failed payment.");
        }

        // Check if already collected
        CollectionToken token = order.getToken();
        if (token.isCollected()) {
            throw new AlreadyCollectedException(cleanToken, token.getCollectedAt(), token.getCollectedByAdminName());
        }

        return order;
    }

    /**
     * Executes atomic collection handover:
     * UPDATE collection_tokens SET is_collected = TRUE, collected_at = NOW(), collected_by_admin = ?
     * WHERE token_number = ? AND is_collected = FALSE
     * <p>
     * Checks affected rows: if 0, another counter collected it concurrently.
     */
    public boolean confirmHandoverAtomic(String tokenNumber, int adminId)
            throws InvalidTokenException, AlreadyCollectedException, SQLException {

        if (tokenNumber == null || tokenNumber.trim().isEmpty()) {
            throw new InvalidTokenException("", "Token number cannot be empty.");
        }

        String cleanToken = tokenNumber.trim();

        String updateTokenSql = "UPDATE collection_tokens SET is_collected = TRUE, collected_at = CURRENT_TIMESTAMP, " +
                "collected_by_admin = ? WHERE token_number = ? AND is_collected = FALSE";
        String updateOrderSql = "UPDATE orders SET status = 'COLLECTED' WHERE token_number = ?";

        Connection conn = null;
        try {
            conn = DBConnection.getConnection();
            conn.setAutoCommit(false); // Atomic Handover Transaction

            int rowsAffected;
            try (PreparedStatement ps = conn.prepareStatement(updateTokenSql)) {
                ps.setInt(1, adminId);
                ps.setString(2, cleanToken);
                rowsAffected = ps.executeUpdate();
            }

            if (rowsAffected == 1) {
                // Also update the order status
                try (PreparedStatement psOrder = conn.prepareStatement(updateOrderSql)) {
                    psOrder.setString(1, cleanToken);
                    psOrder.executeUpdate();
                }
                conn.commit();
                return true;
            } else {
                // Rollback and inspect why 0 rows were updated
                conn.rollback();
                inspectFailureReason(cleanToken);
                return false;
            }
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

    private void inspectFailureReason(String tokenNumber) throws InvalidTokenException, AlreadyCollectedException, SQLException {
        String query = "SELECT ct.is_collected, ct.collected_at, a.full_name AS admin_name " +
                "FROM collection_tokens ct LEFT JOIN admins a ON ct.collected_by_admin = a.admin_id " +
                "WHERE ct.token_number = ?";

        try (Connection conn = DBConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(query)) {
            ps.setString(1, tokenNumber);
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) {
                    boolean collected = rs.getBoolean("is_collected");
                    if (collected) {
                        Timestamp at = rs.getTimestamp("collected_at");
                        String admin = rs.getString("admin_name");
                        throw new AlreadyCollectedException(tokenNumber, at, admin);
                    }
                } else {
                    throw new InvalidTokenException(tokenNumber, "Token '" + tokenNumber + "' does not exist in records.");
                }
            }
        }
    }
}

