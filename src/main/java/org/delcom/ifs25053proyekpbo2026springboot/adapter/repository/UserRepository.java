package org.delcom.ifs25053proyekpbo2026springboot.adapter.repository;

import org.delcom.ifs25053proyekpbo2026springboot.domain.entity.User;
import org.delcom.ifs25053proyekpbo2026springboot.domain.repository.IUserRepository;

import java.util.Optional;

/**
 * Implementasi in-memory IUserRepository.
 */
public class UserRepository extends InMemoryRepository<User> implements IUserRepository {

    @Override
    protected int idOf(User entity) {
        return entity.id();
    }

    @Override
    protected User withId(User entity, int newId) {
        return entity.withId(newId);
    }

    @Override
    public synchronized Optional<User> findByUsername(String username) {
        return store.values().stream()
                .filter(u -> u.username().equals(username))
                .findFirst();
    }
}
