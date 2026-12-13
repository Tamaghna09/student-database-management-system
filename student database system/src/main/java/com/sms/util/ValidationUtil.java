package com.sms.util;

import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.time.format.DateTimeParseException;
import java.time.format.ResolverStyle;
import java.util.regex.Pattern;

/**
 * Centralized input validation utilities across services and UI dialogs.
 */
public final class ValidationUtil {
    private static final Pattern EMAIL_PATTERN = Pattern.compile(
            "^[A-Za-z0-9+_.-]+@[A-Za-z0-9.-]+\\.[A-Za-z]{2,}$"
    );
    private static final Pattern PHONE_PATTERN = Pattern.compile(
            "^[+]?[0-9\\s()-]{7,20}$"
    );
    private static final Pattern ROLL_PATTERN = Pattern.compile(
            "^[A-Za-z0-9/_-]{2,30}$"
    );
    private static final Pattern CODE_PATTERN = Pattern.compile(
            "^[A-Za-z0-9_-]{2,16}$"
    );
    private static final DateTimeFormatter STRICT_ISO_DATE = DateTimeFormatter
            .ofPattern("uuuu-MM-dd")
            .withResolverStyle(ResolverStyle.STRICT);

    private ValidationUtil() {
    }

    public static String requireNonBlank(String value, String fieldName) {
        if (value == null || value.trim().isEmpty()) {
            throw new ValidationException(fieldName + " is required.");
        }
        return value.trim();
    }

    public static String requireValidEmail(String email) {
        String trimmed = requireNonBlank(email, "Email address").toLowerCase();
        if (!EMAIL_PATTERN.matcher(trimmed).matches()) {
            throw new ValidationException("Please enter a valid email address (e.g., student@college.edu).");
        }
        return trimmed;
    }

    public static String requireValidPhone(String phone) {
        String trimmed = requireNonBlank(phone, "Phone number");
        if (!PHONE_PATTERN.matcher(trimmed).matches()) {
            throw new ValidationException("Please enter a valid phone number (7 to 20 digits/characters).");
        }
        return trimmed;
    }

    public static String requireValidRollNumber(String rollNumber) {
        String trimmed = requireNonBlank(rollNumber, "Roll number").toUpperCase();
        if (!ROLL_PATTERN.matcher(trimmed).matches()) {
            throw new ValidationException("Roll number must be 2-30 characters (letters, digits, '-', '_', '/').");
        }
        return trimmed;
    }

    public static String requireValidCode(String code, String fieldName) {
        String trimmed = requireNonBlank(code, fieldName).toUpperCase();
        if (!CODE_PATTERN.matcher(trimmed).matches()) {
            throw new ValidationException(fieldName + " must be 2-16 characters (letters, digits, '-', '_').");
        }
        return trimmed;
    }

    public static LocalDate requireValidDate(String dateStr, String fieldName) {
        String trimmed = requireNonBlank(dateStr, fieldName);
        try {
            return LocalDate.parse(trimmed, STRICT_ISO_DATE);
        } catch (DateTimeParseException e) {
            throw new ValidationException(fieldName + " must be a valid date in YYYY-MM-DD format.");
        }
    }

    public static void validatePasswordStrength(char[] password) {
        if (password == null || password.length < 8) {
            throw new ValidationException("Password must be at least 8 characters long.");
        }
        boolean hasUpper = false;
        boolean hasLower = false;
        boolean hasDigit = false;
        for (char c : password) {
            if (Character.isUpperCase(c)) hasUpper = true;
            else if (Character.isLowerCase(c)) hasLower = true;
            else if (Character.isDigit(c)) hasDigit = true;
        }
        if (!hasUpper || !hasLower || !hasDigit) {
            throw new ValidationException("Password must include at least one uppercase letter, one lowercase letter, and one digit.");
        }
    }
}
