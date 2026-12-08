package org.delcom.ifs25053proyekpbo2026springboot.usecase;

import org.delcom.ifs25053proyekpbo2026springboot.domain.entity.Place;
import org.delcom.ifs25053proyekpbo2026springboot.domain.entity.PlaceCategory;
import org.delcom.ifs25053proyekpbo2026springboot.domain.entity.PlaceStatus;
import org.delcom.ifs25053proyekpbo2026springboot.domain.entity.Role;
import org.delcom.ifs25053proyekpbo2026springboot.domain.entity.SortOption;
import org.delcom.ifs25053proyekpbo2026springboot.domain.entity.User;
import org.delcom.ifs25053proyekpbo2026springboot.domain.exception.EntityNotFoundException;
import org.delcom.ifs25053proyekpbo2026springboot.domain.exception.ForbiddenException;
import org.delcom.ifs25053proyekpbo2026springboot.domain.exception.ValidationException;
import org.delcom.ifs25053proyekpbo2026springboot.domain.model.CategoryStat;
import org.delcom.ifs25053proyekpbo2026springboot.domain.model.PlaceDraft;
import org.delcom.ifs25053proyekpbo2026springboot.domain.model.PlaceFilter;
import org.delcom.ifs25053proyekpbo2026springboot.domain.model.PlaceStats;
import org.delcom.ifs25053proyekpbo2026springboot.domain.repository.IPlaceRepository;
import org.delcom.ifs25053proyekpbo2026springboot.domain.repository.IUserRepository;

import java.time.Clock;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.Comparator;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import java.util.function.Consumer;

/**
 * Use case pengelolaan catatan tempat makan, statistik, dan akses read-only admin.
 */
public class PlaceUseCase {

    public static final int MAX_PLACES_PER_USER = 500;

    private final IPlaceRepository places;
    private final IUserRepository users;
    private final Clock clock;
    private final Consumer<String> photoDeleter;

    public PlaceUseCase(
            IPlaceRepository places,
            IUserRepository users,
            Clock clock,
            Consumer<String> photoDeleter
    ) {
        this.places = places;
        this.users = users;
        this.clock = clock;
        this.photoDeleter = photoDeleter;
    }

    public Place create(int actorId, PlaceDraft draft) {
        if (places.countByUserId(actorId) >= MAX_PLACES_PER_USER) {
            throw new ValidationException("Batas maksimum " + MAX_PLACES_PER_USER + " tempat makan telah tercapai");
        }
        LocalDate today = LocalDate.now(clock);
        LocalDateTime now = LocalDateTime.now(clock);
        Place place = Place.create(actorId, draft, today, now);
        return places.save(place);
    }

    public Place update(int actorId, int placeId, PlaceDraft draft) {
        Place existing = requireOwnedPlace(actorId, placeId);
        String oldPhoto = existing.photoPath();
        existing.applyDraft(draft, LocalDate.now(clock), LocalDateTime.now(clock));
        Place saved = places.save(existing);
        if (oldPhoto != null && !oldPhoto.equals(saved.photoPath())) {
            photoDeleter.accept(oldPhoto);
        }
        return saved;
    }

    public void delete(int actorId, int placeId) {
        Place existing = requireOwnedPlace(actorId, placeId);
        places.deleteById(placeId);
        if (existing.photoPath() != null) {
            photoDeleter.accept(existing.photoPath());
        }
    }

    public Place getById(int actorId, int placeId) {
        return requireOwnedPlace(actorId, placeId);
    }

    public Place markVisited(int actorId, int placeId, int rating, LocalDate visitedAt) {
        Place existing = requireOwnedPlace(actorId, placeId);
        existing.markVisited(rating, visitedAt, LocalDate.now(clock), LocalDateTime.now(clock));
        return places.save(existing);
    }

    public Place toggleFavorite(int actorId, int placeId) {
        Place existing = requireOwnedPlace(actorId, placeId);
        existing.toggleFavorite(LocalDateTime.now(clock));
        return places.save(existing);
    }

    public List<Place> listFiltered(int actorId, PlaceFilter filter, SortOption sort, int offset, int limit) {
        return applyFilterAndSort(places.findByUserId(actorId), filter, sort).stream()
                .skip(Math.max(0, offset))
                .limit(Math.max(1, limit))
                .toList();
    }

