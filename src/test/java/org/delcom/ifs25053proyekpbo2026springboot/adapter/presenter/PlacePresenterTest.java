package org.delcom.ifs25053proyekpbo2026springboot.adapter.presenter;

import org.delcom.ifs25053proyekpbo2026springboot.domain.entity.PlaceCategory;
import org.delcom.ifs25053proyekpbo2026springboot.domain.entity.PlaceStatus;
import org.junit.jupiter.api.Test;

import java.time.LocalDate;
import java.time.LocalDateTime;

import static org.assertj.core.api.Assertions.assertThat;

class PlacePresenterTest {

    @Test
    void formatsAllPlaceFieldsInIndonesian() {
        PlacePresenter p = new PlacePresenter();

        assertThat(p.formatPrice(null)).isEqualTo("-");
        assertThat(p.formatPrice(25_000L)).isEqualTo("Rp 25.000");
        assertThat(p.formatDate(null)).isEqualTo("-");
        assertThat(p.formatDate(LocalDate.of(2026, 12, 8))).contains("2026");
        assertThat(p.formatDateTime(null)).isEqualTo("-");
        assertThat(p.formatDateTime(LocalDateTime.of(2026, 12, 8, 12, 30))).contains("12:30");
        assertThat(p.formatRating(null)).isEqualTo("Belum dinilai");
        assertThat(p.formatRating(4)).isEqualTo("4 / 5");
        assertThat(p.formatTier(20_000L)).contains("Hemat");
        assertThat(p.formatCategory(null)).isEqualTo("-");
        assertThat(p.formatCategory(PlaceCategory.WARUNG)).isEqualTo("Warung & Rumah Makan");
        assertThat(p.formatStatus(null)).isEqualTo("-");
        assertThat(p.formatStatus(PlaceStatus.VISITED)).isEqualTo("Sudah Dikunjungi");
    }
}
