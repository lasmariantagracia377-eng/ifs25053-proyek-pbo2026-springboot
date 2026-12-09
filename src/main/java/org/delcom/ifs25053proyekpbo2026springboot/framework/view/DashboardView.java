package org.delcom.ifs25053proyekpbo2026springboot.framework.view;

import com.vaadin.flow.component.button.Button;
import com.vaadin.flow.component.button.ButtonVariant;
import com.vaadin.flow.component.html.Div;
import com.vaadin.flow.component.html.H1;
import com.vaadin.flow.component.html.H2;
import com.vaadin.flow.component.html.Paragraph;
import com.vaadin.flow.component.html.Span;
import com.vaadin.flow.router.BeforeEnterEvent;
import com.vaadin.flow.router.BeforeEnterObserver;
import com.vaadin.flow.router.PageTitle;
import com.vaadin.flow.router.Route;
import org.delcom.ifs25053proyekpbo2026springboot.adapter.presenter.PlacePresenter;
import org.delcom.ifs25053proyekpbo2026springboot.adapter.storage.FileStorage;
import org.delcom.ifs25053proyekpbo2026springboot.domain.entity.Place;
import org.delcom.ifs25053proyekpbo2026springboot.domain.entity.SortOption;
import org.delcom.ifs25053proyekpbo2026springboot.domain.entity.User;
import org.delcom.ifs25053proyekpbo2026springboot.domain.exception.DomainException;
import org.delcom.ifs25053proyekpbo2026springboot.domain.model.CategoryStat;
import org.delcom.ifs25053proyekpbo2026springboot.domain.model.PlaceFilter;
import org.delcom.ifs25053proyekpbo2026springboot.domain.model.PlaceStats;
import org.delcom.ifs25053proyekpbo2026springboot.framework.auth.AuthSession;
import org.delcom.ifs25053proyekpbo2026springboot.framework.view.component.EmptyState;
import org.delcom.ifs25053proyekpbo2026springboot.framework.view.component.PlaceCard;
import org.delcom.ifs25053proyekpbo2026springboot.framework.view.component.StatCard;
import org.delcom.ifs25053proyekpbo2026springboot.usecase.PlaceUseCase;
import org.delcom.ifs25053proyekpbo2026springboot.usecase.SamplePlaceUseCase;

import java.time.Clock;
import java.util.List;

/**
 * Halaman beranda JajanKu dengan aksi cepat, ringkasan statistik nyata, dan catatan terbaru.
 */
@Route(value = "", layout = MainLayout.class)
@PageTitle("Beranda - JajanKu")
public class DashboardView extends Div implements BeforeEnterObserver {

    private final AuthSession authSession;
    private final PlaceUseCase placeUseCase;
    private final SamplePlaceUseCase samplePlaceUseCase;
    private final PlacePresenter presenter;
    private final FileStorage fileStorage;
    private final Clock clock;

    private final Div contentHost = new Div();

    public DashboardView(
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
        contentHost.setWidthFull();
        add(contentHost);
    }

    @Override
    public void beforeEnter(BeforeEnterEvent event) {
        refresh();
    }

    private void refresh() {
        contentHost.removeAll();
        User user = authSession.getCurrentUser().orElse(null);
        if (user == null) {
            return;
        }
        try {
            PlaceStats stats = placeUseCase.getStats(user.id());
            List<Place> recent = placeUseCase.listFiltered(user.id(), PlaceFilter.empty(), SortOption.NEWEST, 0, 4);

            Div hero = buildHero(user.id());
            contentHost.add(hero);

            if (stats.total() == 0) {
                contentHost.add(new EmptyState(
                        "icons/empty-places.svg",
                        "Belum ada catatan tempat makan",
                        "Mulai dengan mencatat warung, kafe, atau jajanan yang ingin atau pernah kamu datangi.",
                        "Tambah Tempat Pertama",
                        () -> PlaceUiActions.openForm(placeUseCase, fileStorage, clock, user.id(), null, this::refresh)
                ));
                return;
            }

            contentHost.add(buildStatsSection(stats), buildRecentSection(user.id(), recent));
        } catch (DomainException ex) {
            Div err = new Div();
            err.addClassNames(GridStyles.NOTICE, GridStyles.NOTICE_ERROR);
            err.setText("Gagal memuat beranda: " + ex.getMessage());
            Button retry = new Button("Muat Ulang", e -> refresh());
            contentHost.add(err, retry);
        }
    }

    private Div buildHero(int userId) {
        H1 heading = new H1("Hari ini makan apa?");
        Paragraph desc = new Paragraph("Catat tempat makan favoritmu atau cari rekomendasi dari koleksimu.");
        desc.addClassName(GridStyles.MUTED);

        Div textBox = new Div(heading, desc);

        Button addBtn = new Button("Catat Tempat Baru",
                e -> PlaceUiActions.openForm(placeUseCase, fileStorage, clock, userId, null, this::refresh));
        addBtn.addThemeVariants(ButtonVariant.LUMO_PRIMARY);

        Button recoBtn = new Button("Cari Rekomendasi",
                e -> getUI().ifPresent(ui -> ui.navigate("recommendations")));

        Button sampleBtn = new Button("Buat Data Contoh AI",
                e -> PlaceUiActions.generateSamples(samplePlaceUseCase, userId, this::refresh));

        Div actionGroup = new Div(addBtn, recoBtn, sampleBtn);
        actionGroup.addClassName(GridStyles.ACTION_GROUP);

        Div hero = new Div(textBox, actionGroup);
        hero.addClassName(GridStyles.HERO_ACTIONS);
        return hero;
    }

    private PageCard buildStatsSection(PlaceStats stats) {
        Div grid = new Div(
                new StatCard("Total Tempat", String.valueOf(stats.total())),
                new StatCard("Sudah Dikunjungi", String.valueOf(stats.visited())),
                new StatCard("Ingin Dicoba", String.valueOf(stats.wishlist())),
                new StatCard("Favorit", String.valueOf(stats.favorites())),
                new StatCard("Rata-rata Rating", stats.visited() == 0 ? "-" : String.format("%.1f / 5", stats.avgRating())),
                new StatCard("Rata-rata Harga", presenter.formatPrice(stats.avgPrice()))
        );
        grid.addClassName(GridStyles.STATS_GRID);

        Div catRow = new Div();
        catRow.addClassName(GridStyles.ACTION_GROUP);
        for (CategoryStat cs : stats.categoryCounts()) {
            Span chip = new Span(cs.category().label() + ": " + cs.count());
            chip.addClassNames(GridStyles.BADGE, GridStyles.TABULAR);
            catRow.add(chip);
        }

        return new PageCard(new H2("Ringkasan Koleksimu"), grid, catRow);
    }

    private PageCard buildRecentSection(int userId, List<Place> recent) {
        Div grid = new Div();
        grid.addClassName(GridStyles.PLACE_GRID);
        for (Place place : recent) {
            grid.add(new PlaceCard(
                    place,
                    presenter,
                    false,
                    () -> PlaceUiActions.openDetail(place, presenter, placeUseCase, fileStorage, clock, userId, false, this::refresh),
                    () -> PlaceUiActions.toggleFavorite(placeUseCase, userId, place.id(), this::refresh),
                    () -> PlaceUiActions.openMarkVisitedDialog(placeUseCase, clock, userId, place, this::refresh)
            ));
        }

        Button allBtn = new Button("Lihat Semua Tempat",
                e -> getUI().ifPresent(ui -> ui.navigate("places")));
        return new PageCard(new H2("Baru Dicatat"), grid, allBtn);
    }
}
