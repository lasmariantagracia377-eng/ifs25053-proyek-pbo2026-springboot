package org.delcom.ifs25053proyekpbo2026springboot.domain;

import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class PasswordHasherTest {

    @Test
    void hashAndMatchesUseRandomSaltAndConstantTimeCheck() {
        String h1 = PasswordHasher.hash("rahasia");
        String h2 = PasswordHasher.hash("rahasia");

        assertThat(h1).startsWith("sha256$").isNotEqualTo(h2);
        assertThat(PasswordHasher.matches("rahasia", h1)).isTrue();
        assertThat(PasswordHasher.matches("salah", h1)).isFalse();
    }

    @Test
    void matchesRejectsMalformedOrNullInputs() {
        assertThat(PasswordHasher.matches(null, "sha256$aa$bb")).isFalse();
        assertThat(PasswordHasher.matches("pass", null)).isFalse();
        assertThat(PasswordHasher.matches("pass", "plain")).isFalse();
        assertThat(PasswordHasher.matches("pass", "bcrypt$aa$bb")).isFalse();
        assertThat(PasswordHasher.matches("pass", "sha256$zz$aa")).isFalse();
    }

    @Test
    void digestThrowsOnUnknownAlgorithm() {
        assertThatThrownBy(() -> PasswordHasher.digest("NO_SUCH_ALG", new byte[]{1}, "pass"))
                .isInstanceOf(IllegalStateException.class);
    }
}
