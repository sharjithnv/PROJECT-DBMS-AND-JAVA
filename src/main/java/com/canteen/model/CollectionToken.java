package com.canteen.model;

import java.sql.Timestamp;

/**
 * Collection token model linked to an order.
 * Tracks one-time QR usage, timestamps, and staff handover details.
 */
public class CollectionToken {
    private int tokenId;
    private int orderId;
    private String tokenNumber;
    private String qrCodeData;
    private boolean isCollected;
    private Timestamp collectedAt;
    private Integer collectedByAdmin;
    private String collectedByAdminName;

    public CollectionToken() {
        this.isCollected = false;
    }

    public CollectionToken(int tokenId, int orderId, String tokenNumber, String qrCodeData, boolean isCollected, Timestamp collectedAt, Integer collectedByAdmin) {
        this.tokenId = tokenId;
        this.orderId = orderId;
        this.tokenNumber = tokenNumber;
        this.qrCodeData = qrCodeData;
        this.isCollected = isCollected;
        this.collectedAt = collectedAt;
        this.collectedByAdmin = collectedByAdmin;
    }

    public int getTokenId() {
        return tokenId;
    }

    public void setTokenId(int tokenId) {
        this.tokenId = tokenId;
    }

    public int getOrderId() {
        return orderId;
    }

    public void setOrderId(int orderId) {
        this.orderId = orderId;
    }

    public String getTokenNumber() {
        return tokenNumber;
    }

    public void setTokenNumber(String tokenNumber) {
        this.tokenNumber = tokenNumber;
    }

    public String getQrCodeData() {
        return qrCodeData;
    }

    public void setQrCodeData(String qrCodeData) {
        this.qrCodeData = qrCodeData;
    }

    public boolean isCollected() {
        return isCollected;
    }

    public void setCollected(boolean collected) {
        isCollected = collected;
    }

    public Timestamp getCollectedAt() {
        return collectedAt;
    }

    public void setCollectedAt(Timestamp collectedAt) {
        this.collectedAt = collectedAt;
    }

    public Integer getCollectedByAdmin() {
        return collectedByAdmin;
    }

    public void setCollectedByAdmin(Integer collectedByAdmin) {
        this.collectedByAdmin = collectedByAdmin;
    }

    public String getCollectedByAdminName() {
        return collectedByAdminName;
    }

    public void setCollectedByAdminName(String collectedByAdminName) {
        this.collectedByAdminName = collectedByAdminName;
    }

    @Override
    public String toString() {
        return "CollectionToken{" +
                "token='" + tokenNumber + '\'' +
                ", isCollected=" + isCollected +
                ", collectedAt=" + collectedAt +
                '}';
    }
}

