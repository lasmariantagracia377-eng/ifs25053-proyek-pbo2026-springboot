package org.delcom.ifs25053proyekpbo2026springboot.framework.view;

import com.vaadin.flow.component.button.Button;
import com.vaadin.flow.component.button.ButtonVariant;
import com.vaadin.flow.component.checkbox.Checkbox;
import com.vaadin.flow.component.combobox.ComboBox;
import com.vaadin.flow.component.html.Div;
import com.vaadin.flow.component.html.H1;
import com.vaadin.flow.component.html.Span;
import com.vaadin.flow.component.orderedlayout.HorizontalLayout;
import com.vaadin.flow.component.select.Select;
import com.vaadin.flow.component.textfield.TextField;
import com.vaadin.flow.data.value.ValueChangeMode;
import com.vaadin.flow.router.BeforeEnterEvent;
import com.vaadin.flow.router.BeforeEnterObserver;
import com.vaadin.flow.router.Location;
import com.vaadin.flow.router.PageTitle;
import com.vaadin.flow.router.QueryParameters;
import com.vaadin.flow.router.Route;
import org.delcom.ifs25053proyekpbo2026springboot.adapter.presenter.PlacePresenter;
import org.delcom.ifs25053proyekpbo2026springboot.adapter.storage.FileStorage;
import org.delcom.ifs25053proyekpbo2026springboot.domain.entity.Place;
import org.delcom.ifs25053proyekpbo2026springboot.domain.entity.PlaceCategory;
import org.delcom.ifs25053proyekpbo2026springboot.domain.entity.PlaceStatus;
import org.delcom.ifs25053proyekpbo2026springboot.domain.entity.PriceTier;
import org.delcom.ifs25053proyekpbo2026springboot.domain.entity.SortOption;
import org.delcom.ifs25053proyekpbo2026springboot.domain.entity.User;
import org.delcom.ifs25053proyekpbo2026springboot.domain.exception.DomainException;
import org.delcom.ifs25053proyekpbo2026springboot.domain.model.PlaceFilter;
import org.delcom.ifs25053proyekpbo2026springboot.framework.auth.AuthSession;
import org.delcom.ifs25053proyekpbo2026springboot.framework.view.component.EmptyState;
import org.delcom.ifs25053proyekpbo2026springboot.framework.view.component.PlaceCard;
import org.delcom.ifs25053proyekpbo2026springboot.usecase.PlaceUseCase;
import org.delcom.ifs25053proyekpbo2026springboot.usecase.SamplePlaceUseCase;

import java.time.Clock;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Halaman katalog tempat makan dengan pencarian, filter tersimpan di URL, pengurutan, dan Muat lebih banyak.
 */
@Route(value = "places", layout = MainLayout.class)
@PageTitle("Tempat Makan - JajanKu")
public class PlaceListView extends Div implements BeforeEnterObserver {

    public static final int PAGE_SIZE = 12;

    private final AuthSession authSession;
    private final PlaceUseCase placeUseCase;
    private final SamplePlaceUseCase samplePlaceUseCase;
    private final PlacePresenter presenter;
    private final FileStorage fileStorage;
    private final Clock clock;

    private final TextField keywordField = new TextField("Cari tempat, area, atau menu");
    private final ComboBox<PlaceStatus> statusField = new ComboBox<>("Status");
    private final ComboBox<PlaceCategory> categoryField = new ComboBox<>("Kategori");
    private final ComboBox<PriceTier> tierField = new ComboBox<>("Kisaran Harga");
    private final ComboBox<Integer> minRatingField = new ComboBox<>("Rating Minimal");
    private final Checkbox favOnlyBox = new Checkbox("Favorit saja");
    private final Select<SortOption> sortField = new Select<>();

    private final Span countInfo = new Span();
    private final Div listHost = new Div();

    private int currentLimit = PAGE_SIZE;
    private boolean applyingQueryParams;

