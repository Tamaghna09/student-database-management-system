package com.sms.util;

/**
 * Thrown when a business rule is violated (e.g., duplicate roll number, department in use).
 */
public class BusinessException extends RuntimeException {
    public BusinessException(String message) {
        super(message);
    }
}
