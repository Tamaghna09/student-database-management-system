package com.sms.util;

/**
 * Wraps unexpected SQL or database connectivity failures with user-friendly context.
 */
public class DatabaseException extends RuntimeException {
    public DatabaseException(String message, Throwable cause) {
        super(message, cause);
    }
}
