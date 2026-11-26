package com.canteen.service;

import com.canteen.dao.CollectionDAO;
import com.canteen.exception.AlreadyCollectedException;
import com.canteen.exception.InvalidTokenException;
import com.canteen.model.Order;

import java.sql.SQLException;

/**
 * Service managing QR token verification and atomic staff handover.
 */
public class HandoverService {

    private final CollectionDAO collectionDAO = new CollectionDAO();

    /**
     * Verifies the token payload and returns order details for display.
     */
    public Order verifyToken(String tokenNumber) throws InvalidTokenException, AlreadyCollectedException, SQLException {
        return collectionDAO.verifyTokenForHandover(tokenNumber);
    }

    /**
     * Atomically marks the token as collected.
     * Enforces one-time QR usage.
     */
    public boolean confirmHandover(String tokenNumber, int adminId)
            throws InvalidTokenException, AlreadyCollectedException, SQLException {
        return collectionDAO.confirmHandoverAtomic(tokenNumber, adminId);
    }
}

