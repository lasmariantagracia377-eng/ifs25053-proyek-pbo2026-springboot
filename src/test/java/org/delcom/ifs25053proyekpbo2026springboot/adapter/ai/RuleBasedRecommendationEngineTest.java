package org.delcom.ifs25053proyekpbo2026springboot.adapter.ai;

import org.delcom.ifs25053proyekpbo2026springboot.domain.entity.Occasion;
import org.delcom.ifs25053proyekpbo2026springboot.domain.entity.Place;
import org.delcom.ifs25053proyekpbo2026springboot.domain.entity.PlaceCategory;
import org.delcom.ifs25053proyekpbo2026springboot.domain.entity.PlaceStatus;
import org.delcom.ifs25053proyekpbo2026springboot.domain.entity.RecommendationMode;
import org.delcom.ifs25053proyekpbo2026springboot.domain.model.PlaceDraft;
import org.delcom.ifs25053proyekpbo2026springboot.domain.model.RecommendationContext;
import org.delcom.ifs25053proyekpbo2026springboot.domain.model.RecommendationItem;
import org.delcom.ifs25053proyekpbo2026springboot.domain.model.RecommendationRequest;
import org.delcom.ifs25053proyekpbo2026springboot.domain.model.TasteProfile;
import org.junit.jupiter.api.Test;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

class RuleBasedRecommendationEngineTest {

    private final RuleBasedRecommendationEngine engine = new RuleBasedRecommendationEngine();

    @Test
    void recommendsFromCollectionWithTransparentScoring() {
        LocalDate today = LocalDate.of(2026, 12, 8);
        LocalDateTime now = LocalDateTime.of(2026, 12, 8, 12, 0);

        Place best = Place.create(1, new PlaceDraft("Warung Top", PlaceCategory.WARUNG, "Balige",
                null, 20_000L, "Nila Bakar", "", PlaceStatus.VISITED, 5, true, today, null, false), today, now).withId(1);
        Place wishlist = Place.create(1, new PlaceDraft("Kopi Santai", PlaceCategory.KAFE, "Medan",
                null, 40_000L, null, "", PlaceStatus.WISHLIST, null, false, null, null, false), today, now).withId(2);
        Place mediocre = Place.create(1, new PlaceDraft("Cepat Saji", PlaceCategory.FAST_FOOD, null,
                null, null, null, "", PlaceStatus.VISITED, 3, false, today, null, false), today, now).withId(3);
        Place bad = Place.create(1, new PlaceDraft("Mahal Kurang", PlaceCategory.DESSERT, "Balige",
                null, 100_000L, null, "", PlaceStatus.VISITED, 1, false, today, null, false), today, now).withId(4);
        Place legacy = Place.reconstitute(5, 1, "Legacy", PlaceCategory.WARUNG, null, null, null, null,
                "", PlaceStatus.VISITED, null, false, null, today, now, now);

        TasteProfile profile = new TasteProfile(4, List.of(PlaceCategory.WARUNG), 40_000L, 3.0, List.of("Warung Top"), List.of());
        RecommendationContext ctx = new RecommendationContext(
                RecommendationMode.FROM_COLLECTION,
                new RecommendationRequest(RecommendationMode.FROM_COLLECTION, Occasion.MAKAN_SIANG, 30_000L, "Balige", null),
                List.of(bad, legacy, mediocre, wishlist, best),
                profile,
                5
        );

        List<RecommendationItem> items = engine.recommend(ctx);
        assertThat(items).hasSize(5);
        assertThat(items.getFirst().placeId()).isEqualTo(1);
        assertThat(items.getFirst().reason()).contains("Nila Bakar").contains("favoritmu");

        // Tanpa batas anggaran dan tanpa filter area
        RecommendationContext noBudgetNoArea = new RecommendationContext(
                RecommendationMode.FROM_COLLECTION,
                new RecommendationRequest(RecommendationMode.FROM_COLLECTION, Occasion.BEBAS, null, null, null),
                List.of(best, wishlist),
                profile,
                2
        );
        assertThat(engine.recommend(noBudgetNoArea)).hasSize(2);
    }

    @Test
    void recommendsExploreIdeasAndRespectsBudgetAreaAndLowRatedCategories() {
        TasteProfile profile = new TasteProfile(2, List.of(PlaceCategory.KAKI_LIMA, PlaceCategory.KAFE),
                20_000L, 4.0, List.of(), List.of(PlaceCategory.DESSERT, PlaceCategory.MINUMAN));

        RecommendationContext ctxLimited = new RecommendationContext(
                RecommendationMode.EXPLORE,
                new RecommendationRequest(RecommendationMode.EXPLORE, Occasion.NONGKRONG, 25_000L, "Balige", null),
                List.of(),
                profile,
                3
        );
        List<RecommendationItem> limited = engine.recommend(ctxLimited);
        assertThat(limited).hasSize(3);
        assertThat(limited).allMatch(i -> i.placeId() == null && i.searchQuery().contains("Balige"));

        // Exhaust all categories including low-rated edge
        RecommendationContext ctxAll = new RecommendationContext(
                RecommendationMode.EXPLORE,
                new RecommendationRequest(RecommendationMode.EXPLORE, Occasion.BEBAS, null, null, null),
                List.of(),
                new TasteProfile(0, List.of(), null, 0, List.of(), List.of(PlaceCategory.DESSERT)),
                50
        );
        assertThat(engine.recommend(ctxAll)).hasSize(16);
    }
}
