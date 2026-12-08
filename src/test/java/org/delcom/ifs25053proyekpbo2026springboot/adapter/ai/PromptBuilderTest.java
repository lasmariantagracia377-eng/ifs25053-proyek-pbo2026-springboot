package org.delcom.ifs25053proyekpbo2026springboot.adapter.ai;

import org.delcom.ifs25053proyekpbo2026springboot.domain.entity.Occasion;
import org.delcom.ifs25053proyekpbo2026springboot.domain.entity.Place;
import org.delcom.ifs25053proyekpbo2026springboot.domain.entity.PlaceCategory;
import org.delcom.ifs25053proyekpbo2026springboot.domain.entity.PlaceStatus;
import org.delcom.ifs25053proyekpbo2026springboot.domain.entity.RecommendationMode;
import org.delcom.ifs25053proyekpbo2026springboot.domain.model.PlaceDraft;
import org.delcom.ifs25053proyekpbo2026springboot.domain.model.RecommendationContext;
import org.delcom.ifs25053proyekpbo2026springboot.domain.model.RecommendationRequest;
import org.delcom.ifs25053proyekpbo2026springboot.domain.model.TasteProfile;
import org.junit.jupiter.api.Test;
import tools.jackson.databind.ObjectMapper;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

class PromptBuilderTest {

    @Test
    void buildsSanitizedPromptAndPreviewWithoutSensitiveFields() {
        PromptBuilder builder = new PromptBuilder(new ObjectMapper());
        LocalDate today = LocalDate.of(2026, 12, 8);
        LocalDateTime now = LocalDateTime.of(2026, 12, 8, 12, 0);

        Place place = Place.create(99, new PlaceDraft(
                "Warung Rahasia", PlaceCategory.WARUNG, "Balige", "Jl. Rahasia Lengkap No 12",
                25_000L, "Mie Gomak", "N".repeat(200), PlaceStatus.VISITED, 5, true, today, "/uploads/foto.jpg", false
        ), today, now).withId(7);
        Place shortNotePlace = Place.create(99, new PlaceDraft(
                "Kopi Singkat", PlaceCategory.KAFE, null, null,
                null, null, "Enak", PlaceStatus.WISHLIST, null, false, null, null, false
        ), today, now).withId(8);

        RecommendationContext ctx = new RecommendationContext(
                RecommendationMode.FROM_COLLECTION,
                new RecommendationRequest(RecommendationMode.FROM_COLLECTION, Occasion.MAKAN_SIANG, 30_000L, "Balige", "pedas"),
                List.of(place, shortNotePlace),
                new TasteProfile(1, List.of(PlaceCategory.WARUNG), 25_000L, 5.0, List.of("Warung Rahasia"), List.of()),
                3
        );

        String sys = builder.buildSystemPrompt();
        String userPrompt = builder.buildUserPrompt(ctx);
        String preview = builder.buildPreviewText(ctx);

        assertThat(sys).contains("FROM_COLLECTION").contains("EXPLORE");
        assertThat(userPrompt).contains("Warung Rahasia").contains("Mie Gomak");
        assertThat(userPrompt).doesNotContain("Jl. Rahasia Lengkap").doesNotContain("/uploads/foto.jpg").doesNotContain("99");
        assertThat(preview).contains("\"candidates\"").doesNotContain("N".repeat(160));
    }
}
