package org.delcom.ifs25053proyekpbo2026springboot.usecase;

import org.delcom.ifs25053proyekpbo2026springboot.adapter.repository.PlaceRepository;
import org.delcom.ifs25053proyekpbo2026springboot.adapter.repository.RecommendationRepository;
import org.delcom.ifs25053proyekpbo2026springboot.domain.entity.Occasion;
import org.delcom.ifs25053proyekpbo2026springboot.domain.entity.Place;
import org.delcom.ifs25053proyekpbo2026springboot.domain.entity.PlaceCategory;
import org.delcom.ifs25053proyekpbo2026springboot.domain.entity.PlaceStatus;
import org.delcom.ifs25053proyekpbo2026springboot.domain.entity.RecommendationMode;
import org.delcom.ifs25053proyekpbo2026springboot.domain.entity.RecommendationSource;
import org.delcom.ifs25053proyekpbo2026springboot.domain.exception.AiUnavailableException;
import org.delcom.ifs25053proyekpbo2026springboot.domain.exception.QuotaExceededException;
import org.delcom.ifs25053proyekpbo2026springboot.domain.exception.ValidationException;
import org.delcom.ifs25053proyekpbo2026springboot.domain.model.PlaceDraft;
import org.delcom.ifs25053proyekpbo2026springboot.domain.model.RecommendationItem;
import org.delcom.ifs25053proyekpbo2026springboot.domain.model.RecommendationRequest;
import org.delcom.ifs25053proyekpbo2026springboot.domain.model.RecommendationResult;
import org.delcom.ifs25053proyekpbo2026springboot.domain.port.IRecommendationEngine;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.time.Clock;
import java.time.Instant;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class RecommendationUseCaseTest {

    private static final Clock CLOCK = Clock.fixed(Instant.parse("2026-12-08T05:00:00Z"), ZoneId.of("Asia/Jakarta"));
    private static final LocalDate TODAY = LocalDate.of(2026, 12, 8);
    private static final LocalDateTime NOW = LocalDateTime.of(2026, 12, 8, 12, 0);

    private PlaceRepository places;
    private RecommendationRepository recos;
    private IRecommendationEngine aiEngine;
    private IRecommendationEngine fallbackEngine;
    private RecommendationUseCase useCase;

    @BeforeEach
    void setUp() {
        places = new PlaceRepository();
        recos = new RecommendationRepository();
        aiEngine = ctx -> List.of(new RecommendationItem(
                ctx.candidates().isEmpty() ? null : ctx.candidates().getFirst().id(),
                "Saran AI",
                "Alasan AI",
                "soto"
        ));
        fallbackEngine = ctx -> List.of(new RecommendationItem(null, "Saran Lokal", "Alasan Lokal", "bakso"));
        useCase = new RecommendationUseCase(places, recos, aiEngine, fallbackEngine,
                ctx -> "PREVIEW:" + ctx.mode() + ":" + ctx.candidates().size(), CLOCK, 2);
    }

    @Test
    void emptyCollectionExploreFallbackQuotaAndHistoryWork() {
        RecommendationRequest fromCollection = new RecommendationRequest(
                RecommendationMode.FROM_COLLECTION, Occasion.MAKAN_SIANG, 30_000L, "Balige", "pedas");
        RecommendationResult empty = useCase.generate(1, fromCollection);
        assertThat(empty.items()).isEmpty();
        assertThat(empty.source()).isEqualTo(RecommendationSource.RULE_BASED);

        // Mode EXPLORE pada koleksi kosong tetap menghasilkan rekomendasi tanpa error
        RecommendationResult emptyExplore = useCase.generate(99, new RecommendationRequest(
                RecommendationMode.EXPLORE, Occasion.MAKAN_SIANG, 30_000L, "Balige", null));
        assertThat(emptyExplore.source()).isEqualTo(RecommendationSource.AI);

        // Tambah data beragam untuk menguji TasteProfile (termasuk tanpa pengeluaran) & candidate scoring
        Place p1 = places.save(Place.create(1, new PlaceDraft("Warung Enak", PlaceCategory.WARUNG, "Balige",
                null, 20_000L, "Ayam", "", PlaceStatus.VISITED, 5, true, TODAY, null, false), TODAY, NOW));
        places.save(Place.create(1, new PlaceDraft("Fast Food Mahal", PlaceCategory.FAST_FOOD, "Medan",
                null, 90_000L, null, "", PlaceStatus.VISITED, 2, false, TODAY, null, false), TODAY, NOW));
        places.save(Place.create(1, new PlaceDraft("Kafe Wishlist", PlaceCategory.KAFE, null,
                null, null, null, "", PlaceStatus.WISHLIST, null, false, null, null, false), TODAY, NOW));
        places.save(Place.reconstitute(0, 1, "Legacy Visited", PlaceCategory.WARUNG, "Balige",
                null, null, null, "", PlaceStatus.VISITED, null, false, null, TODAY, NOW, NOW));
        places.save(Place.create(2, new PlaceDraft("Tanpa Harga", PlaceCategory.WARUNG, null,
                null, null, null, "", PlaceStatus.VISITED, 4, false, TODAY, null, false), TODAY, NOW));
        assertThat(useCase.generate(2, fromCollection).source()).isEqualTo(RecommendationSource.AI);

        RecommendationResult aiRes = useCase.generate(1, fromCollection);
        assertThat(aiRes.source()).isEqualTo(RecommendationSource.AI);
        assertThat(aiRes.remainingQuota()).isEqualTo(1);
        assertThat(aiRes.items().getFirst().placeId()).isEqualTo(p1.id());

        // Strict AI pakai sisa kuota terakhir
        RecommendationResult strictRes = useCase.generateStrictAi(1, new RecommendationRequest(
                RecommendationMode.EXPLORE, Occasion.NGEMIL, null, "   ", null));
        assertThat(strictRes.remainingQuota()).isZero();
        assertThat(useCase.getRemainingQuota(1)).isZero();

        // Kuota habis -> generate otomatis fallback, generateStrictAi lempar QuotaExceededException
        RecommendationResult quotaFallback = useCase.generate(1, fromCollection);
        assertThat(quotaFallback.source()).isEqualTo(RecommendationSource.RULE_BASED);
        assertThat(quotaFallback.notice()).contains("habis");
        assertThatThrownBy(() -> useCase.generateStrictAi(1, fromCollection))
                .isInstanceOf(QuotaExceededException.class);

        // Preview & History (termasuk maxBudget == null & area == null pada user dengan >= 2 tempat)
        assertThat(useCase.previewAiPayload(1, fromCollection)).isEqualTo("PREVIEW:FROM_COLLECTION:4");
        assertThat(useCase.previewAiPayload(1, new RecommendationRequest(
                RecommendationMode.FROM_COLLECTION, Occasion.BEBAS, null, null, null))).isEqualTo("PREVIEW:FROM_COLLECTION:4");
        assertThat(useCase.previewAiPayload(1, new RecommendationRequest(
                RecommendationMode.EXPLORE, Occasion.BEBAS, null, null, null))).isEqualTo("PREVIEW:EXPLORE:0");
        assertThat(useCase.getHistory(1, 2)).hasSize(2);
    }

    @Test
    void fallsBackWhenAiUnavailableAndValidatesRequests() {
        places.save(Place.create(1, new PlaceDraft("Soto", PlaceCategory.WARUNG, "Balige",
                null, 20_000L, null, "", PlaceStatus.VISITED, 4, false, TODAY, null, false), TODAY, NOW));

        RecommendationUseCase failingAi = new RecommendationUseCase(
                places, recos,
                ctx -> { throw new AiUnavailableException("timeout"); },
                fallbackEngine,
                ctx -> "ok",
                CLOCK,
                -1
        );
        assertThat(failingAi.getRemainingQuota(1)).isZero();

        RecommendationUseCase throwingAi = new RecommendationUseCase(
                places, recos,
                ctx -> { throw new AiUnavailableException("timeout"); },
                fallbackEngine,
                ctx -> "ok",
                CLOCK,
                5
        );
        RecommendationResult res = throwingAi.generate(1, new RecommendationRequest(
                RecommendationMode.FROM_COLLECTION, Occasion.SARAPAN, null, null, "  "));
        assertThat(res.source()).isEqualTo(RecommendationSource.RULE_BASED);
        assertThat(res.notice()).contains("timeout");

        assertThatThrownBy(() -> throwingAi.generate(1, null)).isInstanceOf(ValidationException.class);
        assertThatThrownBy(() -> throwingAi.generate(1, new RecommendationRequest(null, Occasion.BEBAS, null, null, null)))
                .isInstanceOf(ValidationException.class);
        assertThatThrownBy(() -> throwingAi.generate(1, new RecommendationRequest(RecommendationMode.EXPLORE, null, null, null, null)))
                .isInstanceOf(ValidationException.class);
        assertThatThrownBy(() -> throwingAi.generate(1, new RecommendationRequest(RecommendationMode.EXPLORE, Occasion.BEBAS, 0L, null, null)))
                .isInstanceOf(ValidationException.class);
        assertThatThrownBy(() -> throwingAi.generate(1, new RecommendationRequest(RecommendationMode.EXPLORE, Occasion.BEBAS, 10_000L, null, "a".repeat(201))))
                .isInstanceOf(ValidationException.class);
    }
}
