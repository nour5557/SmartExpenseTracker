package com.example.smartexpensetracker.util;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.security.SecureRandom;

/**
 * Password hashing: SHA-256 with a random salt.
 * Stored format in the database:  salt:hash   (both in hexadecimal).
 * The real password is NEVER stored.
 */
public final class PasswordUtils {
    private PasswordUtils() { }

    public static String hashPassword(String password) {
        byte[] salt = new byte[16];
        new SecureRandom().nextBytes(salt);          // random salt = different hash for equal passwords
        String saltHex = toHex(salt);
        return saltHex + ":" + sha256(saltHex + password);
    }

    public static boolean verifyPassword(String password, String stored) {
        if (password == null || stored == null) return false;
        String[] parts = stored.split(":");
        if (parts.length != 2) return false;
        return sha256(parts[0] + password).equals(parts[1]);
    }

    private static String sha256(String input) {
        try {
            MessageDigest digest = MessageDigest.getInstance("SHA-256");
            return toHex(digest.digest(input.getBytes(StandardCharsets.UTF_8)));
        } catch (NoSuchAlgorithmException e) {
            throw new RuntimeException(e);           // SHA-256 always exists on Android
        }
    }

    private static String toHex(byte[] bytes) {
        StringBuilder sb = new StringBuilder();
        for (byte b : bytes) {
            sb.append(String.format("%02x", b));
        }
        return sb.toString();
    }
}
