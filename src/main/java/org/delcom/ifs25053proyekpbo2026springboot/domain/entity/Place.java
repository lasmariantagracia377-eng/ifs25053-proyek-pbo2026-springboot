package org.delcom.ifs25053proyekpbo2026springboot.domain.entity;

import org.delcom.ifs25053proyekpbo2026springboot.domain.exception.ValidationException;
import org.delcom.ifs25053proyekpbo2026springboot.domain.model.PlaceDraft;

import java.time.LocalDate;
import java.time.LocalDateTime;

/**
 * Entitas utama tempat makan atau minuman milik seorang pengguna.
 */
public final class Place {

    public static final long MAX_AVG_PRICE = 10_000_000L;

    private final int id;
    private final int userId;
    private String name;
    private PlaceCategory category;
    private String area;
    private String address;
    private Long avgPrice;
    private String signatureDish;
    private String notes;
    private PlaceStatus status;
    private Integer rating;
    private boolean favorite;
    private String photoPath;
    private LocalDate visitedAt;
    private final LocalDateTime createdAt;
    private LocalDateTime updatedAt;

    private Place(
            int id,
            int userId,
            String name,
            PlaceCategory category,
            String area,
            String address,
            Long avgPrice,
            String signatureDish,
            String notes,
            PlaceStatus status,
            Integer rating,
            boolean favorite,
            String photoPath,
            LocalDate visitedAt,
            LocalDateTime createdAt,
            LocalDateTime updatedAt
    ) {
        this.id = id;
        this.userId = userId;
        this.name = name;
        this.category = category;
        this.area = area;
        this.address = address;
        this.avgPrice = avgPrice;
        this.signatureDish = signatureDish;
        this.notes = notes;
        this.status = status;
        this.rating = rating;
        this.favorite = favorite;
        this.photoPath = photoPath;
        this.visitedAt = visitedAt;
        this.createdAt = createdAt;
        this.updatedAt = updatedAt;
    }

    public static Place create(int userId, PlaceDraft draft, LocalDate today, LocalDateTime now) {
        if (draft == null) {
            throw new ValidationException("Data tempat makan wajib diisi");
        }
        Place place = new Place(0, userId, "", PlaceCategory.LAINNYA, null, null, null, null, "",
                PlaceStatus.WISHLIST, null, false, null, null, now, now);
        place.applyDraft(draft, today, now);
        return place;
    }

    public static Place reconstitute(
            int id,
            int userId,
            String name,
            PlaceCategory category,
            String area,
            String address,
            Long avgPrice,
            String signatureDish,
            String notes,
            PlaceStatus status,
            Integer rating,
            boolean favorite,
            String photoPath,
            LocalDate visitedAt,
            LocalDateTime createdAt,
            LocalDateTime updatedAt
    ) {
        return new Place(id, userId, name, category, area, address, avgPrice, signatureDish, notes,
                status, rating, favorite, photoPath, visitedAt, createdAt, updatedAt);
    }

    public Place withId(int newId) {
        return new Place(newId, userId, name, category, area, address, avgPrice, signatureDish, notes,
                status, rating, favorite, photoPath, visitedAt, createdAt, updatedAt);
    }

    public void changeName(String newName, LocalDateTime now) {
        this.name = requireText(newName, 100, "Nama tempat");
        this.updatedAt = now;
    }

