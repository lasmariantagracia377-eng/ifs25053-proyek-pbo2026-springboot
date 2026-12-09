package org.delcom.ifs25053proyekpbo2026springboot.framework.view;

import com.vaadin.flow.component.button.Button;
import com.vaadin.flow.component.grid.Grid;
import com.vaadin.flow.component.html.Div;
import com.vaadin.flow.component.html.H1;
import com.vaadin.flow.router.BeforeEnterEvent;
import com.vaadin.flow.router.BeforeEnterObserver;
import com.vaadin.flow.router.PageTitle;
import com.vaadin.flow.router.Route;
import org.delcom.ifs25053proyekpbo2026springboot.domain.entity.User;
import org.delcom.ifs25053proyekpbo2026springboot.domain.exception.DomainException;
import org.delcom.ifs25053proyekpbo2026springboot.domain.model.UserSummary;
import org.delcom.ifs25053proyekpbo2026springboot.framework.auth.AuthSession;
import org.delcom.ifs25053proyekpbo2026springboot.usecase.UserUseCase;

import java.util.List;

/**
 * Halaman daftar pengguna khusus ADMIN (read-only).
 */
@Route(value = "users", layout = MainLayout.class)
@PageTitle("Pantau Pengguna - JajanKu")
public class UsersView extends Div implements BeforeEnterObserver {

    private final AuthSession authSession;
    private final UserUseCase userUseCase;
    private final Div host = new Div();

    public UsersView(AuthSession authSession, UserUseCase userUseCase) {
        this.authSession = authSession;
        this.userUseCase = userUseCase;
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
        try {
            List<UserSummary> users = userUseCase.listAllUsersWithPlaceCount(actor.id());
            Grid<UserSummary> grid = new Grid<>();
            grid.setItems(users);
            grid.setAllRowsVisible(true);
            grid.addColumn(u -> u.user().username()).setHeader("Username").setAutoWidth(true);
            grid.addColumn(u -> u.user().fullName()).setHeader("Nama Lengkap").setAutoWidth(true);
            grid.addColumn(u -> u.user().role().label()).setHeader("Peran").setAutoWidth(true);
            grid.addColumn(UserSummary::placeCount).setHeader("Jumlah Tempat").setAutoWidth(true);
            grid.addComponentColumn(summary -> new Button("Lihat Tempat",
                    e -> getUI().ifPresent(ui -> ui.navigate("users/" + summary.user().id() + "/places"))))
                    .setHeader("Aksi");

            host.add(new H1("Daftar Pengguna (Read-Only)"), new PageCard(grid));
        } catch (DomainException ex) {
            Div denied = new Div();
            denied.addClassNames(GridStyles.NOTICE, GridStyles.NOTICE_ERROR);
            denied.setText(ex.getMessage());
            Button back = new Button("Kembali ke Beranda", e -> getUI().ifPresent(ui -> ui.navigate("")));
            host.add(new H1("Akses Ditolak"), denied, back);
        }
    }
}
