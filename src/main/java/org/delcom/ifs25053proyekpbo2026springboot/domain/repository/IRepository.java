package org.delcom.ifs25053proyekpbo2026springboot.domain.repository;

import java.util.List;
import java.util.Optional;

/**
 * Kontrak repository generik untuk penyimpanan entitas.
 */
public interface IRepository<T, ID> {

    T save(T entity);

    Optional<T> findById(ID id);

    List<T> findAll();

    void deleteById(ID id);
}
