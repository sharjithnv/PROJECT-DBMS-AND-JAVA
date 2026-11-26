package com.canteen.dao;

import com.canteen.database.DBConnection;
import com.canteen.model.Admin;
import com.canteen.util.PasswordUtil;

import java.sql.*;
import java.util.ArrayList;
import java.util.List;

/**
 * Data Access Object for Admin / Staff operations.
 */
public class AdminDAO {

    public Admin authenticate(String username, String plainPassword) throws SQLException {
        String sql = "SELECT admin_id, username, password_hash, full_name, role, created_at FROM admins WHERE LOWER(username) = LOWER(?)";
        try (Connection conn = DBConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, username.trim());
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) {
                    String storedHash = rs.getString("password_hash");
                    if (PasswordUtil.verifyPassword(plainPassword, storedHash)) {
                        return mapResultSetToAdmin(rs);
                    }
                }
            }
        }
        return null;
    }

    public Admin findById(int adminId) throws SQLException {
        String sql = "SELECT admin_id, username, password_hash, full_name, role, created_at FROM admins WHERE admin_id = ?";
        try (Connection conn = DBConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, adminId);
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) {
                    return mapResultSetToAdmin(rs);
                }
            }
        }
        return null;
    }

    public List<Admin> findAll() throws SQLException {
        List<Admin> list = new ArrayList<>();
        String sql = "SELECT admin_id, username, password_hash, full_name, role, created_at FROM admins ORDER BY full_name ASC";
        try (Connection conn = DBConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {
            while (rs.next()) {
                list.add(mapResultSetToAdmin(rs));
            }
        }
        return list;
    }

    private Admin mapResultSetToAdmin(ResultSet rs) throws SQLException {
        return new Admin(
                rs.getInt("admin_id"),
                rs.getString("username"),
                rs.getString("password_hash"),
                rs.getString("full_name"),
                rs.getString("role"),
                rs.getTimestamp("created_at")
        );
    }
}

