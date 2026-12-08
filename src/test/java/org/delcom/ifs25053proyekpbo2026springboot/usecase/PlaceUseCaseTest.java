package org.delcom.ifs25053proyekpbo2026springboot.usecase;

import org.delcom.ifs25053proyekpbo2026springboot.adapter.repository.PlaceRepository;
import org.delcom.ifs25053proyekpbo2026springboot.adapter.repository.UserRepository;
import org.delcom.ifs25053proyekpbo2026springboot.domain.entity.Place;
import org.delcom.ifs25053proyekpbo2026springboot.domain.entity.PlaceCategory;
import org.delcom.ifs25053proyekpbo2026springboot.domain.entity.PlaceStatus;
import org.delcom.ifs25053proyekpbo2026springboot.domain.entity.PriceTier;
import org.delcom.ifs25053proyekpbo2026springboot.domain.entity.Role;
import org.delcom.ifs25053proyekpbo2026springboot.domain.entity.SortOption;
import org.delcom.ifs25053proyekpbo2026springboot.domain.entity.User;
import org.delcom.ifs25053proyekpbo2026springboot.domain.exception.EntityNotFoundException;
import org.delcom.ifs25053proyekpbo2026springboot.domain.exception.ForbiddenException;
import org.delcom.ifs25053proyekpbo2026springboot.domain.exception.ValidationException;
import org.delcom.ifs25053proyekpbo2026springboot.domain.model.PlaceDraft;
import org.delcom.ifs25053proyekpbo2026springboot.domain.model.PlaceFilter;
import org.delcom.ifs25053proyekpbo2026springboot.domain.model.PlaceStats;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.time.Clock;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneId;
import java.util.ArrayList;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class PlaceUseCaseTest {

    private static final Clock FIXED_CLOCK = Clock.fixed(Instant.parse("2026-12-08T05:00:00Z"), ZoneId.of("Asia/Jakarta"));
    private static final LocalDate TODAY = LocalDate.of(2026, 12, 8);

    private PlaceRepository places;
    private UserRepository users;
    private List<String> deletedPhotos;
    private PlaceUseCase useCase;
    private User rani;
    private User budi;
    private User admin;

    @BeforeEach
    void setUp() {
        places = new PlaceRepository();
        users = new UserRepository();
        deletedPhotos = new ArrayList<>();
        useCase = new PlaceUseCase(places, users, FIXED_CLOCK, deletedPhotos::add);
        rani = users.save(new User(0, "rani", "hash", "Rani", Role.USER, null));
        budi = users.save(new User(0, "budi", "hash", "Budi", Role.USER, null));
        admin = users.save(new User(0, "admin", "hash", "Admin", Role.ADMIN, null));
    }

    @Test
    void crudFilterStatsAndPhotoCleanupWork() {
        PlaceStats emptyStats = useCase.getStats(rani.id());
        assertThat(emptyStats.total()).isZero();
        assertThat(emptyStats.avgPrice()).isNull();
        assertThat(emptyStats.topCategory()).isNull();

        Place p1 = useCase.create(rani.id(), new PlaceDraft("Sate Padang", PlaceCategory.WARUNG, "Balige",
                null, 25_000L, "Sate Lidah", "Kuah kental", PlaceStatus.VISITED, 5, true, TODAY, "/uploads/p1.jpg", false));
        Place p2 = useCase.create(rani.id(), new PlaceDraft("Kopi Toba", PlaceCategory.KAFE, "Laguboti",
                null, null, null, "Ingin santai", PlaceStatus.WISHLIST, null, false, null, null, false));

        assertThat(useCase.getById(rani.id(), p1.id()).name()).isEqualTo("Sate Padang");

        // Update dengan foto baru -> foto lama terhapus
        useCase.update(rani.id(), p1.id(), new PlaceDraft("Sate Padang Baru", PlaceCategory.WARUNG, "Balige",
                null, 30_000L, "Sate Lidah", "Mantap", PlaceStatus.VISITED, 5, true, TODAY, "/uploads/p1b.jpg", false));
        assertThat(deletedPhotos).containsExactly("/uploads/p1.jpg");

        // Update tanpa mengganti foto -> tidak menghapus foto
        useCase.update(rani.id(), p1.id(), new PlaceDraft("Sate Padang Baru", PlaceCategory.WARUNG, "Balige",
                null, 30_000L, "Sate Lidah", "Mantap", PlaceStatus.VISITED, 5, true, TODAY, "/uploads/p1b.jpg", false));
        assertThat(deletedPhotos).hasSize(1);

        Place marked = useCase.markVisited(rani.id(), p2.id(), 4, TODAY);
        assertThat(marked.status()).isEqualTo(PlaceStatus.VISITED);
        Place toggled = useCase.toggleFavorite(rani.id(), p2.id());
        assertThat(toggled.favorite()).isTrue();

        assertThat(useCase.listFiltered(rani.id(), null, null, 0, 12)).hasSize(2);
        assertThat(useCase.countFiltered(rani.id(), null)).isEqualTo(2);
        assertThat(useCase.listFiltered(rani.id(), new PlaceFilter("   ", PlaceStatus.VISITED, PlaceCategory.WARUNG,
                PriceTier.MENENGAH, 5, true), SortOption.NAME_ASC, 0, 12)).hasSize(1);
        assertThat(useCase.countFiltered(rani.id(), new PlaceFilter("laguboti", null, null, null, null, false))).isEqualTo(1);
        assertThat(useCase.countFiltered(rani.id(), new PlaceFilter("lidah", null, null, null, null, false))).isEqualTo(1);
        assertThat(useCase.countFiltered(rani.id(), new PlaceFilter("santai", null, null, null, null, false))).isEqualTo(1);
        assertThat(useCase.countFiltered(rani.id(), new PlaceFilter("tidakada", null, null, null, null, false))).isZero();
        assertThat(useCase.countFiltered(rani.id(), new PlaceFilter(null, PlaceStatus.WISHLIST, null, null, null, false))).isZero();
        assertThat(useCase.countFiltered(rani.id(), new PlaceFilter(null, null, PlaceCategory.BAKERY, null, null, false))).isZero();
        assertThat(useCase.countFiltered(rani.id(), new PlaceFilter(null, null, null, PriceTier.PREMIUM, null, false))).isZero();
        assertThat(useCase.countFiltered(rani.id(), new PlaceFilter(null, null, null, null, 5, false))).isEqualTo(1);
        assertThat(useCase.countFiltered(rani.id(), new PlaceFilter(null, null, null, null, null, true))).isEqualTo(2);

        // Skenario filter rating & favoriteOnly ketika ada WISHLIST non-favorit dan update tanpa foto lama
        Place p3 = useCase.create(rani.id(), new PlaceDraft("Roti Bakar", PlaceCategory.BAKERY, null,
                null, 15_000L, null, "", PlaceStatus.WISHLIST, null, false, null, null, false));
        useCase.update(rani.id(), p3.id(), new PlaceDraft("Roti Bakar", PlaceCategory.BAKERY, null,
                null, 15_000L, null, "", PlaceStatus.WISHLIST, null, false, null, null, false));
        assertThat(useCase.countFiltered(rani.id(), new PlaceFilter(null, null, null, null, 3, false))).isEqualTo(2);
        assertThat(useCase.countFiltered(rani.id(), new PlaceFilter(null, null, null, null, null, true))).isEqualTo(2);
        assertThat(useCase.countFiltered(rani.id(), new PlaceFilter("sate", null, null, null, null, false))).isEqualTo(1);

        PlaceStats stats = useCase.getStats(rani.id());
        assertThat(stats.total()).isEqualTo(3);
        assertThat(stats.visited()).isEqualTo(2);
        assertThat(stats.wishlist()).isEqualTo(1);
        assertThat(stats.favorites()).isEqualTo(2);
        assertThat(stats.avgRating()).isEqualTo(4.5);
        assertThat(stats.avgPrice()).isEqualTo(22_500L);
        assertThat(stats.topCategory()).isEqualTo(PlaceCategory.BAKERY);

        useCase.delete(rani.id(), p1.id());
        assertThat(deletedPhotos).containsExactly("/uploads/p1.jpg", "/uploads/p1b.jpg");
        useCase.delete(rani.id(), p3.id());
        assertThat(deletedPhotos).hasSize(2);
    }

    @Test
    void enforcesMaxLimitOwnershipAndAdminReadOnlyAccess() {
        for (int i = 0; i < PlaceUseCase.MAX_PLACES_PER_USER; i++) {
            useCase.create(rani.id(), new PlaceDraft("Tempat " + i, PlaceCategory.WARUNG, null, null,
                    null, null, "", PlaceStatus.WISHLIST, null, false, null, null, false));
        }
        assertThatThrownBy(() -> useCase.create(rani.id(), new PlaceDraft("Lebih", PlaceCategory.WARUNG, null, null,
                null, null, "", PlaceStatus.WISHLIST, null, false, null, null, false)))
                .isInstanceOf(ValidationException.class)
                .hasMessageContaining("500");

        Place owned = places.findByUserId(rani.id()).getFirst();
        assertThatThrownBy(() -> useCase.getById(budi.id(), owned.id()))
                .isInstanceOf(ForbiddenException.class);
        assertThatThrownBy(() -> useCase.getById(rani.id(), 99999))
                .isInstanceOf(EntityNotFoundException.class);

        assertThat(useCase.listPlacesByUserForAdmin(admin.id(), rani.id(), null, SortOption.NEWEST))
                .hasSize(PlaceUseCase.MAX_PLACES_PER_USER);
        assertThat(useCase.getPlaceForAdmin(admin.id(), owned.id()).id()).isEqualTo(owned.id());

        assertThatThrownBy(() -> useCase.listPlacesByUserForAdmin(budi.id(), rani.id(), null, null))
                .isInstanceOf(ForbiddenException.class);
        assertThatThrownBy(() -> useCase.listPlacesByUserForAdmin(999, rani.id(), null, null))
                .isInstanceOf(ForbiddenException.class);
        assertThatThrownBy(() -> useCase.listPlacesByUserForAdmin(admin.id(), 999, null, null))
                .isInstanceOf(EntityNotFoundException.class);
        assertThatThrownBy(() -> useCase.getPlaceForAdmin(admin.id(), 99999))
                .isInstanceOf(EntityNotFoundException.class);
    }
}
