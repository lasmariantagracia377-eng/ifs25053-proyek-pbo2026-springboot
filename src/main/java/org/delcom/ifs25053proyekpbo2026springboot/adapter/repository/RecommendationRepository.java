package org.delcom.ifs25053proyekpbo2026springboot.adapter.repository;

import org.delcom.ifs25053proyekpbo2026springboot.domain.entity.Recommendation;
import org.delcom.ifs25053proyekpbo2026springboot.domain.entity.RecommendationSource;
import org.delcom.ifs25053proyekpbo2026springboot.domain.repository.IRecommendationRepository;

import java.time.LocalDateTime;
import java.util.Comparator;
import java.util.List;

/**
 * Implementasi in-memory IRecommendationRepository.
 */
public class RecommendationRepository extends InMemoryRepository<Recommendation> implements IRecommendationRepository {

    @Override
    protected int idOf(Recommendation entity) {
        return entity.id();
    }

    @Override
    protected Recommendation withId(Recommendation entity, int newId) {
        return entity.withId(newId);
    }

    @Override
    public synchronized List<Recommendation> findByUserId(int userId) {
        return store.values().stream()
                .filter(r -> r.userId() == userId)
                .sorted(Comparator.comparing(Recommendation::createdAt).reversed()
                        .thenComparing(Recommendation::id, Comparator.reverseOrder()))
                .toList();
    }

    @Override
    public synchronized long countAiGenerationsSince(int userId, LocalDateTime since) {
        return store.values().stream()
                .filter(r -> r.userId() == userId
                        && r.source() == RecommendationSource.AI
                        && !r.createdAt().isBefore(since))
                .map(Recommendation::generationId)
                .distinct()
                .count();
    }
}
