package com.canteen.dao;

import com.canteen.database.DBConnection;
import com.canteen.model.FoodItem;

import java.sql.*;
import java.util.ArrayList;
import java.util.List;

/**
 * Data Access Object for Food Items with Full CRUD capability and photo URL support.
 */
public class FoodItemDAO {

    private static final String SELECT_COLS = "item_id, name, description, price, category, is_available, icon_type, image_url";

    public List<FoodItem> findAll(boolean includeUnavailable) throws SQLException {
        List<FoodItem> list = new ArrayList<>();
        String sql = includeUnavailable ?
                "SELECT " + SELECT_COLS + " FROM food_items ORDER BY category, name" :
                "SELECT " + SELECT_COLS + " FROM food_items WHERE is_available = TRUE ORDER BY category, name";

        try (Connection conn = DBConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {
            while (rs.next()) {
                list.add(mapResultSetToFoodItem(rs));
            }
        }
        return list;
    }

    public List<FoodItem> findByCategory(String category, boolean includeUnavailable) throws SQLException {
        List<FoodItem> list = new ArrayList<>();
        String sql = includeUnavailable ?
                "SELECT " + SELECT_COLS + " FROM food_items WHERE category = ? ORDER BY name" :
                "SELECT " + SELECT_COLS + " FROM food_items WHERE category = ? AND is_available = TRUE ORDER BY name";

        try (Connection conn = DBConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, category);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    list.add(mapResultSetToFoodItem(rs));
                }
            }
        }
        return list;
    }

    public List<FoodItem> searchItems(String query, String category, boolean includeUnavailable) throws SQLException {
        List<FoodItem> list = new ArrayList<>();
        StringBuilder sql = new StringBuilder("SELECT " + SELECT_COLS + " FROM food_items WHERE 1=1 ");

        if (!includeUnavailable) {
            sql.append("AND is_available = TRUE ");
        }
        if (category != null && !category.equalsIgnoreCase("All")) {
            sql.append("AND category = ? ");
        }
        if (query != null && !query.trim().isEmpty()) {
            sql.append("AND (LOWER(name) LIKE ? OR LOWER(description) LIKE ?) ");
        }
        sql.append("ORDER BY category, name");

        try (Connection conn = DBConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql.toString())) {
            int paramIdx = 1;
            if (category != null && !category.equalsIgnoreCase("All")) {
                ps.setString(paramIdx++, category);
            }
            if (query != null && !query.trim().isEmpty()) {
                String term = "%" + query.trim().toLowerCase() + "%";
                ps.setString(paramIdx++, term);
                ps.setString(paramIdx++, term);
            }

            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    list.add(mapResultSetToFoodItem(rs));
                }
            }
        }
        return list;
    }

    public FoodItem findById(int itemId) throws SQLException {
        String sql = "SELECT " + SELECT_COLS + " FROM food_items WHERE item_id = ?";
        try (Connection conn = DBConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, itemId);
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) {
                    return mapResultSetToFoodItem(rs);
                }
            }
        }
        return null;
    }

    public boolean insert(FoodItem item) throws SQLException {
        String sql = "INSERT INTO food_items (name, description, price, category, is_available, icon_type, image_url) VALUES (?, ?, ?, ?, ?, ?, ?)";
        try (Connection conn = DBConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
            ps.setString(1, item.getName().trim());
            ps.setString(2, item.getDescription() != null ? item.getDescription().trim() : "");
            ps.setBigDecimal(3, item.getPrice());
            ps.setString(4, item.getCategory().trim());
            ps.setBoolean(5, item.isAvailable());
            ps.setString(6, item.getIconType() != null ? item.getIconType() : "FOOD");
            ps.setString(7, item.getImageUrl());

            int affected = ps.executeUpdate();
            if (affected > 0) {
                try (ResultSet keys = ps.getGeneratedKeys()) {
                    if (keys.next()) {
                        item.setItemId(keys.getInt(1));
                    }
                }
                return true;
            }
        }
        return false;
    }

    public boolean update(FoodItem item) throws SQLException {
        String sql = "UPDATE food_items SET name = ?, description = ?, price = ?, category = ?, is_available = ?, icon_type = ?, image_url = ? WHERE item_id = ?";
        try (Connection conn = DBConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, item.getName().trim());
            ps.setString(2, item.getDescription() != null ? item.getDescription().trim() : "");
            ps.setBigDecimal(3, item.getPrice());
            ps.setString(4, item.getCategory().trim());
            ps.setBoolean(5, item.isAvailable());
            ps.setString(6, item.getIconType() != null ? item.getIconType() : "FOOD");
            ps.setString(7, item.getImageUrl());
            ps.setInt(8, item.getItemId());

            return ps.executeUpdate() > 0;
        }
    }

    public boolean toggleAvailability(int itemId, boolean available) throws SQLException {
        String sql = "UPDATE food_items SET is_available = ? WHERE item_id = ?";
        try (Connection conn = DBConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setBoolean(1, available);
            ps.setInt(2, itemId);
            return ps.executeUpdate() > 0;
        }
    }

    public boolean delete(int itemId) throws SQLException {
        String sql = "DELETE FROM food_items WHERE item_id = ?";
        try (Connection conn = DBConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, itemId);
            return ps.executeUpdate() > 0;
        }
    }

    private FoodItem mapResultSetToFoodItem(ResultSet rs) throws SQLException {
        return new FoodItem(
                rs.getInt("item_id"),
                rs.getString("name"),
                rs.getString("description"),
                rs.getBigDecimal("price"),
                rs.getString("category"),
                rs.getBoolean("is_available"),
                rs.getString("icon_type"),
                rs.getString("image_url")
        );
    }
}
