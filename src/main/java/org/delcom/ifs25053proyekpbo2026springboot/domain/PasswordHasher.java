package org.delcom.ifs25053proyekpbo2026springboot.domain;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.security.SecureRandom;
import java.util.HexFormat;
import java.util.Objects;

/**
 * Utilitas hash password menggunakan SHA-256 bersalt acak 16 byte.
 */
public final class PasswordHasher {

    private static final String PREFIX = "sha256";
    private static final int SALT_BYTES = 16;
    private static final SecureRandom RANDOM = new SecureRandom();
    private static final HexFormat HEX = HexFormat.of();

    private PasswordHasher() {
    }

    public static String hash(String rawPassword) {
        Objects.requireNonNull(rawPassword, "Password tidak boleh null");
        byte[] salt = new byte[SALT_BYTES];
        RANDOM.nextBytes(salt);
        byte[] digest = digest("SHA-256", salt, rawPassword);
        return PREFIX + "$" + HEX.formatHex(salt) + "$" + HEX.formatHex(digest);
    }

    public static boolean matches(String rawPassword, String storedHash) {
        if (rawPassword == null || storedHash == null) {
            return false;
        }
        String[] parts = storedHash.split("\\$");
        if (parts.length != 3 || !PREFIX.equals(parts[0])) {
            return false;
        }
        try {
            byte[] salt = HEX.parseHex(parts[1]);
            byte[] expected = HEX.parseHex(parts[2]);
            byte[] actual = digest("SHA-256", salt, rawPassword);
            return MessageDigest.isEqual(expected, actual);
        } catch (IllegalArgumentException e) {
            return false;
        }
    }

    static byte[] digest(String algorithm, byte[] salt, String rawPassword) {
        try {
            MessageDigest md = MessageDigest.getInstance(algorithm);
            md.update(salt);
            return md.digest(rawPassword.getBytes(StandardCharsets.UTF_8));
        } catch (NoSuchAlgorithmException e) {
            throw new IllegalStateException("Algoritma hash tidak tersedia: " + algorithm, e);
        }
    }
}
