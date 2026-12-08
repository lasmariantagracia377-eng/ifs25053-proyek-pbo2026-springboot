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
import org.junit.jupiter.api.Test;

import java.time.LocalDate;
import java.time.LocalDateTime;

import static org.assertj.core.api.Assertions.assertThat;

class InMemoryRepositoriesTest {

    @Test
    void crudAndQueryOperationsWorkAcrossInMemoryRepositories() {
        UserRepository users = new UserRepository();
        User u1 = users.save(new User(0, "rani", "hash", "Rani", Role.USER, null));
        User preset = users.save(new User(5, "budi", "hash", "Budi", Role.USER, null));
        users.save(new User(3, "citra", "hash", "Citra", Role.USER, null));
        User next = users.save(new User(0, "deni", "hash", "Deni", Role.USER, null));

        assertThat(u1.id()).isEqualTo(1);
        assertThat(preset.id()).isEqualTo(5);
        assertThat(next.id()).isEqualTo(6);
        assertThat(users.findById(5)).isPresent();
        assertThat(users.findByUsername("budi")).isPresent();
        assertThat(users.findAll()).hasSize(4);
        users.deleteById(3);
        assertThat(users.findAll()).hasSize(3);

        LocalDate today = LocalDate.of(2026, 12, 8);
        LocalDateTime now = LocalDateTime.of(2026, 12, 8, 12, 0);
        PlaceRepository places = new PlaceRepository();
        Place p1 = places.save(Place.create(1, new PlaceDraft("Bakso", PlaceCategory.WARUNG, null, null,
                null, null, "", PlaceStatus.WISHLIST, null, false, null, null, false), today, now));
        places.save(Place.create(5, new PlaceDraft("Kopi", PlaceCategory.KAFE, null, null,
                null, null, "", PlaceStatus.WISHLIST, null, false, null, null, false), today, now));
        assertThat(places.countByUserId(1)).isEqualTo(1);
        assertThat(places.findByUserId(1)).containsExactly(p1);

        RecommendationRepository recos = new RecommendationRepository();
        recos.save(new Recommendation(0, 1, "g1", RecommendationMode.EXPLORE, RecommendationSource.AI,
                null, "Bakso", "Enak", "bakso", now));
        recos.save(new Recommendation(0, 1, "g1", RecommendationMode.EXPLORE, RecommendationSource.AI,
                null, "Soto", "Hangat", "soto", now));
        recos.save(new Recommendation(0, 1, "g2", RecommendationMode.EXPLORE, RecommendationSource.RULE_BASED,
                null, "Mie", "Murah", "mie", now));
        recos.save(new Recommendation(0, 1, "g3", RecommendationMode.EXPLORE, RecommendationSource.AI,
                null, "Lama", "Lama", "lama", now.minusDays(1)));
        recos.save(new Recommendation(0, 5, "g4", RecommendationMode.EXPLORE, RecommendationSource.AI,
                null, "Lain", "Lain", "lain", now));

        assertThat(recos.findByUserId(1)).hasSize(4);
        assertThat(recos.countAiGenerationsSince(1, today.atStartOfDay())).isEqualTo(1);
    }
}
