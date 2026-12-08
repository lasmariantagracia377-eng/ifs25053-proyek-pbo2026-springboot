package org.delcom.ifs25053proyekpbo2026springboot.domain.entity;

import org.delcom.ifs25053proyekpbo2026springboot.domain.exception.ValidationException;
import org.delcom.ifs25053proyekpbo2026springboot.domain.model.PlaceDraft;
import org.junit.jupiter.api.Test;

import java.time.LocalDate;
import java.time.LocalDateTime;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class PlaceTest {

    private static final LocalDate TODAY = LocalDate.of(2026, 12, 8);
    private static final LocalDateTime NOW = LocalDateTime.of(2026, 12, 8, 12, 30);

    @Test
    void createMinimalWishlistAndNormalizeVisitedTransitions() {
        PlaceDraft draft = new PlaceDraft(
                "  Warung Mbak Yanti ", PlaceCategory.WARUNG, "  ", null, null,
                " Pecel Lele ", null, PlaceStatus.WISHLIST, 5, false, TODAY, "/uploads/a.jpg", false
        );

        Place place = Place.create(10, draft, TODAY, NOW).withId(4);
        assertThat(place.id()).isEqualTo(4);
        assertThat(place.userId()).isEqualTo(10);
        assertThat(place.name()).isEqualTo("Warung Mbak Yanti");
        assertThat(place.category()).isEqualTo(PlaceCategory.WARUNG);
        assertThat(place.area()).isNull();
        assertThat(place.address()).isNull();
        assertThat(place.signatureDish()).isEqualTo("Pecel Lele");
        assertThat(place.notes()).isEmpty();
        assertThat(place.rating()).isNull();
        assertThat(place.visitedAt()).isNull();
        assertThat(place.photoPath()).isEqualTo("/uploads/a.jpg");
        assertThat(place.priceTier()).isEqualTo(PriceTier.UNKNOWN);
        assertThat(place.createdAt()).isEqualTo(NOW);

        place.markVisited(4, null, TODAY, NOW.plusHours(1));
        assertThat(place.status()).isEqualTo(PlaceStatus.VISITED);
        assertThat(place.rating()).isEqualTo(4);
        assertThat(place.visitedAt()).isEqualTo(TODAY);

        place.toggleFavorite(NOW.plusHours(2));
        assertThat(place.favorite()).isTrue();
        place.toggleFavorite(NOW.plusHours(3));
        assertThat(place.favorite()).isFalse();

        place.changeName("Warung Baru", NOW.plusHours(4));
        assertThat(place.name()).isEqualTo("Warung Baru");

        PlaceDraft backToWishlist = new PlaceDraft(
                "Warung Baru", PlaceCategory.WARUNG, "Balige", "Jl. Sisingamangaraja", 20_000L,
                null, "  Enak  ", PlaceStatus.WISHLIST, 5, true, TODAY, null, true
        );
        place.applyDraft(backToWishlist, TODAY, NOW.plusHours(5));
        assertThat(place.rating()).isNull();
        assertThat(place.visitedAt()).isNull();
        assertThat(place.photoPath()).isNull();
        assertThat(place.area()).isEqualTo("Balige");
        assertThat(place.address()).isEqualTo("Jl. Sisingamangaraja");
        assertThat(place.notes()).isEqualTo("Enak");
        assertThat(place.priceTier()).isEqualTo(PriceTier.HEMAT);
        assertThat(place.updatedAt()).isEqualTo(NOW.plusHours(5));
    }

    @Test
    void reconstitutePreservesStoredPhotoWhenApplyDraftDoesNotClearOrReplace() {
        Place place = Place.reconstitute(
                2, 1, "Kopi Senja", PlaceCategory.KAFE, "Dago", null, 40_000L,
                "Es Kopi", "Ramai", PlaceStatus.VISITED, 5, true, "/uploads/old.png",
                TODAY.minusDays(1), NOW.minusDays(1), NOW.minusDays(1)
        );
        place.applyDraft(new PlaceDraft(
                "Kopi Senja", PlaceCategory.KAFE, "Dago", null, 45_000L,
                "Es Kopi", "Tenang", PlaceStatus.VISITED, 5, false, TODAY.minusDays(1), null, false
        ), TODAY, NOW);

        assertThat(place.photoPath()).isEqualTo("/uploads/old.png");
        assertThat(place.avgPrice()).isEqualTo(45_000L);
    }

    @Test
    void rejectsInvalidDraftAndPlaceFields() {
        assertThatThrownBy(() -> Place.create(1, null, TODAY, NOW))
                .isInstanceOf(ValidationException.class);
        Place existing = Place.create(1, new PlaceDraft("Nama", PlaceCategory.WARUNG, null, null,
                null, null, "", PlaceStatus.WISHLIST, null, false, null, null, false), TODAY, NOW);
        assertThatThrownBy(() -> existing.applyDraft(null, TODAY, NOW))
                .isInstanceOf(ValidationException.class);

        assertThatThrownBy(() -> Place.create(1, new PlaceDraft(null, PlaceCategory.WARUNG, null, null,
                null, null, "", PlaceStatus.WISHLIST, null, false, null, null, false), TODAY, NOW))
                .isInstanceOf(ValidationException.class);
        assertThatThrownBy(() -> Place.create(1, new PlaceDraft("   ", PlaceCategory.WARUNG, null, null,
                null, null, "", PlaceStatus.WISHLIST, null, false, null, null, false), TODAY, NOW))
                .isInstanceOf(ValidationException.class);
        assertThatThrownBy(() -> Place.create(1, new PlaceDraft("x".repeat(101), PlaceCategory.WARUNG, null, null,
                null, null, "", PlaceStatus.WISHLIST, null, false, null, null, false), TODAY, NOW))
                .isInstanceOf(ValidationException.class);
        assertThatThrownBy(() -> Place.create(1, new PlaceDraft("Nama", null, null, null,
                null, null, "", PlaceStatus.WISHLIST, null, false, null, null, false), TODAY, NOW))
                .isInstanceOf(ValidationException.class);
        assertThatThrownBy(() -> Place.create(1, new PlaceDraft("Nama", PlaceCategory.WARUNG, "x".repeat(101), null,
                null, null, "", PlaceStatus.WISHLIST, null, false, null, null, false), TODAY, NOW))
                .isInstanceOf(ValidationException.class);
        assertThatThrownBy(() -> Place.create(1, new PlaceDraft("Nama", PlaceCategory.WARUNG, null, null,
                0L, null, "", PlaceStatus.WISHLIST, null, false, null, null, false), TODAY, NOW))
                .isInstanceOf(ValidationException.class);
        assertThatThrownBy(() -> Place.create(1, new PlaceDraft("Nama", PlaceCategory.WARUNG, null, null,
                Place.MAX_AVG_PRICE + 1, null, "", PlaceStatus.WISHLIST, null, false, null, null, false), TODAY, NOW))
                .isInstanceOf(ValidationException.class);
        assertThatThrownBy(() -> Place.create(1, new PlaceDraft("Nama", PlaceCategory.WARUNG, null, null,
                null, null, "x".repeat(1001), PlaceStatus.WISHLIST, null, false, null, null, false), TODAY, NOW))
                .isInstanceOf(ValidationException.class);
        assertThatThrownBy(() -> Place.create(1, new PlaceDraft("Nama", PlaceCategory.WARUNG, null, null,
                null, null, "", null, null, false, null, null, false), TODAY, NOW))
                .isInstanceOf(ValidationException.class);
        assertThatThrownBy(() -> Place.create(1, new PlaceDraft("Nama", PlaceCategory.WARUNG, null, null,
                null, null, "", PlaceStatus.VISITED, null, false, TODAY, null, false), TODAY, NOW))
                .isInstanceOf(ValidationException.class);
        assertThatThrownBy(() -> Place.create(1, new PlaceDraft("Nama", PlaceCategory.WARUNG, null, null,
                null, null, "", PlaceStatus.VISITED, 0, false, TODAY, null, false), TODAY, NOW))
                .isInstanceOf(ValidationException.class);
        assertThatThrownBy(() -> Place.create(1, new PlaceDraft("Nama", PlaceCategory.WARUNG, null, null,
                null, null, "", PlaceStatus.VISITED, 6, false, TODAY, null, false), TODAY, NOW))
                .isInstanceOf(ValidationException.class);
        assertThatThrownBy(() -> Place.create(1, new PlaceDraft("Nama", PlaceCategory.WARUNG, null, null,
                null, null, "", PlaceStatus.VISITED, 5, false, TODAY.plusDays(1), null, false), TODAY, NOW))
                .isInstanceOf(ValidationException.class);
    }
}
