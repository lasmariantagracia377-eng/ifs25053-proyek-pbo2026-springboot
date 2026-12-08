package org.delcom.ifs25053proyekpbo2026springboot.adapter.repository;

import org.delcom.ifs25053proyekpbo2026springboot.domain.repository.IRepository;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.concurrent.atomic.AtomicInteger;

/**
 * Implementasi repository generik berbasis memori untuk pengujian unit.
 */
public abstract class InMemoryRepository<T> implements IRepository<T, Integer> {

    protected final Map<Integer, T> store = new LinkedHashMap<>();
    private final AtomicInteger sequence = new AtomicInteger(0);

    protected abstract int idOf(T entity);

    protected abstract T withId(T entity, int newId);

    @Override
    public synchronized T save(T entity) {
        int id = idOf(entity);
        if (id <= 0) {
            id = sequence.incrementAndGet();
            entity = withId(entity, id);
        } else if (id > sequence.get()) {
            sequence.set(id);
        }
        store.put(id, entity);
        return entity;
    }

    @Override
    public synchronized Optional<T> findById(Integer id) {
        return Optional.ofNullable(store.get(id));
    }

    @Override
    public synchronized List<T> findAll() {
        return new ArrayList<>(store.values());
    }

    @Override
    public synchronized void deleteById(Integer id) {
        store.remove(id);
    }
}
