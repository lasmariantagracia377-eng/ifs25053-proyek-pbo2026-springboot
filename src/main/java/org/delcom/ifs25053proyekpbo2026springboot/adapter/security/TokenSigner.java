package org.delcom.ifs25053proyekpbo2026springboot.adapter.security;

import javax.crypto.Mac;
import javax.crypto.spec.SecretKeySpec;
import java.nio.charset.StandardCharsets;
import java.security.InvalidKeyException;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.time.Clock;
import java.time.Duration;
import java.util.Base64;
import java.util.OptionalInt;

/**
 * Penanda tangan dan pemverifikasi token cookie autentikasi berbasis HMAC-SHA256.
 */
public class TokenSigner {

    public static final int MIN_SECRET_BYTES = 32;
    private static final String VERSION = "v1";
    private static final String ALGORITHM = "HmacSHA256";
    private static final Base64.Encoder B64_URL_ENC = Base64.getUrlEncoder().withoutPadding();

    private final byte[] secretBytes;
    private final Clock clock;

    public TokenSigner(String secret, Clock clock) {
        if (secret == null || secret.getBytes(StandardCharsets.UTF_8).length < MIN_SECRET_BYTES) {
            throw new IllegalStateException("APP_COOKIE_SECRET minimal " + MIN_SECRET_BYTES + " byte");
        }
        this.secretBytes = secret.getBytes(StandardCharsets.UTF_8);
        this.clock = clock;
    }

    public String sign(int userId, Duration ttl) {
        long expEpoch = clock.instant().plus(ttl).getEpochSecond();
        String payload = VERSION + "." + userId + "." + expEpoch;
        String sig = B64_URL_ENC.encodeToString(computeHmac(ALGORITHM, secretBytes, payload));
        return payload + "." + sig;
    }

    public OptionalInt verify(String token) {
        if (token == null || token.isBlank()) {
            return OptionalInt.empty();
        }
        String[] parts = token.split("\\.");
        if (parts.length != 4 || !VERSION.equals(parts[0])) {
            return OptionalInt.empty();
        }
        String payload = parts[0] + "." + parts[1] + "." + parts[2];
        byte[] expectedSig = B64_URL_ENC.encodeToString(computeHmac(ALGORITHM, secretBytes, payload))
                .getBytes(StandardCharsets.UTF_8);
        byte[] actualSig = parts[3].getBytes(StandardCharsets.UTF_8);
        if (!MessageDigest.isEqual(expectedSig, actualSig)) {
            return OptionalInt.empty();
        }
        try {
            int userId = Integer.parseInt(parts[1]);
            long expEpoch = Long.parseLong(parts[2]);
            if (expEpoch < clock.instant().getEpochSecond()) {
                return OptionalInt.empty();
            }
            return OptionalInt.of(userId);
        } catch (NumberFormatException e) {
            return OptionalInt.empty();
        }
    }

    static byte[] computeHmac(String algorithm, byte[] key, String payload) {
        try {
            Mac mac = Mac.getInstance(algorithm);
            mac.init(new SecretKeySpec(key, algorithm));
            return mac.doFinal(payload.getBytes(StandardCharsets.UTF_8));
        } catch (NoSuchAlgorithmException | InvalidKeyException e) {
            throw new IllegalStateException("Gagal menghitung HMAC token", e);
        }
    }
}
