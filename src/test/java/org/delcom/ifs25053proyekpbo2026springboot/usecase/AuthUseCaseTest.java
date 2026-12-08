package org.delcom.ifs25053proyekpbo2026springboot.usecase;

import org.delcom.ifs25053proyekpbo2026springboot.adapter.repository.UserRepository;
import org.delcom.ifs25053proyekpbo2026springboot.domain.entity.Role;
import org.delcom.ifs25053proyekpbo2026springboot.domain.entity.User;
import org.delcom.ifs25053proyekpbo2026springboot.domain.exception.ValidationException;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class AuthUseCaseTest {

    private UserRepository users;
    private AuthUseCase auth;

    @BeforeEach
    void setUp() {
        users = new UserRepository();
        auth = new AuthUseCase(users);
    }

    @Test
    void registerLoginAndSeedAdminWork() {
        User rani = auth.register(" Rani ", "Rani Putri", "pass123");
        assertThat(rani.username()).isEqualTo("rani");
        assertThat(rani.role()).isEqualTo(Role.USER);

        assertThatThrownBy(() -> auth.register("RANI", "Rani Lain", "pass123"))
                .isInstanceOf(ValidationException.class)
                .hasMessageContaining("digunakan");

        assertThat(auth.login(" RANI ", "pass123").id()).isEqualTo(rani.id());

        assertThat(auth.seedAdminIfConfigured(null, "secret", "Admin")).isEmpty();
        assertThat(auth.seedAdminIfConfigured("   ", "secret", "Admin")).isEmpty();
        assertThat(auth.seedAdminIfConfigured("admin", null, "Admin")).isEmpty();
        assertThat(auth.seedAdminIfConfigured("admin", "   ", "Admin")).isEmpty();

        User admin1 = auth.seedAdminIfConfigured(" Admin ", "admin123", null).orElseThrow();
        User admin2 = auth.seedAdminIfConfigured("admin", "other", "Admin Baru").orElseThrow();
        assertThat(admin1.role()).isEqualTo(Role.ADMIN);
        assertThat(admin1.fullName()).isEqualTo("Administrator JajanKu");
        assertThat(admin2.id()).isEqualTo(admin1.id());

        User namedAdmin = auth.seedAdminIfConfigured("superadmin", "admin123", "Dosen Pengampu").orElseThrow();
        assertThat(namedAdmin.fullName()).isEqualTo("Dosen Pengampu");
    }

    @Test
    void rejectsInvalidRegistrationOrLogin() {
        auth.register("budi", "Budi", "1234");

        assertThatThrownBy(() -> auth.register("baru", "Baru", null))
                .isInstanceOf(ValidationException.class);
        assertThatThrownBy(() -> auth.register("baru", "Baru", "123"))
                .isInstanceOf(ValidationException.class);

        assertThatThrownBy(() -> auth.login(null, "1234"))
                .isInstanceOf(ValidationException.class);
        assertThatThrownBy(() -> auth.login("budi", null))
                .isInstanceOf(ValidationException.class);
        assertThatThrownBy(() -> auth.login("tidakada", "1234"))
                .isInstanceOf(ValidationException.class);
        assertThatThrownBy(() -> auth.login("budi", "salah"))
                .isInstanceOf(ValidationException.class);
    }
}
