package org.delcom.ifs25053proyekpbo2026springboot.adapter.repository;

import org.delcom.ifs25053proyekpbo2026springboot.domain.entity.Place;
import org.delcom.ifs25053proyekpbo2026springboot.domain.repository.IPlaceRepository;

import java.util.List;

/**
 * Implementasi in-memory IPlaceRepository.
 */
public class PlaceRepository extends InMemoryRepository<Place> implements IPlaceRepository {

    @Override
    protected int idOf(Place entity) {
        return entity.id();
    }

    @Override
    protected Place withId(Place entity, int newId) {
        return entity.withId(newId);
    }

    @Override
    public synchronized List<Place> findByUserId(int userId) {
        return store.values().stream()
                .filter(p -> p.userId() == userId)
                .toList();
    }

    @Override
    public synchronized long countByUserId(int userId) {
        return store.values().stream()
                .filter(p -> p.userId() == userId)
                .count();
    }
}
