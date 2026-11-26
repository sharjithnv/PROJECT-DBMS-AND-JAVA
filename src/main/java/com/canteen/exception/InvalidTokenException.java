package com.canteen.exception;

/**
 * Thrown when an order collection token is unknown, malformed, or unpaid.
 */
public class InvalidTokenException extends CanteenException {
    private final String token;

    public InvalidTokenException(String token, String message) {
        super(message);
        this.token = token;
    }

    public String getToken() {
        return token;
    }
}

