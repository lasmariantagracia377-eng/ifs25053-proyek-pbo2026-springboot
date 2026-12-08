package org.delcom.ifs25053proyekpbo2026springboot.usecase;

import org.delcom.ifs25053proyekpbo2026springboot.domain.PasswordHasher;
import org.delcom.ifs25053proyekpbo2026springboot.domain.entity.Role;
import org.delcom.ifs25053proyekpbo2026springboot.domain.entity.User;
import org.delcom.ifs25053proyekpbo2026springboot.domain.exception.ValidationException;
import org.delcom.ifs25053proyekpbo2026springboot.domain.repository.IUserRepository;

import java.util.Optional;

/**
 * Use case registrasi, login, dan seeding akun admin awal.
 */
public class AuthUseCase {

    public static final int MIN_PASSWORD_LENGTH = 4;

    private final IUserRepository users;

    public AuthUseCase(IUserRepository users) {
        this.users = users;
    }

    public User register(String username, String fullName, String rawPassword) {
        validatePasswordLength(rawPassword);
        User candidate = new User(0, username, PasswordHasher.hash(rawPassword), fullName, Role.USER, null);
        if (users.findByUsername(candidate.username()).isPresent()) {
            throw new ValidationException("Username sudah digunakan");
        }
        return users.save(candidate);
    }

    public User login(String username, String rawPassword) {
        if (username == null || rawPassword == null) {
            throw new ValidationException("Username atau password salah");
        }
        String key = username.trim().toLowerCase();
        User user = users.findByUsername(key)
                .orElseThrow(() -> new ValidationException("Username atau password salah"));
        if (!PasswordHasher.matches(rawPassword, user.passwordHash())) {
            throw new ValidationException("Username atau password salah");
        }
        return user;
    }

    public Optional<User> seedAdminIfConfigured(String username, String rawPassword, String fullName) {
        if (isBlank(username) || isBlank(rawPassword)) {
            return Optional.empty();
        }
        String key = username.trim().toLowerCase();
        Optional<User> existing = users.findByUsername(key);
        if (existing.isPresent()) {
            return existing;
        }
        String resolvedName = isBlank(fullName) ? "Administrator JajanKu" : fullName;
        User admin = new User(0, key, PasswordHasher.hash(rawPassword), resolvedName, Role.ADMIN, null);
        return Optional.of(users.save(admin));
    }

    private static void validatePasswordLength(String rawPassword) {
        if (rawPassword == null || rawPassword.length() < MIN_PASSWORD_LENGTH) {
            throw new ValidationException("Password minimal " + MIN_PASSWORD_LENGTH + " karakter");
        }
    }

    private static boolean isBlank(String s) {
        return s == null || s.isBlank();
    }
}