    public void applyDraft(PlaceDraft draft, LocalDate today, LocalDateTime now) {
        if (draft == null) {
            throw new ValidationException("Data tempat makan wajib diisi");
        }
        String validName = requireText(draft.name(), 100, "Nama tempat");
        if (draft.category() == null) {
            throw new ValidationException("Kategori tempat wajib dipilih");
        }
        String validArea = optionalText(draft.area(), 100, "Area");
        String validAddress = optionalText(draft.address(), 200, "Alamat");
        validatePrice(draft.avgPrice());
        String validDish = optionalText(draft.signatureDish(), 80, "Menu andalan");
        String validNotes = normalizeNotes(draft.notes());

        if (draft.status() == null) {
            throw new ValidationException("Status tempat wajib dipilih");
        }

        Integer normalizedRating;
        LocalDate normalizedVisitedAt;
        if (draft.status() == PlaceStatus.WISHLIST) {
            normalizedRating = null;
            normalizedVisitedAt = null;
        } else {
            normalizedRating = validateRating(draft.rating());
            normalizedVisitedAt = validateVisitedDate(draft.visitedAt(), today);
        }

        this.name = validName;
        this.category = draft.category();
        this.area = validArea;
        this.address = validAddress;
        this.avgPrice = draft.avgPrice();
        this.signatureDish = validDish;
        this.notes = validNotes;
        this.status = draft.status();
        this.rating = normalizedRating;
        this.visitedAt = normalizedVisitedAt;
        this.favorite = draft.favorite();
        if (draft.clearPhoto()) {
            this.photoPath = null;
        } else if (draft.newPhotoPath() != null) {
            this.photoPath = draft.newPhotoPath();
        }
        this.updatedAt = now;
    }

    public void markVisited(int rating, LocalDate visitedAt, LocalDate today, LocalDateTime now) {
        this.rating = validateRating(rating);
        this.visitedAt = validateVisitedDate(visitedAt, today);
        this.status = PlaceStatus.VISITED;
        this.updatedAt = now;
    }

    public void toggleFavorite(LocalDateTime now) {
        this.favorite = !this.favorite;
        this.updatedAt = now;
    }

    public PriceTier priceTier() {
        return PriceTier.of(avgPrice);
    }

    public int id() {
        return id;
    }

    public int userId() {
        return userId;
    }

    public String name() {
        return name;
    }

    public PlaceCategory category() {
        return category;
    }

    public String area() {
        return area;
    }

    public String address() {
        return address;
    }

    public Long avgPrice() {
        return avgPrice;
    }

    public String signatureDish() {
        return signatureDish;
    }

    public String notes() {
        return notes;
    }

    public PlaceStatus status() {
        return status;
    }

    public Integer rating() {
        return rating;
    }

    public boolean favorite() {
        return favorite;
    }

    public String photoPath() {
        return photoPath;
    }

    public LocalDate visitedAt() {
        return visitedAt;
    }

    public LocalDateTime createdAt() {
        return createdAt;
    }

    public LocalDateTime updatedAt() {
        return updatedAt;
    }

    private static String requireText(String raw, int maxLen, String label) {
        if (raw == null || raw.trim().isEmpty()) {
            throw new ValidationException(label + " wajib diisi");
        }
        String trimmed = raw.trim();
        if (trimmed.length() > maxLen) {
            throw new ValidationException(label + " maksimal " + maxLen + " karakter");
        }
        return trimmed;
    }

    private static String optionalText(String raw, int maxLen, String label) {
        if (raw == null) {
            return null;
        }
        String trimmed = raw.trim();
        if (trimmed.isEmpty()) {
            return null;
        }
        if (trimmed.length() > maxLen) {
            throw new ValidationException(label + " maksimal " + maxLen + " karakter");
        }
        return trimmed;
    }

    private static String normalizeNotes(String raw) {
        if (raw == null) {
            return "";
        }
        String trimmed = raw.trim();
        if (trimmed.length() > 1000) {
            throw new ValidationException("Catatan maksimal 1000 karakter");
        }
        return trimmed;
    }

    private static void validatePrice(Long price) {
        if (price != null && (price < 1 || price > MAX_AVG_PRICE)) {
            throw new ValidationException("Kisaran harga harus antara Rp 1 dan Rp 10.000.000");
        }
    }

    private static Integer validateRating(Integer rating) {
        if (rating == null || rating < 1 || rating > 5) {
            throw new ValidationException("Rating wajib bernilai 1 sampai 5");
        }
        return rating;
    }

    private static LocalDate validateVisitedDate(LocalDate visitedAt, LocalDate today) {
        LocalDate resolved = visitedAt != null ? visitedAt : today;
        if (resolved.isAfter(today)) {
            throw new ValidationException("Tanggal kunjungan tidak boleh di masa depan");
        }
        return resolved;
    }
}
