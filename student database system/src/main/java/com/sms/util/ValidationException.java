package com.sms.util;

/**
 * Thrown when user input fails format, range, or required-field validation.
 */
public class ValidationException extends RuntimeException {
    public ValidationException(String message) {
        super(message);
    }
}
