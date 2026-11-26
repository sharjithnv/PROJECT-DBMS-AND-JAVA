package com.canteen.exception;

/**
 * Base exception for canteen domain operations.
 */
public class CanteenException extends Exception {
    public CanteenException(String message) {
        super(message);
    }

    public CanteenException(String message, Throwable cause) {
        super(message, cause);
    }
}

