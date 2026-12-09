package com.college.util;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.security.SecureRandom;
import java.util.HexFormat;

/**
 * Utility for salted SHA-256 password hashing and constant-time verification.
 * Stored format: {@code <saltHex>:<sha256Hex>}
 */
public final class PasswordUtil {

    private static final SecureRandom SECURE_RANDOM = new SecureRandom();
    private static final HexFormat HEX = HexFormat.of();

    private PasswordUtil() {
    }

    /**
     * Generates a salted SHA-256 hash for the supplied raw password.
     */
    public static String hashPassword(String rawPassword) {
        byte[] saltBytes = new byte[16];
        SECURE_RANDOM.nextBytes(saltBytes);
        String saltHex = HEX.formatHex(saltBytes);
        return hashWithSalt(saltHex, rawPassword);
    }

    /**
     * Computes a salted SHA-256 hash using an explicit hex salt.
     */
    public static String hashWithSalt(String saltHex, String rawPassword) {
        try {
            MessageDigest md = MessageDigest.getInstance("SHA-256");
            byte[] digest = md.digest((saltHex + ":" + rawPassword).getBytes(StandardCharsets.UTF_8));
            return saltHex + ":" + HEX.formatHex(digest);
        } catch (NoSuchAlgorithmException e) {
            throw new IllegalStateException("SHA-256 algorithm is unavailable", e);
        }
    }

    /**
     * Verifies a plaintext password against a stored {@code salt:hash} value using constant-time comparison.
     */
    public static boolean verifyPassword(String rawPassword, String storedValue) {
        if (rawPassword == null || storedValue == null || storedValue.isBlank()) {
            return false;
        }
        String[] parts = storedValue.split(":", 2);
        if (parts.length != 2) {
            return false;
        }
        String expected = hashWithSalt(parts[0], rawPassword);
        return MessageDigest.isEqual(
                expected.getBytes(StandardCharsets.UTF_8),
                storedValue.getBytes(StandardCharsets.UTF_8)
        );
    }

    /**
     * Generates a cryptographically strong 256-bit (64-char hex) one-time password reset token.
     */
    public static String generateResetToken() {
        byte[] tokenBytes = new byte[32];
        SECURE_RANDOM.nextBytes(tokenBytes);
        return HEX.formatHex(tokenBytes);
    }

    /**
     * Computes a 64-character lowercase SHA-256 hex digest for storing and looking up reset tokens.
     */
    public static String sha256Hex(String value) {
        if (value == null) {
            throw new IllegalArgumentException("Value to hash must not be null");
        }
        try {
            MessageDigest md = MessageDigest.getInstance("SHA-256");
            byte[] digest = md.digest(value.getBytes(StandardCharsets.UTF_8));
            return HEX.formatHex(digest);
        } catch (NoSuchAlgorithmException e) {
            throw new IllegalStateException("SHA-256 algorithm is unavailable", e);
        }
    }
}
