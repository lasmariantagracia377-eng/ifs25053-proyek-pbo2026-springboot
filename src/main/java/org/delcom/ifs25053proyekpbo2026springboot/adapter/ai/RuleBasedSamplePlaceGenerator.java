package org.delcom.ifs25053proyekpbo2026springboot.adapter.ai;

import org.delcom.ifs25053proyekpbo2026springboot.domain.entity.PlaceCategory;
import org.delcom.ifs25053proyekpbo2026springboot.domain.entity.PlaceStatus;
import org.delcom.ifs25053proyekpbo2026springboot.domain.model.PlaceDraft;
import org.delcom.ifs25053proyekpbo2026springboot.domain.port.ISamplePlaceGenerator;

import java.time.Clock;
import java.time.LocalDate;
import java.util.List;

/**
 * Fallback lokal untuk membuat data contoh tempat makan saat AI tidak tersedia.
 */
public class RuleBasedSamplePlaceGenerator implements ISamplePlaceGenerator {

    private final Clock clock;

    public RuleBasedSamplePlaceGenerator(Clock clock) {
        this.clock = clock;
    }

    @Override
    public List<PlaceDraft> generateSamples(int count) {
        LocalDate today = LocalDate.now(clock);
        List<PlaceDraft> templates = List.of(
                new PlaceDraft(
                        "Warung Soto Lamongan Cak Har",
                        PlaceCategory.WARUNG,
                        "Kemang",
                        null,
                        28_000L,
                        "Soto Ayam Koya",
                        "Kuah gurih, porsi pas untuk makan siang.",
                        PlaceStatus.VISITED,
                        5,
                        true,
                        today,
                        null,
                        false
                ),
                new PlaceDraft(
                        "Kopi Senja Sudirman",
                        PlaceCategory.KAFE,
                        "Sudirman",
                        null,
                        42_000L,
                        "Es Kopi Susu Gula Aren",
                        "Nyaman untuk kerja dan nongkrong sore.",
                        PlaceStatus.VISITED,
                        4,
                        false,
                        today,
                        null,
                        false
                ),
                new PlaceDraft(
                        "Martabak Pecenongan 78",
                        PlaceCategory.KAKI_LIMA,
                        "Pecenongan",
                        null,
                        65_000L,
                        "Martabak Keju Cokelat",
                        "Ingin dicoba saat akhir pekan bareng teman.",
                        PlaceStatus.WISHLIST,
                        null,
                        true,
                        null,
                        null,
                        false
                ),
                new PlaceDraft(
                        "Es Cendol Elizabeth",
                        PlaceCategory.DESSERT,
                        "Bandung",
                        null,
                        18_000L,
                        "Es Cendol Nangka",
                        "Segar untuk cuaca panas.",
                        PlaceStatus.WISHLIST,
                        null,
                        false,
                        null,
                        null,
                        false
                )
        );
        int limit = Math.clamp(count, 1, templates.size());
        return templates.subList(0, limit);
    }
}
