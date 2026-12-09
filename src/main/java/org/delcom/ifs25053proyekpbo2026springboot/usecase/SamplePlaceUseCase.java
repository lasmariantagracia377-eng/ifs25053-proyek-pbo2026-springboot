package org.delcom.ifs25053proyekpbo2026springboot.usecase;

import org.delcom.ifs25053proyekpbo2026springboot.domain.entity.Place;
import org.delcom.ifs25053proyekpbo2026springboot.domain.entity.RecommendationSource;
import org.delcom.ifs25053proyekpbo2026springboot.domain.exception.AiUnavailableException;
import org.delcom.ifs25053proyekpbo2026springboot.domain.model.PlaceDraft;
import org.delcom.ifs25053proyekpbo2026springboot.domain.model.SampleGenerationResult;
import org.delcom.ifs25053proyekpbo2026springboot.domain.port.ISamplePlaceGenerator;

import java.util.ArrayList;
import java.util.List;

/**
 * Use case pembuatan data contoh tempat makan memakai AI dengan fallback template lokal.
 */
public class SamplePlaceUseCase {

    public static final int DEFAULT_SAMPLE_COUNT = 4;

    private final PlaceUseCase placeUseCase;
    private final ISamplePlaceGenerator aiGenerator;
    private final ISamplePlaceGenerator fallbackGenerator;

    public SamplePlaceUseCase(
            PlaceUseCase placeUseCase,
            ISamplePlaceGenerator aiGenerator,
            ISamplePlaceGenerator fallbackGenerator
    ) {
        this.placeUseCase = placeUseCase;
        this.aiGenerator = aiGenerator;
        this.fallbackGenerator = fallbackGenerator;
    }

    public SampleGenerationResult generateSamples(int actorId) {
        List<PlaceDraft> drafts;
        RecommendationSource source;
        try {
            drafts = aiGenerator.generateSamples(DEFAULT_SAMPLE_COUNT);
            source = RecommendationSource.AI;
        } catch (AiUnavailableException ex) {
            drafts = fallbackGenerator.generateSamples(DEFAULT_SAMPLE_COUNT);
            source = RecommendationSource.RULE_BASED;
        }

        List<Place> created = new ArrayList<>();
        for (PlaceDraft draft : drafts) {
            created.add(placeUseCase.create(actorId, draft));
        }

        String notice = source == RecommendationSource.AI
                ? "Berhasil membuat " + created.size() + " tempat makan contoh dengan AI."
                : "AI sedang tidak tersedia, " + created.size() + " data contoh dibuat dengan template lokal.";
        return new SampleGenerationResult(List.copyOf(created), source, notice);
    }
}
