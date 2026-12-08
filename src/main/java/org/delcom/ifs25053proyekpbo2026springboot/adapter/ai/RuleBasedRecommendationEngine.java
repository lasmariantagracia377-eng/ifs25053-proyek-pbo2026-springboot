package org.delcom.ifs25053proyekpbo2026springboot.adapter.ai;

import org.delcom.ifs25053proyekpbo2026springboot.domain.entity.Occasion;
import org.delcom.ifs25053proyekpbo2026springboot.domain.entity.Place;
import org.delcom.ifs25053proyekpbo2026springboot.domain.entity.PlaceCategory;
import org.delcom.ifs25053proyekpbo2026springboot.domain.entity.PlaceStatus;
import org.delcom.ifs25053proyekpbo2026springboot.domain.entity.RecommendationMode;
import org.delcom.ifs25053proyekpbo2026springboot.domain.model.RecommendationContext;
import org.delcom.ifs25053proyekpbo2026springboot.domain.model.RecommendationItem;
import org.delcom.ifs25053proyekpbo2026springboot.domain.model.RecommendationRequest;
import org.delcom.ifs25053proyekpbo2026springboot.domain.port.IRecommendationEngine;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Map;

/**
 * Mesin rekomendasi deterministik berbasis aturan lokal untuk fallback atau saat API key tidak tersedia.
 */
public class RuleBasedRecommendationEngine implements IRecommendationEngine {

    private static final Map<PlaceCategory, List<String>> EXPLORE_IDEAS = Map.of(
            PlaceCategory.WARUNG, List.of("Warung Nasi Campur Nusantara", "Soto Ayam Kampung Hangat"),
            PlaceCategory.RESTORAN, List.of("Restoran Masakan Rumahan", "Rumah Makan Padang"),
            PlaceCategory.KAFE, List.of("Kedai Kopi Susu Lokal", "Kafe Santai Wi-Fi Nyaman"),
            PlaceCategory.KAKI_LIMA, List.of("Angkringan & Sate Malam", "Martabak Manis & Telor"),
            PlaceCategory.BAKERY, List.of("Toko Roti & Pastry Pagi", "Roti Bakar Cokelat Keju"),
            PlaceCategory.DESSERT, List.of("Es Campur & Pudding Segar", "Gelato atau Es Krim Lokal"),
            PlaceCategory.MINUMAN, List.of("Kedai Teh Tarik & Matcha", "Jus Buah Segar Tanpa Gula"),
            PlaceCategory.FAST_FOOD, List.of("Ayam Goreng Crispy Hemat", "Rice Bowl Praktis"),
            PlaceCategory.LAINNYA, List.of("Kuliner Khas Daerah Sekitar", "Jajanan Pasar Tradisional")
    );

    @Override
    public List<RecommendationItem> recommend(RecommendationContext context) {
        if (context.mode() == RecommendationMode.FROM_COLLECTION) {
            return recommendFromCollection(context);
        }
        return recommendExplore(context);
    }

    private List<RecommendationItem> recommendFromCollection(RecommendationContext context) {
        RecommendationRequest req = context.request();
        return context.candidates().stream()
                .sorted(Comparator
                        .comparingInt((Place p) -> score(p, req)).reversed()
                        .thenComparing(Place::updatedAt, Comparator.nullsLast(Comparator.reverseOrder()))
                        .thenComparing(Place::name, String.CASE_INSENSITIVE_ORDER))
                .limit(context.maxResults())
                .map(p -> new RecommendationItem(p.id(), p.name(), buildCollectionReason(p, req), null))
                .toList();
    }

    private List<RecommendationItem> recommendExplore(RecommendationContext context) {
        RecommendationRequest req = context.request();
        Occasion occasion = req.occasion();
        String areaSuffix = req.area() == null ? "" : " " + req.area();
        List<PlaceCategory> orderedCategories = new ArrayList<>(occasion.preferredCategories());
        for (PlaceCategory favCat : context.profile().topCategories()) {
            if (!orderedCategories.contains(favCat)) {
                orderedCategories.add(favCat);
            }
        }

        List<RecommendationItem> items = new ArrayList<>();
        for (PlaceCategory category : orderedCategories) {
            if (context.profile().lowRatedCategories().contains(category)) {
                continue;
            }
            for (String idea : EXPLORE_IDEAS.get(category)) {
                if (items.size() >= context.maxResults()) {
                    return items;
                }
                String reason = "Cocok untuk " + occasion.label().toLowerCase()
                        + (req.maxBudget() == null ? "" : " dengan batas Rp " + req.maxBudget())
                        + " kategori " + category.label() + ".";
                items.add(new RecommendationItem(null, idea, reason, (idea + areaSuffix).trim()));
            }
        }
        return items;
    }

    private static int score(Place place, RecommendationRequest req) {
        int score = 0;
        if (req.occasion().preferredCategories().contains(place.category())) {
            score += 3;
        }
        if (req.maxBudget() != null && place.avgPrice() != null) {
            score += place.avgPrice() <= req.maxBudget() ? 2 : -3;
        }
        if (req.area() != null && place.area() != null
                && place.area().toLowerCase().contains(req.area().toLowerCase())) {
            score += 2;
        }
        if (place.favorite()) {
            score += 2;
        }
        if (place.status() == PlaceStatus.WISHLIST) {
            score += 1;
        } else if (place.rating() != null) {
            if (place.rating() >= 4) {
                score += 2;
            } else if (place.rating() <= 2) {
                score -= 3;
            }
        }
        return score;
    }

    private static String buildCollectionReason(Place place, RecommendationRequest req) {
        List<String> notes = new ArrayList<>();
        notes.add("Cocok untuk " + req.occasion().label().toLowerCase());
        if (place.favorite()) {
            notes.add("tempat favoritmu");
        }
        if (place.status() == PlaceStatus.WISHLIST) {
            notes.add("belum sempat dicoba");
        } else if (place.rating() != null) {
            notes.add("rating " + place.rating() + "/5");
        }
        if (place.signatureDish() != null) {
            notes.add("menu andalan " + place.signatureDish());
        }
        return String.join(", ", notes) + ".";
    }
}
