package org.delcom.ifs25053proyekpbo2026springboot.adapter.presenter;

import org.delcom.ifs25053proyekpbo2026springboot.domain.entity.PlaceCategory;
import org.delcom.ifs25053proyekpbo2026springboot.domain.entity.PlaceStatus;
import org.delcom.ifs25053proyekpbo2026springboot.domain.entity.PriceTier;

import java.text.NumberFormat;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.Locale;

/**
 * Pemformat nilai domain tempat makan ke teks tampilan Bahasa Indonesia.
 */
public class PlacePresenter {

    private static final Locale ID_LOCALE = Locale.forLanguageTag("id-ID");
    private static final DateTimeFormatter DATE_FORMATTER = DateTimeFormatter.ofPattern("d MMM yyyy", ID_LOCALE);
    private static final DateTimeFormatter DATE_TIME_FORMATTER = DateTimeFormatter.ofPattern("d MMM yyyy, HH:mm", ID_LOCALE);

    public String formatPrice(Long avgPrice) {
        if (avgPrice == null) {
            return "-";
        }
        NumberFormat fmt = NumberFormat.getIntegerInstance(ID_LOCALE);
        return "Rp " + fmt.format(avgPrice);
    }

    public String formatDate(LocalDate date) {
        return date == null ? "-" : DATE_FORMATTER.format(date);
    }

    public String formatDateTime(LocalDateTime dateTime) {
        return dateTime == null ? "-" : DATE_TIME_FORMATTER.format(dateTime);
    }

    public String formatRating(Integer rating) {
        return rating == null ? "Belum dinilai" : rating + " / 5";
    }

    public String formatTier(Long avgPrice) {
        return PriceTier.of(avgPrice).label();
    }

    public String formatCategory(PlaceCategory category) {
        return category == null ? "-" : category.label();
    }

    public String formatStatus(PlaceStatus status) {
        return status == null ? "-" : status.label();
    }
}
