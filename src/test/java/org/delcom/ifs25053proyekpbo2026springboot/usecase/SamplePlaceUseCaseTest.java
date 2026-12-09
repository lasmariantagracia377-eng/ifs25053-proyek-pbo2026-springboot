package org.delcom.ifs25053proyekpbo2026springboot.usecase;

import org.delcom.ifs25053proyekpbo2026springboot.adapter.ai.RuleBasedSamplePlaceGenerator;
import org.delcom.ifs25053proyekpbo2026springboot.adapter.repository.PlaceRepository;
import org.delcom.ifs25053proyekpbo2026springboot.adapter.repository.UserRepository;
import org.delcom.ifs25053proyekpbo2026springboot.domain.entity.PlaceCategory;
import org.delcom.ifs25053proyekpbo2026springboot.domain.entity.PlaceStatus;
import org.delcom.ifs25053proyekpbo2026springboot.domain.entity.RecommendationSource;
import org.delcom.ifs25053proyekpbo2026springboot.domain.entity.Role;
import org.delcom.ifs25053proyekpbo2026springboot.domain.entity.User;
import org.delcom.ifs25053proyekpbo2026springboot.domain.exception.AiUnavailableException;
import org.delcom.ifs25053proyekpbo2026springboot.domain.model.PlaceDraft;
import org.delcom.ifs25053proyekpbo2026springboot.domain.model.SampleGenerationResult;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.time.Clock;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneId;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

class SamplePlaceUseCaseTest {

    private static final Clock CLOCK = Clock.fixed(Instant.parse("2026-12-09T03:00:00Z"), ZoneId.of("Asia/Jakarta"));

    private PlaceUseCase placeUseCase;
    private int userId;

    @BeforeEach
    void setUp() {
        UserRepository users = new UserRepository();
        PlaceRepository places = new PlaceRepository();
        userId = users.save(new User(0, "rani", "hash", "Rani", Role.USER, null)).id();
        placeUseCase = new PlaceUseCase(places, users, CLOCK, path -> {});
    }

    @Test
    void createsSamplePlacesUsingAiWhenAvailable() {
        SamplePlaceUseCase useCase = new SamplePlaceUseCase(
                placeUseCase,
                count -> List.of(
                        new PlaceDraft("Soto Betawi", PlaceCategory.WARUNG, "Menteng", null, 35_000L,
                                "Soto Daging", "", PlaceStatus.VISITED, 5, true, LocalDate.of(2026, 12, 9), null, false),
                        new PlaceDraft("Kopi Kenangan", PlaceCategory.KAFE, "SCBD", null, 30_000L,
                                "Kopi Mantan", "", PlaceStatus.WISHLIST, null, false, null, null, false)
                ),
                new RuleBasedSamplePlaceGenerator(CLOCK)
        );

        SampleGenerationResult result = useCase.generateSamples(userId);
        assertThat(result.source()).isEqualTo(RecommendationSource.AI);
        assertThat(result.created()).hasSize(2);
        assertThat(result.notice()).contains("2 tempat makan contoh dengan AI");
        assertThat(placeUseCase.getStats(userId).total()).isEqualTo(2);
    }

    @Test
    void fallsBackToLocalTemplatesWhenAiUnavailable() {
        SamplePlaceUseCase useCase = new SamplePlaceUseCase(
                placeUseCase,
                count -> {
                    throw new AiUnavailableException("offline");
                },
                new RuleBasedSamplePlaceGenerator(CLOCK)
        );

        SampleGenerationResult result = useCase.generateSamples(userId);
        assertThat(result.source()).isEqualTo(RecommendationSource.RULE_BASED);
        assertThat(result.created()).hasSize(4);
        assertThat(result.notice()).contains("template lokal");
        assertThat(placeUseCase.getStats(userId).total()).isEqualTo(4);
    }
}
