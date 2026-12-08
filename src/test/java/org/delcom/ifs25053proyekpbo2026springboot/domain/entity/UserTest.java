package org.delcom.ifs25053proyekpbo2026springboot.domain.entity;

import org.delcom.ifs25053proyekpbo2026springboot.domain.exception.ValidationException;
import org.junit.jupiter.api.Test;

import java.time.LocalDateTime;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class UserTest {

    @Test
    void constructsNormalizesAndMutatesUser() {
        User user = new User(0, "  Rani.01 ", "sha256$aa$bb", " Rani Putri ", Role.USER, null).withId(7);

        assertThat(user.id()).isEqualTo(7);
        assertThat(user.username()).isEqualTo("rani.01");
        assertThat(user.fullName()).isEqualTo("Rani Putri");
        assertThat(user.role()).isEqualTo(Role.USER);
        assertThat(user.photoPath()).isNull();

        user.changeFullName(" Rani Baru ");
        user.changePasswordHash("sha256$cc$dd");
        user.changePhotoPath("/uploads/a.png");

        assertThat(user.fullName()).isEqualTo("Rani Baru");
        assertThat(user.passwordHash()).isEqualTo("sha256$cc$dd");
        assertThat(user.photoPath()).isEqualTo("/uploads/a.png");
    }

    @Test
    void rejectsInvalidUserFields() {
        assertThatThrownBy(() -> new User(1, null, "hash", "Nama", Role.USER, null))
                .isInstanceOf(ValidationException.class);
        assertThatThrownBy(() -> new User(1, "   ", "hash", "Nama", Role.USER, null))
                .isInstanceOf(ValidationException.class);
        assertThatThrownBy(() -> new User(1, "ab", "hash", "Nama", Role.USER, null))
                .isInstanceOf(ValidationException.class);
        assertThatThrownBy(() -> new User(1, "a".repeat(51), "hash", "Nama", Role.USER, null))
                .isInstanceOf(ValidationException.class);
        assertThatThrownBy(() -> new User(1, "user@bad", "hash", "Nama", Role.USER, null))
                .isInstanceOf(ValidationException.class);
        assertThatThrownBy(() -> new User(1, "rani", null, "Nama", Role.USER, null))
                .isInstanceOf(ValidationException.class);
        assertThatThrownBy(() -> new User(1, "rani", " ", "Nama", Role.USER, null))
                .isInstanceOf(ValidationException.class);
        assertThatThrownBy(() -> new User(1, "rani", "hash", null, Role.USER, null))
                .isInstanceOf(ValidationException.class);
        assertThatThrownBy(() -> new User(1, "rani", "hash", "  ", Role.USER, null))
                .isInstanceOf(ValidationException.class);
        assertThatThrownBy(() -> new User(1, "rani", "hash", "x".repeat(201), Role.USER, null))
                .isInstanceOf(ValidationException.class);
        assertThatThrownBy(() -> new User(1, "rani", "hash", "Nama", null, null))
                .isInstanceOf(ValidationException.class);

        User user = new User(1, "rani", "hash", "Nama", Role.USER, null);
        assertThatThrownBy(() -> user.changePasswordHash(null)).isInstanceOf(ValidationException.class);
        assertThatThrownBy(() -> user.changePasswordHash(" ")).isInstanceOf(ValidationException.class);
    }

    @Test
    void recommendationEntityPreservesFields() {
        LocalDateTime now = LocalDateTime.of(2026, 12, 8, 12, 0);
        Recommendation rec = new Recommendation(
                0, 3, "gen-1", RecommendationMode.EXPLORE, RecommendationSource.RULE_BASED,
                null, "Soto Lamongan", "Cocok untuk makan siang", "soto lamongan", now
        ).withId(9);

        assertThat(rec.id()).isEqualTo(9);
        assertThat(rec.userId()).isEqualTo(3);
        assertThat(rec.generationId()).isEqualTo("gen-1");
        assertThat(rec.mode()).isEqualTo(RecommendationMode.EXPLORE);
        assertThat(rec.source()).isEqualTo(RecommendationSource.RULE_BASED);
        assertThat(rec.placeId()).isNull();
        assertThat(rec.title()).isEqualTo("Soto Lamongan");
        assertThat(rec.reason()).isEqualTo("Cocok untuk makan siang");
        assertThat(rec.searchQuery()).isEqualTo("soto lamongan");
        assertThat(rec.createdAt()).isEqualTo(now);
    }
}
