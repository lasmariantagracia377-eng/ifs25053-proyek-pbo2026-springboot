package org.delcom.ifs25053proyekpbo2026springboot.usecase;

import org.delcom.ifs25053proyekpbo2026springboot.adapter.repository.PlaceRepository;
import org.delcom.ifs25053proyekpbo2026springboot.adapter.repository.UserRepository;
import org.delcom.ifs25053proyekpbo2026springboot.domain.PasswordHasher;
import org.delcom.ifs25053proyekpbo2026springboot.domain.entity.Place;
import org.delcom.ifs25053proyekpbo2026springboot.domain.entity.PlaceCategory;
import org.delcom.ifs25053proyekpbo2026springboot.domain.entity.PlaceStatus;
import org.delcom.ifs25053proyekpbo2026springboot.domain.entity.Role;
import org.delcom.ifs25053proyekpbo2026springboot.domain.entity.User;
import org.delcom.ifs25053proyekpbo2026springboot.domain.exception.EntityNotFoundException;
import org.delcom.ifs25053proyekpbo2026springboot.domain.exception.ForbiddenException;
import org.delcom.ifs25053proyekpbo2026springboot.domain.exception.ValidationException;
import org.delcom.ifs25053proyekpbo2026springboot.domain.model.PlaceDraft;
import org.delcom.ifs25053proyekpbo2026springboot.domain.model.UserSummary;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class UserUseCaseTest {

    private UserRepository users;
    private PlaceRepository places;
    private List<String> deletedPhotos;
    private UserUseCase useCase;
    private User rani;
    private User admin;

    @BeforeEach
    void setUp() {
        users = new UserRepository();
        places = new PlaceRepository();
        deletedPhotos = new ArrayList<>();
        useCase = new UserUseCase(users, places, deletedPhotos::add);
        rani = users.save(new User(0, "rani", PasswordHasher.hash("lama"), "Rani", Role.USER, null));
        admin = users.save(new User(0, "admin", PasswordHasher.hash("admin"), "Admin", Role.ADMIN, null));
    }

    @Test
    void profileUpdatePasswordChangeAndAdminListWork() {
        User updated = useCase.updateProfile(rani.id(), "Rani Baru", "/uploads/u1.png", false);
        assertThat(updated.fullName()).isEqualTo("Rani Baru");
        assertThat(updated.photoPath()).isEqualTo("/uploads/u1.png");

        useCase.updateProfile(rani.id(), "Rani Baru", "/uploads/u1.png", false);
        assertThat(deletedPhotos).isEmpty();

        useCase.updateProfile(rani.id(), "Rani", null, false);
        assertThat(deletedPhotos).isEmpty();

        useCase.updateProfile(rani.id(), "Rani", "/uploads/u2.png", false);
        assertThat(deletedPhotos).containsExactly("/uploads/u1.png");

        useCase.updateProfile(rani.id(), "Rani", null, true);
        assertThat(deletedPhotos).containsExactly("/uploads/u1.png", "/uploads/u2.png");
        assertThat(useCase.getById(rani.id()).photoPath()).isNull();

        useCase.changePassword(rani.id(), "lama", "baru12");
        assertThat(PasswordHasher.matches("baru12", useCase.getById(rani.id()).passwordHash())).isTrue();

        LocalDate today = LocalDate.of(2026, 12, 8);
        places.save(Place.create(rani.id(), new PlaceDraft("Warung", PlaceCategory.WARUNG, null, null,
                null, null, "", PlaceStatus.WISHLIST, null, false, null, null, false), today, LocalDateTime.now()));
        List<UserSummary> list = useCase.listAllUsersWithPlaceCount(admin.id());
        assertThat(list).hasSize(2);
        assertThat(list.get(1).placeCount()).isEqualTo(1);
    }

    @Test
    void rejectsInvalidProfileOrUnauthorizedAdminList() {
        assertThatThrownBy(() -> useCase.getById(999)).isInstanceOf(EntityNotFoundException.class);
        assertThatThrownBy(() -> useCase.changePassword(rani.id(), null, "baru"))
                .isInstanceOf(ValidationException.class);
        assertThatThrownBy(() -> useCase.changePassword(rani.id(), "salah", "baru"))
                .isInstanceOf(ValidationException.class);
        assertThatThrownBy(() -> useCase.changePassword(rani.id(), "lama", null))
                .isInstanceOf(ValidationException.class);
        assertThatThrownBy(() -> useCase.changePassword(rani.id(), "lama", "123"))
                .isInstanceOf(ValidationException.class);
        assertThatThrownBy(() -> useCase.listAllUsersWithPlaceCount(rani.id()))
                .isInstanceOf(ForbiddenException.class);
        assertThatThrownBy(() -> useCase.listAllUsersWithPlaceCount(999))
                .isInstanceOf(ForbiddenException.class);
    }
}
