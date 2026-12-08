package com.college.util;

import java.util.regex.Pattern;

/**
 * Server-side input validation and lightweight JSON escaping utilities.
 */
public final class ValidationUtil {

    private static final Pattern EMAIL_PATTERN =
            Pattern.compile("^[A-Za-z0-9+_.-]+@[A-Za-z0-9.-]+\\.[A-Za-z]{2,}$");

    // Allows international Unicode letters, spaces, dots, hyphens, and apostrophes (2-100 chars)
    private static final Pattern NAME_PATTERN =
            Pattern.compile("^[\\p{L}][\\p{L}\\s.'-]{1,99}$");

    // 10-digit mobile number (allows optional leading +country code or spaces/hyphens when cleaned)
    private static final Pattern MOBILE_PATTERN =
            Pattern.compile("^[6-9]\\d{9}$");

    // At least 8 chars, 1 uppercase, 1 lowercase, 1 digit, 1 special character
    private static final Pattern PASSWORD_PATTERN =
            Pattern.compile("^(?=.*\\d)(?=.*[a-z])(?=.*[A-Z])(?=.*[\\W_]).{8,64}$");

    private ValidationUtil() {
    }

    public static String trim(String value) {
        return value == null ? "" : value.trim();
    }

    public static boolean isValidName(String name) {
        String trimmed = trim(name);
        return !trimmed.isEmpty() && NAME_PATTERN.matcher(trimmed).matches();
    }

    public static boolean isValidEmail(String email) {
        String trimmed = trim(email);
        return trimmed.length() <= 100 && EMAIL_PATTERN.matcher(trimmed).matches();
    }

    public static String normalizeMobile(String mobile) {
        return trim(mobile).replaceAll("[\\s-]", "");
    }

    public static boolean isValidMobile(String mobile) {
        String cleaned = normalizeMobile(mobile);
        return MOBILE_PATTERN.matcher(cleaned).matches();
    }

    public static boolean isValidPassword(String password) {
        return password != null && PASSWORD_PATTERN.matcher(password).matches();
    }

    public static boolean isValidCourseField(String value, int maxLen) {
        String trimmed = trim(value);
        return trimmed.length() >= 2 && trimmed.length() <= maxLen;
    }

    public static Integer parsePositiveInt(String raw) {
        try {
            int val = Integer.parseInt(trim(raw));
            return val > 0 ? val : null;
        } catch (NumberFormatException e) {
            return null;
        }
    }

    public static String escapeJson(String value) {
        if (value == null) {
            return "";
        }
        StringBuilder sb = new StringBuilder(value.length() + 16);
        for (int i = 0; i < value.length(); i++) {
            char c = value.charAt(i);
            switch (c) {
                case '"' -> sb.append("\\\"");
                case '\\' -> sb.append("\\\\");
                case '\b' -> sb.append("\\b");
                case '\f' -> sb.append("\\f");
                case '\n' -> sb.append("\\n");
                case '\r' -> sb.append("\\r");
                case '\t' -> sb.append("\\t");
                default -> {
                    if (c < 0x20) {
                        sb.append(String.format("\\u%04x", (int) c));
                    } else {
                        sb.append(c);
                    }
                }
            }
        }
        return sb.toString();
    }
}
