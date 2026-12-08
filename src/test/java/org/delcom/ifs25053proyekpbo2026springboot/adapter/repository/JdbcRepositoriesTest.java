package org.delcom.ifs25053proyekpbo2026springboot.adapter.repository;

import org.delcom.ifs25053proyekpbo2026springboot.domain.entity.Place;
import org.delcom.ifs25053proyekpbo2026springboot.domain.entity.PlaceCategory;
import org.delcom.ifs25053proyekpbo2026springboot.domain.entity.PlaceStatus;
import org.delcom.ifs25053proyekpbo2026springboot.domain.entity.Recommendation;
import org.delcom.ifs25053proyekpbo2026springboot.domain.entity.RecommendationMode;
import org.delcom.ifs25053proyekpbo2026springboot.domain.entity.RecommendationSource;
import org.delcom.ifs25053proyekpbo2026springboot.domain.entity.Role;
import org.delcom.ifs25053proyekpbo2026springboot.domain.entity.User;
import org.delcom.ifs25053proyekpbo2026springboot.domain.model.PlaceDraft;
import org.h2.jdbcx.JdbcDataSource;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import javax.sql.DataSource;
import java.io.PrintWriter;
import java.sql.Connection;
import java.sql.SQLException;
import java.sql.SQLFeatureNotSupportedException;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.UUID;
import java.util.logging.Logger;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class JdbcRepositoriesTest {

    private JdbcDataSource dataSource;
    private JdbcUserRepository userRepo;
    private JdbcPlaceRepository placeRepo;
    private JdbcRecommendationRepository recoRepo;

    @BeforeEach
    void setUp() {
        dataSource = new JdbcDataSource();
        dataSource.setURL("jdbc:h2:mem:" + UUID.randomUUID() + ";MODE=PostgreSQL;DATABASE_TO_LOWER=TRUE;DB_CLOSE_DELAY=-1");
        dataSource.setUser("sa");
        dataSource.setPassword("");
        SchemaInitializer.initialize(dataSource);
        userRepo = new JdbcUserRepository(dataSource);
        placeRepo = new JdbcPlaceRepository(dataSource);
        recoRepo = new JdbcRecommendationRepository(dataSource);
    }

    @Test
    void persistsUsersPlacesRecommendationsAndEnforcesOnDeleteSetNull() {
        User u1 = userRepo.save(new User(0, "rani", "sha256$aa$bb", "Rani Putri", Role.USER, null));
        User u2 = userRepo.save(new User(0, "admin", "sha256$cc$dd", "Admin", Role.ADMIN, "/uploads/a.png"));

        assertThat(userRepo.findById(u1.id())).isPresent();
        assertThat(userRepo.findById(999)).isEmpty();
        assertThat(userRepo.findByUsername("admin")).isPresent();
        assertThat(userRepo.findByUsername("none")).isEmpty();
        assertThat(userRepo.findAll()).hasSize(2);

        u1.changeFullName("Rani Baru");
        u1.changePhotoPath("/uploads/r.png");
        userRepo.save(u1);
        assertThat(new JdbcUserRepository(dataSource).findById(u1.id()).orElseThrow().fullName()).isEqualTo("Rani Baru");

        LocalDate today = LocalDate.of(2026, 12, 8);
        LocalDateTime now = LocalDateTime.of(2026, 12, 8, 12, 0);

        Place p1 = placeRepo.save(Place.create(u1.id(), new PlaceDraft(
                "Warung Soto", PlaceCategory.WARUNG, "Balige", "Jl. Patuan Nagari",
                25_000L, "Soto Ayam", "Kuah bening", PlaceStatus.VISITED, 5, true, today, "/uploads/soto.jpg", false
        ), today, now));
        Place p2 = placeRepo.save(Place.create(u1.id(), new PlaceDraft(
                "Kafe Baru", PlaceCategory.KAFE, null, null,
                null, null, "", PlaceStatus.WISHLIST, null, false, null, null, false
        ), today, now.plusMinutes(5)));

        assertThat(placeRepo.findById(p1.id())).isPresent();
        assertThat(placeRepo.findById(9999)).isEmpty();
        assertThat(placeRepo.countByUserId(u1.id())).isEqualTo(2);
        assertThat(placeRepo.findByUserId(u1.id())).hasSize(2);
        assertThat(placeRepo.findAll()).hasSize(2);

        p1.changeName("Warung Soto Juara", now.plusHours(1));
        placeRepo.save(p1);
        assertThat(new JdbcPlaceRepository(dataSource).findById(p1.id()).orElseThrow().name())
                .isEqualTo("Warung Soto Juara");

        Recommendation r1 = recoRepo.save(new Recommendation(0, u1.id(), "gen-1", RecommendationMode.FROM_COLLECTION,
                RecommendationSource.AI, p1.id(), "Warung Soto Juara", "Cocok untuk siang", null, now));
        Recommendation r2 = recoRepo.save(new Recommendation(0, u1.id(), "gen-2", RecommendationMode.EXPLORE,
                RecommendationSource.RULE_BASED, null, "Bakso Urat", "Murah", "bakso urat", now.plusMinutes(1)));

        assertThat(recoRepo.findById(r1.id())).isPresent();
        assertThat(recoRepo.findById(9999)).isEmpty();
        assertThat(recoRepo.findAll()).hasSize(2);
        assertThat(recoRepo.findByUserId(u1.id())).hasSize(2);
        assertThat(recoRepo.countAiGenerationsSince(u1.id(), today.atStartOfDay())).isEqualTo(1);

        // Hapus tempat p1 -> place_id pada r1 berubah menjadi null (ON DELETE SET NULL)
        placeRepo.deleteById(p1.id());
        assertThat(recoRepo.findById(r1.id()).orElseThrow().placeId()).isNull();

        placeRepo.deleteById(p2.id());
        recoRepo.deleteById(r2.id());
        userRepo.deleteById(u2.id());
        assertThat(userRepo.findAll()).hasSize(1);
    }

    @Test
    void wrapsSqlExceptionsInIllegalStateException() {
        DataSource broken = new DataSource() {
            @Override
            public Connection getConnection() throws SQLException {
                throw new SQLException("Koneksi putus");
            }

            @Override
            public Connection getConnection(String username, String password) throws SQLException {
                throw new SQLException("Koneksi putus");
            }

            @Override
            public PrintWriter getLogWriter() { return null; }

            @Override
            public void setLogWriter(PrintWriter out) {}

            @Override
            public void setLoginTimeout(int seconds) {}

            @Override
            public int getLoginTimeout() { return 0; }

            @Override
            public Logger getParentLogger() throws SQLFeatureNotSupportedException {
                throw new SQLFeatureNotSupportedException();
            }

            @Override
            public <T> T unwrap(Class<T> iface) throws SQLException { throw new SQLException(); }

            @Override
            public boolean isWrapperFor(Class<?> iface) { return false; }
        };

        assertThatThrownBy(() -> SchemaInitializer.initialize(broken)).isInstanceOf(IllegalStateException.class);

        JdbcUserRepository brokenUsers = new JdbcUserRepository(broken);
        User newUser = new User(0, "rani", "h", "Rani", Role.USER, null);
        User existingUser = new User(1, "rani", "h", "Rani", Role.USER, null);
        assertThatThrownBy(() -> brokenUsers.save(newUser)).isInstanceOf(IllegalStateException.class);
        assertThatThrownBy(() -> brokenUsers.save(existingUser)).isInstanceOf(IllegalStateException.class);
        assertThatThrownBy(() -> brokenUsers.findById(1)).isInstanceOf(IllegalStateException.class);
        assertThatThrownBy(() -> brokenUsers.findAll()).isInstanceOf(IllegalStateException.class);
        assertThatThrownBy(() -> brokenUsers.deleteById(1)).isInstanceOf(IllegalStateException.class);

        JdbcPlaceRepository brokenPlaces = new JdbcPlaceRepository(broken);
        LocalDate today = LocalDate.of(2026, 12, 8);
        LocalDateTime now = LocalDateTime.of(2026, 12, 8, 12, 0);
        Place newPlace = Place.create(1, new PlaceDraft("A", PlaceCategory.WARUNG, null, null, null, null,
                "", PlaceStatus.WISHLIST, null, false, null, null, false), today, now);
        Place existingPlace = newPlace.withId(1);
        assertThatThrownBy(() -> brokenPlaces.save(newPlace)).isInstanceOf(IllegalStateException.class);
        assertThatThrownBy(() -> brokenPlaces.save(existingPlace)).isInstanceOf(IllegalStateException.class);
        assertThatThrownBy(() -> brokenPlaces.findById(1)).isInstanceOf(IllegalStateException.class);
        assertThatThrownBy(() -> brokenPlaces.findAll()).isInstanceOf(IllegalStateException.class);
        assertThatThrownBy(() -> brokenPlaces.countByUserId(1)).isInstanceOf(IllegalStateException.class);
        assertThatThrownBy(() -> brokenPlaces.deleteById(1)).isInstanceOf(IllegalStateException.class);

        JdbcRecommendationRepository brokenRecos = new JdbcRecommendationRepository(broken);
        Recommendation reco = new Recommendation(0, 1, "g", RecommendationMode.EXPLORE, RecommendationSource.AI,
                null, "A", "B", null, now);
        assertThatThrownBy(() -> brokenRecos.save(reco)).isInstanceOf(IllegalStateException.class);
        assertThatThrownBy(() -> brokenRecos.findById(1)).isInstanceOf(IllegalStateException.class);
        assertThatThrownBy(() -> brokenRecos.findAll()).isInstanceOf(IllegalStateException.class);
        assertThatThrownBy(() -> brokenRecos.countAiGenerationsSince(1, now)).isInstanceOf(IllegalStateException.class);
        assertThatThrownBy(() -> brokenRecos.deleteById(1)).isInstanceOf(IllegalStateException.class);
    }
}
