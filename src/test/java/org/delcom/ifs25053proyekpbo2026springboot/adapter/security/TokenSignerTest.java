package org.delcom.ifs25053proyekpbo2026springboot.adapter.security;

import org.junit.jupiter.api.Test;

import java.nio.charset.StandardCharsets;
import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.time.ZoneOffset;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class TokenSignerTest {

    private static final String VALID_SECRET = "0123456789abcdef0123456789abcdef";
    private static final Instant T0 = Instant.parse("2026-12-08T10:00:00Z");

    @Test
    void signsAndVerifiesValidTokenAndRejectsTamperedOrExpired() {
        Clock clock = Clock.fixed(T0, ZoneOffset.UTC);
        TokenSigner signer = new TokenSigner(VALID_SECRET, clock);

        String token = signer.sign(42, Duration.ofHours(1));
        assertThat(token).startsWith("v1.42.");
        assertThat(signer.verify(token)).hasValue(42);

        // Tamper signature
        assertThat(signer.verify(token + "x")).isEmpty();
        // Wrong version / format / blank
        assertThat(signer.verify(null)).isEmpty();
        assertThat(signer.verify("  ")).isEmpty();
        assertThat(signer.verify("v1.42.999")).isEmpty();
        assertThat(signer.verify("v2.42.999.abc")).isEmpty();

        // Non-numeric uid/exp validly signed
        String badUidToken = signRaw("v1.abc.9999999999");
        assertThat(signer.verify(badUidToken)).isEmpty();

        // Expired token
        TokenSigner later = new TokenSigner(VALID_SECRET, Clock.fixed(T0.plus(Duration.ofHours(2)), ZoneOffset.UTC));
        assertThat(later.verify(token)).isEmpty();
    }

    @Test
    void rejectsWeakSecretAndUnknownHmacAlgorithm() {
        Clock clock = Clock.fixed(T0, ZoneOffset.UTC);
        assertThatThrownBy(() -> new TokenSigner(null, clock)).isInstanceOf(IllegalStateException.class);
        assertThatThrownBy(() -> new TokenSigner("short", clock)).isInstanceOf(IllegalStateException.class);
        assertThatThrownBy(() -> TokenSigner.computeHmac("NO_SUCH_HMAC", VALID_SECRET.getBytes(StandardCharsets.UTF_8), "x"))
                .isInstanceOf(IllegalStateException.class);
    }

    private static String signRaw(String payload) {
        String sig = java.util.Base64.getUrlEncoder().withoutPadding()
                .encodeToString(TokenSigner.computeHmac("HmacSHA256", VALID_SECRET.getBytes(StandardCharsets.UTF_8), payload));
        return payload + "." + sig;
    }
}
