package org.delcom.ifs25053proyekpbo2026springboot.domain.repository;

import org.delcom.ifs25053proyekpbo2026springboot.domain.entity.Recommendation;

import java.time.LocalDateTime;
import java.util.List;

/**
 * Kontrak repository riwayat rekomendasi.
 */
public interface IRecommendationRepository extends IRepository<Recommendation, Integer> {

    List<Recommendation> findByUserId(int userId);

    long countAiGenerationsSince(int userId, LocalDateTime since);
}