    public PlaceListView(
            AuthSession authSession,
            PlaceUseCase placeUseCase,
            SamplePlaceUseCase samplePlaceUseCase,
            PlacePresenter presenter,
            FileStorage fileStorage,
            Clock clock
    ) {
        this.authSession = authSession;
        this.placeUseCase = placeUseCase;
        this.samplePlaceUseCase = samplePlaceUseCase;
        this.presenter = presenter;
        this.fileStorage = fileStorage;
        this.clock = clock;

        addClassName(GridStyles.PAGE);
        getElement().setAttribute("role", "main");

        Button addBtn = new Button("Catat Tempat Baru", e -> openNewForm());
        addBtn.addThemeVariants(ButtonVariant.LUMO_PRIMARY);
        Button sampleBtn = new Button("Buat Data Contoh AI", e -> {
            User current = authSession.getCurrentUser().orElse(null);
            if (current != null) {
                PlaceUiActions.generateSamples(samplePlaceUseCase, current.id(), () -> refresh(false));
            }
        });
        Div headerActions = new Div(addBtn, sampleBtn);
        headerActions.addClassName(GridStyles.ACTION_GROUP);
        HorizontalLayout header = new HorizontalLayout(new H1("Daftar Tempat Makan"), headerActions);
        header.setWidthFull();
        header.setJustifyContentMode(com.vaadin.flow.component.orderedlayout.FlexComponent.JustifyContentMode.BETWEEN);
        header.setDefaultVerticalComponentAlignment(com.vaadin.flow.component.orderedlayout.FlexComponent.Alignment.CENTER);

        configureFilters();
        Div filterBar = new Div(keywordField, statusField, categoryField, tierField, minRatingField, sortField, favOnlyBox,
                new Button("Reset Filter", e -> resetFilters()));
        filterBar.addClassName(GridStyles.FILTER_BAR);

        countInfo.addClassNames(GridStyles.MUTED, GridStyles.TABULAR);
        listHost.setWidthFull();
        add(header, filterBar, countInfo, listHost);
    }

    @Override
    public void beforeEnter(BeforeEnterEvent event) {
        applyingQueryParams = true;
        try {
            Map<String, List<String>> params = event.getLocation().getQueryParameters().getParameters();
            keywordField.setValue(firstParam(params, "q", ""));
            statusField.setValue(parseEnum(params, "status", PlaceStatus.class));
            categoryField.setValue(parseEnum(params, "category", PlaceCategory.class));
            tierField.setValue(parseEnum(params, "tier", PriceTier.class));
            minRatingField.setValue(parseInt(params, "minRating"));
            favOnlyBox.setValue("true".equals(firstParam(params, "fav", "false")));
            SortOption sort = parseEnum(params, "sort", SortOption.class);
            sortField.setValue(sort != null ? sort : SortOption.NEWEST);
        } finally {
            applyingQueryParams = false;
        }
        currentLimit = PAGE_SIZE;
        refresh(false);
    }

    private void configureFilters() {
        keywordField.setPlaceholder("contoh: soto, balige");
        keywordField.setClearButtonVisible(true);
        keywordField.setValueChangeMode(ValueChangeMode.LAZY);
        keywordField.addValueChangeListener(e -> onFilterChanged());

        statusField.setItems(PlaceStatus.values());
        statusField.setItemLabelGenerator(PlaceStatus::label);
        statusField.setClearButtonVisible(true);
        statusField.addValueChangeListener(e -> onFilterChanged());

        categoryField.setItems(PlaceCategory.values());
        categoryField.setItemLabelGenerator(PlaceCategory::label);
        categoryField.setClearButtonVisible(true);
        categoryField.addValueChangeListener(e -> onFilterChanged());

        tierField.setItems(PriceTier.values());
        tierField.setItemLabelGenerator(PriceTier::label);
        tierField.setClearButtonVisible(true);
        tierField.addValueChangeListener(e -> onFilterChanged());

        minRatingField.setItems(3, 4, 5);
        minRatingField.setItemLabelGenerator(v -> v + "+ Bintang");
        minRatingField.setClearButtonVisible(true);
        minRatingField.addValueChangeListener(e -> onFilterChanged());

        sortField.setLabel("Urutkan");
        sortField.setItems(SortOption.values());
        sortField.setItemLabelGenerator(SortOption::label);
        sortField.setValue(SortOption.NEWEST);
        sortField.addValueChangeListener(e -> onFilterChanged());

        favOnlyBox.addValueChangeListener(e -> onFilterChanged());
    }

    private void onFilterChanged() {
        if (applyingQueryParams) {
            return;
        }
        currentLimit = PAGE_SIZE;
        refresh(true);
    }

    private void resetFilters() {
        applyingQueryParams = true;
        try {
            keywordField.clear();
            statusField.clear();
            categoryField.clear();
            tierField.clear();
            minRatingField.setValue(null);
            favOnlyBox.setValue(false);
            sortField.setValue(SortOption.NEWEST);
        } finally {
            applyingQueryParams = false;
        }
        currentLimit = PAGE_SIZE;
        refresh(true);
    }

    private void openNewForm() {
        authSession.getCurrentUser().ifPresent(user ->
                PlaceUiActions.openForm(placeUseCase, fileStorage, clock, user.id(), null, () -> refresh(false)));
    }

