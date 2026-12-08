package org.delcom.ifs25053proyekpbo2026springboot.domain.repository;

import org.delcom.ifs25053proyekpbo2026springboot.domain.entity.User;

import java.util.Optional;

/**
 * Kontrak repository pengguna.
 */
public interface IUserRepository extends IRepository<User, Integer> {

    Optional<User> findByUsername(String username);
}
