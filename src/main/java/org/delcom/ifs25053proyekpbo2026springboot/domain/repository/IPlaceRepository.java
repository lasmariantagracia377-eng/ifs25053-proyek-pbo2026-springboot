package org.delcom.ifs25053proyekpbo2026springboot.domain.repository;

import org.delcom.ifs25053proyekpbo2026springboot.domain.entity.Place;

import java.util.List;

/**
 * Kontrak repository tempat makan.
 */
public interface IPlaceRepository extends IRepository<Place, Integer> {

    List<Place> findByUserId(int userId);

    long countByUserId(int userId);
}