    public long countFiltered(int actorId, PlaceFilter filter) {
        PlaceFilter effective = filter != null ? filter : PlaceFilter.empty();
        return places.findByUserId(actorId).stream()
                .filter(place -> matchesFilter(place, effective))
                .count();
    }

    public PlaceStats getStats(int actorId) {
        List<Place> all = places.findByUserId(actorId);
        long total = all.size();
        long visited = all.stream().filter(p -> p.status() == PlaceStatus.VISITED).count();
        long wishlist = total - visited;
        long favorites = all.stream().filter(Place::favorite).count();
        double avgRating = all.stream()
                .filter(p -> p.rating() != null)
                .mapToInt(Place::rating)
                .average()
                .orElse(0.0);

        List<Long> prices = all.stream()
                .map(Place::avgPrice)
                .filter(java.util.Objects::nonNull)
                .toList();
        Long avgPrice = prices.isEmpty()
                ? null
                : Math.round(prices.stream().mapToLong(Long::longValue).average().orElse(0.0));

        Map<PlaceCategory, Long> counts = new EnumMap<>(PlaceCategory.class);
        for (Place place : all) {
            counts.merge(place.category(), 1L, Long::sum);
        }
        List<CategoryStat> categoryStats = counts.entrySet().stream()
                .map(e -> new CategoryStat(e.getKey(), e.getValue()))
                .sorted(Comparator.comparingLong(CategoryStat::count).reversed()
                        .thenComparing(stat -> stat.category().name()))
                .toList();
        PlaceCategory topCategory = categoryStats.isEmpty() ? null : categoryStats.getFirst().category();
        return new PlaceStats(total, visited, wishlist, favorites, avgRating, avgPrice, topCategory, categoryStats);
    }

    public List<Place> listPlacesByUserForAdmin(int adminId, int targetUserId, PlaceFilter filter, SortOption sort) {
        requireAdmin(adminId);
        users.findById(targetUserId)
                .orElseThrow(() -> new EntityNotFoundException("Pengguna tidak ditemukan"));
        return applyFilterAndSort(places.findByUserId(targetUserId), filter, sort);
    }

    public Place getPlaceForAdmin(int adminId, int placeId) {
        requireAdmin(adminId);
        return places.findById(placeId)
                .orElseThrow(() -> new EntityNotFoundException("Tempat makan tidak ditemukan"));
    }

    private Place requireOwnedPlace(int actorId, int placeId) {
        Place place = places.findById(placeId)
                .orElseThrow(() -> new EntityNotFoundException("Tempat makan tidak ditemukan"));
        if (place.userId() != actorId) {
            throw new ForbiddenException("Kamu tidak memiliki akses ke tempat makan ini");
        }
        return place;
    }

    private void requireAdmin(int adminId) {
        User actor = users.findById(adminId)
                .orElseThrow(() -> new ForbiddenException("Akses admin diperlukan"));
        if (actor.role() != Role.ADMIN) {
            throw new ForbiddenException("Hanya admin yang dapat mengakses halaman ini");
        }
    }

    private static List<Place> applyFilterAndSort(List<Place> source, PlaceFilter filter, SortOption sort) {
        PlaceFilter effective = filter != null ? filter : PlaceFilter.empty();
        SortOption effectiveSort = sort != null ? sort : SortOption.NEWEST;
        return source.stream()
                .filter(place -> matchesFilter(place, effective))
                .sorted(effectiveSort.comparator())
                .toList();
    }

    private static boolean matchesFilter(Place place, PlaceFilter filter) {
        if (filter.status() != null && place.status() != filter.status()) {
            return false;
        }
        if (filter.category() != null && place.category() != filter.category()) {
            return false;
        }
        if (filter.tier() != null && place.priceTier() != filter.tier()) {
            return false;
        }
        if (filter.minRating() != null && (place.rating() == null || place.rating() < filter.minRating())) {
            return false;
        }
        if (filter.favoriteOnly() && !place.favorite()) {
            return false;
        }
        if (filter.keyword() != null && !filter.keyword().isBlank()) {
            String q = filter.keyword().trim().toLowerCase();
            return containsIgnoreCase(place.name(), q)
                    || containsIgnoreCase(place.area(), q)
                    || containsIgnoreCase(place.signatureDish(), q)
                    || containsIgnoreCase(place.notes(), q);
        }
        return true;
    }

    private static boolean containsIgnoreCase(String field, String needleLower) {
        return field != null && field.toLowerCase().contains(needleLower);
    }
}
