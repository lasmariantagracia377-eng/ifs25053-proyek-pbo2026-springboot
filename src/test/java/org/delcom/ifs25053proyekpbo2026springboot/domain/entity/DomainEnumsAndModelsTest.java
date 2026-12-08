package org.delcom.ifs25053proyekpbo2026springboot.domain.entity;

import org.delcom.ifs25053proyekpbo2026springboot.domain.model.PlaceDraft;
import org.delcom.ifs25053proyekpbo2026springboot.domain.model.PlaceFilter;
import org.junit.jupiter.api.Test;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

class DomainEnumsAndModelsTest {

    @Test
    void enumsExposeLabelsAndMetadata() {
        for (Role role : Role.values()) {
            assertThat(role.label()).isNotBlank();
        }
        for (PlaceCategory category : PlaceCategory.values()) {
            assertThat(category.label()).isNotBlank();
        }
        for (PlaceStatus status : PlaceStatus.values()) {
            assertThat(status.label()).isNotBlank();
        }
        for (RecommendationMode mode : RecommendationMode.values()) {
            assertThat(mode.label()).isNotBlank();
        }
        for (RecommendationSource source : RecommendationSource.values()) {
            assertThat(source.label()).isNotBlank();
        }
        for (Occasion occasion : Occasion.values()) {
            assertThat(occasion.label()).isNotBlank();
            assertThat(occasion.preferredCategories()).isNotEmpty();
        }
    }

    @Test
    void priceTierClassifiesPricesCorrectly() {
        assertThat(PriceTier.of(null)).isEqualTo(PriceTier.UNKNOWN);
        assertThat(PriceTier.of(15_000L)).isEqualTo(PriceTier.HEMAT);
        assertThat(PriceTier.of(25_000L)).isEqualTo(PriceTier.HEMAT);
        assertThat(PriceTier.of(50_000L)).isEqualTo(PriceTier.MENENGAH);
        assertThat(PriceTier.of(75_000L)).isEqualTo(PriceTier.MENENGAH);
        assertThat(PriceTier.of(120_000L)).isEqualTo(PriceTier.PREMIUM);
        assertThat(PriceTier.HEMAT.label()).contains("25.000");
    }

    @Test
    void sortOptionsSortWithNullsLast() {
        LocalDate today = LocalDate.of(2026, 12, 8);
        LocalDateTime t1 = LocalDateTime.of(2026, 12, 8, 10, 0);
        LocalDateTime t2 = LocalDateTime.of(2026, 12, 8, 12, 0);

        Place p1 = Place.create(1, new PlaceDraft("Bakso A", PlaceCategory.WARUNG, null, null,
                20_000L, null, "", PlaceStatus.VISITED, 4, false, today, null, false), today, t1).withId(1);
        Place p2 = Place.create(1, new PlaceDraft("Ayam B", PlaceCategory.RESTORAN, null, null,
                null, null, "", PlaceStatus.WISHLIST, null, true, null, null, false), today, t2).withId(2);

        List<Place> newest = List.of(p1, p2).stream().sorted(SortOption.NEWEST.comparator()).toList();
        assertThat(newest).containsExactly(p2, p1);

        List<Place> oldest = List.of(p2, p1).stream().sorted(SortOption.OLDEST.comparator()).toList();
        assertThat(oldest).containsExactly(p1, p2);

        List<Place> byName = List.of(p1, p2).stream().sorted(SortOption.NAME_ASC.comparator()).toList();
        assertThat(byName).containsExactly(p2, p1);

        List<Place> byRating = List.of(p2, p1).stream().sorted(SortOption.RATING_DESC.comparator()).toList();
        assertThat(byRating).containsExactly(p1, p2);

        List<Place> byPriceAsc = List.of(p2, p1).stream().sorted(SortOption.PRICE_ASC.comparator()).toList();
        assertThat(byPriceAsc).containsExactly(p1, p2);

        List<Place> byPriceDesc = List.of(p2, p1).stream().sorted(SortOption.PRICE_DESC.comparator()).toList();
        assertThat(byPriceDesc).containsExactly(p1, p2);

        List<Place> byFav = List.of(p1, p2).stream().sorted(SortOption.FAVORITE_FIRST.comparator()).toList();
        assertThat(byFav).containsExactly(p2, p1);
        assertThat(SortOption.NEWEST.label()).isEqualTo("Terbaru");
        assertThat(PlaceFilter.empty().favoriteOnly()).isFalse();

        var catStat = new org.delcom.ifs25053proyekpbo2026springboot.domain.model.CategoryStat(PlaceCategory.WARUNG, 1);
        var stats = new org.delcom.ifs25053proyekpbo2026springboot.domain.model.PlaceStats(1, 1, 0, 0, 4.0, 20_000L, PlaceCategory.WARUNG, List.of(catStat));
        var summary = new org.delcom.ifs25053proyekpbo2026springboot.domain.model.UserSummary(new User(1, "rani", "hash", "Rani", Role.USER, null), 1);
        var req = new org.delcom.ifs25053proyekpbo2026springboot.domain.model.RecommendationRequest(RecommendationMode.FROM_COLLECTION, Occasion.SARAPAN, 30_000L, "Balige", "cepat");
        var taste = new org.delcom.ifs25053proyekpbo2026springboot.domain.model.TasteProfile(1, List.of(PlaceCategory.WARUNG), 20_000L, 4.0, List.of("Bakso A"), List.of());
        var ctx = new org.delcom.ifs25053proyekpbo2026springboot.domain.model.RecommendationContext(RecommendationMode.FROM_COLLECTION, req, List.of(p1), taste, 3);
        var item = new org.delcom.ifs25053proyekpbo2026springboot.domain.model.RecommendationItem(1, "Bakso A", "Enak", null);
        var result = new org.delcom.ifs25053proyekpbo2026springboot.domain.model.RecommendationResult("gen", RecommendationSource.AI, List.of(item), 9, null);

        assertThat(stats.total()).isEqualTo(1);
        assertThat(summary.placeCount()).isEqualTo(1);
        assertThat(ctx.maxResults()).isEqualTo(3);
        assertThat(result.items()).hasSize(1);
    }
}
