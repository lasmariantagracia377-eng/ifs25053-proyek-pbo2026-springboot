package org.delcom.ifs25053proyekpbo2026springboot.framework.view;

import com.vaadin.flow.component.Key;
import com.vaadin.flow.component.button.Button;
import com.vaadin.flow.component.button.ButtonVariant;
import com.vaadin.flow.component.checkbox.Checkbox;
import com.vaadin.flow.component.html.Div;
import com.vaadin.flow.component.html.H1;
import com.vaadin.flow.component.html.Image;
import com.vaadin.flow.component.html.Main;
import com.vaadin.flow.component.html.Paragraph;
import com.vaadin.flow.component.orderedlayout.VerticalLayout;
import com.vaadin.flow.component.textfield.PasswordField;
import com.vaadin.flow.component.textfield.TextField;
import com.vaadin.flow.router.BeforeEnterEvent;
import com.vaadin.flow.router.BeforeEnterObserver;
import com.vaadin.flow.router.PageTitle;
import com.vaadin.flow.router.Route;
import com.vaadin.flow.router.RouterLink;
import org.delcom.ifs25053proyekpbo2026springboot.domain.entity.User;
import org.delcom.ifs25053proyekpbo2026springboot.domain.exception.DomainException;
import org.delcom.ifs25053proyekpbo2026springboot.framework.auth.AuthSession;
import org.delcom.ifs25053proyekpbo2026springboot.usecase.AuthUseCase;

/**
 * Halaman masuk pengguna JajanKu.
 */
@Route("login")
@PageTitle("Masuk - JajanKu")
public class LoginView extends Main implements BeforeEnterObserver {

    private final AuthUseCase authUseCase;
    private final AuthSession authSession;

    private final TextField usernameField = new TextField("Username");
    private final PasswordField passwordField = new PasswordField("Password");
    private final Checkbox rememberBox = new Checkbox("Ingat saya (7 hari)");
    private final Div errorBanner = new Div();

    public LoginView(AuthUseCase authUseCase, AuthSession authSession) {
        this.authUseCase = authUseCase;
        this.authSession = authSession;

        addClassName(GridStyles.AUTH_SHELL);

        Image logo = new Image("icons/favicon.svg", "Logo JajanKu");
        logo.setWidth("32px");
        logo.setHeight("32px");

        H1 title = new H1("Masuk ke JajanKu");
        Paragraph subtitle = new Paragraph("Buka catatan tempat makan favoritmu dan cari ide makan hari ini.");
        subtitle.addClassName(GridStyles.MUTED);

        usernameField.setId("login-username");
        usernameField.setWidthFull();
        usernameField.setRequiredIndicatorVisible(true);
        usernameField.setPlaceholder("contoh: rani.putri");

        passwordField.setId("login-password");
        passwordField.setWidthFull();
        passwordField.setRequiredIndicatorVisible(true);

        errorBanner.addClassNames(GridStyles.NOTICE, GridStyles.NOTICE_ERROR);
        errorBanner.setVisible(false);

        Button submit = new Button("Masuk", e -> handleLogin());
        submit.setId("login-submit");
        submit.addThemeVariants(ButtonVariant.LUMO_PRIMARY);
        submit.setWidthFull();
        submit.addClickShortcut(Key.ENTER);

        RouterLink registerLink = new RouterLink("Belum punya akun? Daftar di sini", RegisterView.class);

        VerticalLayout card = new VerticalLayout(
                logo, title, subtitle, errorBanner, usernameField, passwordField, rememberBox, submit, registerLink
        );
        card.addClassName(GridStyles.AUTH_CARD);
        card.setPadding(false);
        card.setSpacing(true);
        add(card);
    }

    @Override
    public void beforeEnter(BeforeEnterEvent event) {
        if (authSession.isLoggedIn()) {
            event.forwardTo("");
        }
    }

    private void handleLogin() {
        errorBanner.setVisible(false);
        try {
            User user = authUseCase.login(usernameField.getValue(), passwordField.getValue());
            authSession.login(user, Boolean.TRUE.equals(rememberBox.getValue()));
            getUI().ifPresent(ui -> ui.navigate(""));
        } catch (DomainException ex) {
            errorBanner.setText(ex.getMessage());
            errorBanner.setVisible(true);
        }
    }
}