    private void refresh(boolean syncUrl) {
        if (syncUrl) {
            syncQueryParameters();
        }
        listHost.removeAll();
        User user = authSession.getCurrentUser().orElse(null);
        if (user == null) {
            return;
        }
        try {
            PlaceFilter filter = currentFilter();
            SortOption sort = sortField.getValue() != null ? sortField.getValue() : SortOption.NEWEST;
            long totalUserPlaces = placeUseCase.countFiltered(user.id(), PlaceFilter.empty());
            long totalMatching = placeUseCase.countFiltered(user.id(), filter);
            List<Place> items = placeUseCase.listFiltered(user.id(), filter, sort, 0, currentLimit);

            countInfo.setText("Menampilkan " + items.size() + " dari " + totalMatching + " tempat makan");

            if (totalUserPlaces == 0) {
                listHost.add(new EmptyState(
                        "icons/empty-places.svg",
                        "Belum ada tempat makan tersimpan",
                        "Tambahkan tempat makan pertama dengan nama dan kategori saja.",
                        "Tambah Tempat Pertama",
                        this::openNewForm
                ));
                return;
            }
            if (items.isEmpty()) {
                listHost.add(new EmptyState(
                        "icons/empty-search.svg",
                        "Tidak ada hasil yang cocok",
                        "Tidak ada catatan yang memenuhi kombinasi pencarian dan filter saat ini.",
                        "Reset Filter",
                        this::resetFilters
                ));
                return;
            }

            Div grid = new Div();
            grid.addClassName(GridStyles.PLACE_GRID);
            for (Place place : items) {
                grid.add(new PlaceCard(
                        place,
                        presenter,
                        false,
                        () -> PlaceUiActions.openDetail(place, presenter, placeUseCase, fileStorage, clock, user.id(), false, () -> refresh(false)),
                        () -> PlaceUiActions.toggleFavorite(placeUseCase, user.id(), place.id(), () -> refresh(false)),
                        () -> PlaceUiActions.openMarkVisitedDialog(placeUseCase, clock, user.id(), place, () -> refresh(false))
                ));
            }
            listHost.add(grid);

            if (items.size() < totalMatching) {
                Button loadMore = new Button("Muat lebih banyak", e -> {
                    currentLimit += PAGE_SIZE;
                    refresh(false);
                });
                listHost.add(loadMore);
            }
        } catch (DomainException ex) {
            Div err = new Div();
            err.addClassNames(GridStyles.NOTICE, GridStyles.NOTICE_ERROR);
            err.setText("Gagal memuat daftar tempat: " + ex.getMessage());
            listHost.add(err, new Button("Coba Lagi", e -> refresh(false)));
        }
    }

    private PlaceFilter currentFilter() {
        return new PlaceFilter(
                keywordField.getValue(),
                statusField.getValue(),
                categoryField.getValue(),
                tierField.getValue(),
                minRatingField.getValue(),
                Boolean.TRUE.equals(favOnlyBox.getValue())
        );
    }

    private void syncQueryParameters() {
        Map<String, String> params = new LinkedHashMap<>();
        if (keywordField.getValue() != null && !keywordField.getValue().isBlank()) {
            params.put("q", keywordField.getValue().trim());
        }
        if (statusField.getValue() != null) {
            params.put("status", statusField.getValue().name());
        }
        if (categoryField.getValue() != null) {
            params.put("category", categoryField.getValue().name());
        }
        if (tierField.getValue() != null) {
            params.put("tier", tierField.getValue().name());
        }
        if (minRatingField.getValue() != null) {
            params.put("minRating", String.valueOf(minRatingField.getValue()));
        }
        if (Boolean.TRUE.equals(favOnlyBox.getValue())) {
            params.put("fav", "true");
        }
        if (sortField.getValue() != null && sortField.getValue() != SortOption.NEWEST) {
            params.put("sort", sortField.getValue().name());
        }
        getUI().ifPresent(ui -> ui.getPage().getHistory().replaceState(null,
                new Location("places", QueryParameters.simple(params))));
    }

    private static String firstParam(Map<String, List<String>> params, String key, String fallback) {
        List<String> vals = params.get(key);
        return (vals == null || vals.isEmpty()) ? fallback : vals.getFirst();
    }

    private static <E extends Enum<E>> E parseEnum(Map<String, List<String>> params, String key, Class<E> type) {
        String raw = firstParam(params, key, null);
        if (raw == null || raw.isBlank()) {
            return null;
        }
        try {
            return Enum.valueOf(type, raw);
        } catch (IllegalArgumentException e) {
            return null;
        }
    }

    private static Integer parseInt(Map<String, List<String>> params, String key) {
        String raw = firstParam(params, key, null);
        if (raw == null || raw.isBlank()) {
            return null;
        }
        try {
            return Integer.parseInt(raw);
        } catch (NumberFormatException e) {
            return null;
        }
    }
}
