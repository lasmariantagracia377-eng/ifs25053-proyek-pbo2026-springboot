package org.delcom.ifs25053proyekpbo2026springboot.framework.view;

import com.vaadin.flow.component.checkbox.Checkbox;
import com.vaadin.flow.router.PageTitle;
import com.vaadin.flow.router.Route;
import com.vaadin.flow.router.RouterLink;
import org.delcom.ifs25053proyekpbo2026springboot.framework.auth.AuthSession;
import org.delcom.ifs25053proyekpbo2026springboot.usecase.AuthUseCase;

/**
 * Halaman masuk pengguna JajanKu.
 */
@Route("login")
@PageTitle("Masuk - JajanKu")
public class LoginView extends AbstractAuthView {

    private final Checkbox rememberBox = new Checkbox("Ingat saya (7 hari)");

    public LoginView(AuthUseCase authUseCase, AuthSession authSession) {
        super(authUseCase, authSession);

        configureAuthFields("login-username", "login-password", true);

        buildAuthCard(
                "Masuk ke JajanKu",
                "Buka catatan tempat makan favoritmu dan cari ide makan hari ini.",
                "Masuk",
                "login-submit",
                this::handleLogin,
                new RouterLink("Belum punya akun? Daftar di sini", RegisterView.class),
                usernameField,
                passwordField,
                rememberBox
        );
    }

    private void handleLogin() {
        executeAuth(
                () -> authUseCase.login(usernameField.getValue(), passwordField.getValue()),
                Boolean.TRUE.equals(rememberBox.getValue())
        );
    }
}
