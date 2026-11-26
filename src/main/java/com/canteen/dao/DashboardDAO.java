package com.canteen.dao;

import com.canteen.database.DBConnection;
import com.canteen.model.DashboardStats;

import java.math.BigDecimal;
import java.sql.*;

/**
 * Data Access Object for Admin Analytics and Dashboard reporting.
 * Utilizes aggregate SQL and Database Views.
 */
public class DashboardDAO {

    public DashboardStats getTodayStats() throws SQLException {
        DashboardStats stats = new DashboardStats();

        String statsSql = "SELECT " +
                "COUNT(DISTINCT o.order_id) AS total_orders, " +
                "COALESCE(SUM(o.total_amount), 0.00) AS total_revenue, " +
                "COALESCE(SUM(CASE WHEN ct.is_collected = FALSE AND o.status <> 'CANCELLED' THEN 1 ELSE 0 END), 0) AS pending_orders, " +
                "COALESCE(SUM(CASE WHEN ct.is_collected = TRUE THEN 1 ELSE 0 END), 0) AS collected_orders " +
                "FROM orders o " +
                "LEFT JOIN collection_tokens ct ON o.order_id = ct.order_id " +
                "WHERE DATE(o.created_at) = CURRENT_DATE()";

        String foodCountSql = "SELECT COUNT(*) FROM food_items WHERE is_available = TRUE";
        String studentCountSql = "SELECT COUNT(*) FROM students";

        try (Connection conn = DBConnection.getConnection()) {
            try (PreparedStatement ps = conn.prepareStatement(statsSql);
                 ResultSet rs = ps.executeQuery()) {
                if (rs.next()) {
                    stats.setTotalOrdersToday(rs.getInt("total_orders"));
                    stats.setTotalRevenueToday(rs.getBigDecimal("total_revenue"));
                    stats.setPendingOrders(rs.getInt("pending_orders"));
                    stats.setCollectedOrdersToday(rs.getInt("collected_orders"));
                }
            }

            try (PreparedStatement ps = conn.prepareStatement(foodCountSql);
                 ResultSet rs = ps.executeQuery()) {
                if (rs.next()) {
                    stats.setTotalFoodItems(rs.getInt(1));
                }
            }

            try (PreparedStatement ps = conn.prepareStatement(studentCountSql);
                 ResultSet rs = ps.executeQuery()) {
                if (rs.next()) {
                    stats.setRegisteredStudents(rs.getInt(1));
                }
            }
        }

        return stats;
    }
}

