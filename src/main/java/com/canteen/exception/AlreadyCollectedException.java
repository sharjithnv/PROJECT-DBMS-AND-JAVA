package com.canteen.exception;

import java.sql.Timestamp;

/**
 * Thrown when a token that has already been verified and collected is scanned again.
 * Demonstrates one-time QR token enforcement.
 */
public class AlreadyCollectedException extends CanteenException {
    private final String token;
    private final Timestamp collectedAt;
    private final String collectedByAdminName;

    public AlreadyCollectedException(String token, Timestamp collectedAt, String collectedByAdminName) {
        super(String.format("Token %s was ALREADY COLLECTED at %s%s",
                token,
                collectedAt != null ? collectedAt.toString() : "an earlier time",
                collectedByAdminName != null ? " by " + collectedByAdminName : ""));
        this.token = token;
        this.collectedAt = collectedAt;
        this.collectedByAdminName = collectedByAdminName;
    }

    public String getToken() {
        return token;
    }

    public Timestamp getCollectedAt() {
        return collectedAt;
    }

    public String getCollectedByAdminName() {
        return collectedByAdminName;
    }
}

