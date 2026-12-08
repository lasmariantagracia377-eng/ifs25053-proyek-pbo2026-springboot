package org.delcom.ifs25053proyekpbo2026springboot.domain.model;

import org.delcom.ifs25053proyekpbo2026springboot.domain.entity.PlaceCategory;
import org.delcom.ifs25053proyekpbo2026springboot.domain.entity.PlaceStatus;

import java.time.LocalDate;

/**
 * Data input untuk membuat atau memperbarui tempat makan.
 */
public record PlaceDraft(
        String name,
        PlaceCategory category,
        String area,
        String address,
        Long avgPrice,
        String signatureDish,
        String notes,
        PlaceStatus status,
        Integer rating,
        boolean favorite,
        LocalDate visitedAt,
        String newPhotoPath,
        boolean clearPhoto
) {
}
