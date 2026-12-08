package org.delcom.ifs25053proyekpbo2026springboot.usecase;

import org.delcom.ifs25053proyekpbo2026springboot.domain.PasswordHasher;
import org.delcom.ifs25053proyekpbo2026springboot.domain.entity.Role;
import org.delcom.ifs25053proyekpbo2026springboot.domain.entity.User;
import org.delcom.ifs25053proyekpbo2026springboot.domain.exception.EntityNotFoundException;
import org.delcom.ifs25053proyekpbo2026springboot.domain.exception.ForbiddenException;
import org.delcom.ifs25053proyekpbo2026springboot.domain.exception.ValidationException;
import org.delcom.ifs25053proyekpbo2026springboot.domain.model.UserSummary;
import org.delcom.ifs25053proyekpbo2026springboot.domain.repository.IPlaceRepository;
import org.delcom.ifs25053proyekpbo2026springboot.domain.repository.IUserRepository;

import java.util.Comparator;
import java.util.List;
import java.util.function.Consumer;

/**
 * Use case pengelolaan profil pengguna dan daftar pengguna untuk admin.
 */
public class UserUseCase {

    private final IUserRepository users;
    private final IPlaceRepository places;
    private final Consumer<String> photoDeleter;

    public UserUseCase(IUserRepository users, IPlaceRepository places, Consumer<String> photoDeleter) {
        this.users = users;
        this.places = places;
        this.photoDeleter = photoDeleter;
    }

    public User getById(int userId) {
        return users.findById(userId)
                .orElseThrow(() -> new EntityNotFoundException("Pengguna tidak ditemukan"));
    }

    public User updateProfile(int actorId, String fullName, String newPhotoPath, boolean clearPhoto) {
        User user = getById(actorId);
        String oldPhoto = user.photoPath();
        user.changeFullName(fullName);
        if (clearPhoto) {
            user.changePhotoPath(null);
        } else if (newPhotoPath != null) {
            user.changePhotoPath(newPhotoPath);
        }
        User saved = users.save(user);
        if (oldPhoto != null && !oldPhoto.equals(saved.photoPath())) {
            photoDeleter.accept(oldPhoto);
        }
        return saved;
    }

    public void changePassword(int actorId, String currentPassword, String newPassword) {
        User user = getById(actorId);
        if (currentPassword == null || !PasswordHasher.matches(currentPassword, user.passwordHash())) {
            throw new ValidationException("Password lama tidak sesuai");
        }
        if (newPassword == null || newPassword.length() < AuthUseCase.MIN_PASSWORD_LENGTH) {
            throw new ValidationException("Password baru minimal " + AuthUseCase.MIN_PASSWORD_LENGTH + " karakter");
        }
        user.changePasswordHash(PasswordHasher.hash(newPassword));
        users.save(user);
    }

    public List<UserSummary> listAllUsersWithPlaceCount(int adminId) {
        User actor = users.findById(adminId)
                .orElseThrow(() -> new ForbiddenException("Akses admin diperlukan"));
        if (actor.role() != Role.ADMIN) {
            throw new ForbiddenException("Hanya admin yang dapat melihat daftar pengguna");
        }
        return users.findAll().stream()
                .sorted(Comparator.comparing(User::username))
                .map(u -> new UserSummary(u, places.countByUserId(u.id())))
                .toList();
    }
}
