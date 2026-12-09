package org.delcom.ifs25053proyekpbo2026springboot.framework.view;

import com.vaadin.flow.component.button.Button;
import com.vaadin.flow.component.html.Div;
import com.vaadin.flow.component.html.H1;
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
import org.delcom.ifs25053proyekpbo2026springboot.domain.model.PlaceFilter;
import org.delcom.ifs25053proyekpbo2026springboot.framework.auth.AuthSession;
import org.delcom.ifs25053proyekpbo2026springboot.framework.view.component.EmptyState;
import org.delcom.ifs25053proyekpbo2026springboot.framework.view.component.PlaceCard;
import org.delcom.ifs25053proyekpbo2026springboot.usecase.PlaceUseCase;
import org.delcom.ifs25053proyekpbo2026springboot.usecase.UserUseCase;

import java.time.Clock;
import java.util.List;

/**
 * Halaman daftar tempat makan milik seorang pengguna untuk pantauan read-only ADMIN.
 */
@Route(value = "users/:userId/places", layout = MainLayout.class)
@PageTitle("Tempat Pengguna - JajanKu")
public class UserPlacesView extends Div implements BeforeEnterObserver {

    private final AuthSession authSession;
    private final PlaceUseCase placeUseCase;
    private final UserUseCase userUseCase;
    private final PlacePresenter presenter;
    private final FileStorage fileStorage;
    private final Clock clock;
    private final Div host = new Div();

    public UserPlacesView(
            AuthSession authSession,
            PlaceUseCase placeUseCase,
            UserUseCase userUseCase,
            PlacePresenter presenter,
            FileStorage fileStorage,
            Clock clock
    ) {
        this.authSession = authSession;
        this.placeUseCase = placeUseCase;
        this.userUseCase = userUseCase;
        this.presenter = presenter;
        this.fileStorage = fileStorage;
        this.clock = clock;

        addClassName(GridStyles.PAGE);
        getElement().setAttribute("role", "main");
        host.setWidthFull();
        add(host);
    }

    @Override
    public void beforeEnter(BeforeEnterEvent event) {
        host.removeAll();
        User actor = authSession.getCurrentUser().orElse(null);
        if (actor == null) {
            return;
        }
        Button backBtn = new Button("Kembali ke Daftar Pengguna",
                e -> getUI().ifPresent(ui -> ui.navigate("users")));
        try {
            int targetUserId = event.getRouteParameters().getInteger("userId").orElse(-1);
            List<Place> places = placeUseCase.listPlacesByUserForAdmin(
                    actor.id(), targetUserId, PlaceFilter.empty(), SortOption.NEWEST);
            User targetUser = userUseCase.getById(targetUserId);

            host.add(backBtn, new H1("Catatan Tempat: " + targetUser.fullName() + " (Read-Only)"));
            if (places.isEmpty()) {
                host.add(new EmptyState(
                        "icons/empty-places.svg",
                        "Pengguna ini belum mencatat tempat makan",
                        "Belum ada data tempat makan yang tersimpan.",
                        null,
                        null
                ));
                return;
            }

            Div grid = new Div();
            grid.addClassName(GridStyles.PLACE_GRID);
            for (Place place : places) {
                grid.add(new PlaceCard(
                        place,
                        presenter,
                        true,
                        () -> PlaceUiActions.openDetail(place, presenter, placeUseCase, fileStorage, clock,
                                actor.id(), true, () -> {}),
                        () -> {},
                        null
                ));
            }
            host.add(grid);
        } catch (DomainException ex) {
            Div denied = new Div();
            denied.addClassNames(GridStyles.NOTICE, GridStyles.NOTICE_ERROR);
            denied.setText(ex.getMessage());
            host.add(new H1("Akses Ditolak"), denied,
                    new Button("Kembali ke Beranda", e -> getUI().ifPresent(ui -> ui.navigate(""))));
        }
    }
}
