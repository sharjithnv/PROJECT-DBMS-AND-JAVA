package com.canteen.service;

import com.canteen.dao.FoodItemDAO;
import com.canteen.model.FoodItem;

import java.sql.SQLException;
import java.util.List;

/**
 * Service managing food items catalog and availability.
 */
public class MenuService {

    private final FoodItemDAO foodItemDAO = new FoodItemDAO();

    public List<FoodItem> getAvailableMenu() throws SQLException {
        return foodItemDAO.findAll(false);
    }

    public List<FoodItem> getAllMenuItemsForAdmin() throws SQLException {
        return foodItemDAO.findAll(true);
    }

    public List<FoodItem> searchMenu(String query, String category, boolean includeUnavailable) throws SQLException {
        return foodItemDAO.searchItems(query, category, includeUnavailable);
    }

    public boolean addFoodItem(FoodItem item) throws SQLException {
        return foodItemDAO.insert(item);
    }

    public boolean updateFoodItem(FoodItem item) throws SQLException {
        return foodItemDAO.update(item);
    }

    public boolean toggleAvailability(int itemId, boolean available) throws SQLException {
        return foodItemDAO.toggleAvailability(itemId, available);
    }

    public boolean deleteFoodItem(int itemId) throws SQLException {
        return foodItemDAO.delete(itemId);
    }
}

