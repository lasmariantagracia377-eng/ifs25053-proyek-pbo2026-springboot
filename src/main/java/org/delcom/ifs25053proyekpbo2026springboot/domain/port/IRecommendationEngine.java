package org.delcom.ifs25053proyekpbo2026springboot.domain.port;

import org.delcom.ifs25053proyekpbo2026springboot.domain.model.RecommendationContext;
import org.delcom.ifs25053proyekpbo2026springboot.domain.model.RecommendationItem;

import java.util.List;

/**
 * Port mesin rekomendasi tempat makan.
 */
public interface IRecommendationEngine {

    List<RecommendationItem> recommend(RecommendationContext context);
}
