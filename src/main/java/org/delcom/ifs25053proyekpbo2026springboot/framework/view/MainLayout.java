package org.delcom.ifs25053proyekpbo2026springboot.framework.view;

import com.vaadin.flow.component.applayout.AppLayout;
import com.vaadin.flow.component.applayout.DrawerToggle;
import com.vaadin.flow.component.button.Button;
import com.vaadin.flow.component.button.ButtonVariant;
import com.vaadin.flow.component.html.Div;
import com.vaadin.flow.component.html.Image;
import com.vaadin.flow.component.html.Span;
import com.vaadin.flow.component.icon.VaadinIcon;
import com.vaadin.flow.component.sidenav.SideNav;
import com.vaadin.flow.component.sidenav.SideNavItem;
import com.vaadin.flow.router.BeforeEnterEvent;
import com.vaadin.flow.router.BeforeEnterObserver;
import org.delcom.ifs25053proyekpbo2026springboot.domain.entity.User;
import org.delcom.ifs25053proyekpbo2026springboot.framework.auth.AuthSession;

import java.util.Optional;

/**
 * Kerangka utama aplikasi setelah pengguna login beserta penjaga autentikasi route.
 */
public class MainLayout extends AppLayout implements BeforeEnterObserver {

    private final AuthSession authSession;
    private final Span userNameSpan = new Span();
    private final SideNav sideNav = new SideNav();

    public MainLayout(AuthSession authSession) {
        this.authSession = authSession;
        setPrimarySection(Section.DRAWER);

        DrawerToggle toggle = new DrawerToggle();
        toggle.getElement().setAttribute("aria-label", "Buka menu navigasi");

        Image logo = new Image("icons/favicon.svg", "Logo JajanKu");
        logo.setWidth("24px");
        logo.setHeight("24px");
        Span brand = new Span("JajanKu");
        brand.addClassName(GridStyles.BRAND);

        Div brandGroup = new Div(logo, brand);
        brandGroup.addClassName(GridStyles.BRAND);

        userNameSpan.addClassName(GridStyles.MUTED);
        Button logoutBtn = new Button("Keluar", VaadinIcon.SIGN_OUT.create(), e -> {
            authSession.logout();
            getUI().ifPresent(ui -> ui.navigate(LoginView.class));
        });
        logoutBtn.setId("logout-button");
        logoutBtn.addThemeVariants(ButtonVariant.LUMO_TERTIARY);

        Div rightGroup = new Div(userNameSpan, logoutBtn);
        rightGroup.addClassName(GridStyles.ACTION_GROUP);

        Div navbar = new Div(brandGroup, rightGroup);
        navbar.addClassName(GridStyles.NAVBAR);
        addToNavbar(true, toggle, navbar);

        addToDrawer(sideNav);
        refreshNav();
    }

    @Override
    public void beforeEnter(BeforeEnterEvent event) {
        Optional<User> current = authSession.getCurrentUser();
        if (current.isEmpty()) {
            event.rerouteTo(LoginView.class);
            return;
        }
        refreshNav(current.get());
    }

    private void refreshNav() {
        authSession.getCurrentUser().ifPresent(this::refreshNav);
    }

    private void refreshNav(User user) {
        userNameSpan.setText(user.fullName());
        sideNav.removeAll();
        sideNav.addItem(new SideNavItem("Beranda", "", VaadinIcon.HOME.create()));
        sideNav.addItem(new SideNavItem("Tempat Makan", "places", VaadinIcon.CUTLERY.create()));
        sideNav.addItem(new SideNavItem("Rekomendasi", "recommendations", VaadinIcon.LIGHTBULB.create()));
        sideNav.addItem(new SideNavItem("Profil Saya", "profile", VaadinIcon.USER.create()));
        if (authSession.isAdmin()) {
            sideNav.addItem(new SideNavItem("Pantau Pengguna", "users", VaadinIcon.USERS.create()));
        }
    }
}
