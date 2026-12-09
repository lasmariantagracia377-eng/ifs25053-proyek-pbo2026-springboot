package org.delcom.ifs25053proyekpbo2026springboot.framework.view;

import com.vaadin.flow.component.html.Span;
import com.vaadin.flow.component.textfield.TextField;
import com.vaadin.flow.data.binder.Binder;
import com.vaadin.flow.data.value.ValueChangeMode;
import com.vaadin.flow.router.PageTitle;
import com.vaadin.flow.router.Route;
import com.vaadin.flow.router.RouterLink;
import org.delcom.ifs25053proyekpbo2026springboot.framework.auth.AuthSession;
import org.delcom.ifs25053proyekpbo2026springboot.usecase.AuthUseCase;

/**
 * Halaman pendaftaran akun baru JajanKu.
 */
@Route("register")
@PageTitle("Daftar Akun - JajanKu")
public class RegisterView extends AbstractAuthView {

    private final TextField fullNameField = new TextField("Nama Lengkap");
    private final Span strengthHint = new Span("Minimal 4 karakter.");
    private final Binder<RegisterForm> binder = new Binder<>(RegisterForm.class);

    public RegisterView(AuthUseCase authUseCase, AuthSession authSession) {
        super(authUseCase, authSession);

        configureAuthFields("register-username", "register-password", false);

        fullNameField.setId("register-fullname");
        fullNameField.setWidthFull();
        fullNameField.setPlaceholder("Nama panggilan atau lengkap");

        passwordField.setValueChangeMode(ValueChangeMode.EAGER);
        passwordField.addValueChangeListener(e -> updateStrength(e.getValue()));
        strengthHint.addClassName(GridStyles.STRENGTH);

        configureBinder();

        buildAuthCard(
                "Buat Akun JajanKu",
                "Catat warung, kafe, dan jajanan favoritmu sendiri.",
                "Daftar Akun",
                "register-submit",
                this::handleRegister,
                new RouterLink("Sudah punya akun? Masuk di sini", LoginView.class),
                usernameField,
                fullNameField,
                passwordField,
                strengthHint
        );
    }

    private void configureBinder() {
        binder.forField(usernameField)
                .asRequired("Username wajib diisi")
                .bind(RegisterForm::getUsername, RegisterForm::setUsername);
        binder.forField(fullNameField)
                .asRequired("Nama lengkap wajib diisi")
                .bind(RegisterForm::getFullName, RegisterForm::setFullName);
        binder.forField(passwordField)
                .asRequired("Password wajib diisi")
                .withValidator(p -> p.length() >= AuthUseCase.MIN_PASSWORD_LENGTH, "Password minimal 4 karakter")
                .bind(RegisterForm::getPassword, RegisterForm::setPassword);
    }

    private void updateStrength(String value) {
        if (value == null || value.isEmpty()) {
            strengthHint.setText("Minimal 4 karakter.");
        } else if (value.length() < 6) {
            strengthHint.setText("Kekuatan password: Lemah (disarankan 8+ karakter).");
        } else if (value.length() < 8) {
            strengthHint.setText("Kekuatan password: Cukup.");
        } else {
            strengthHint.setText("Kekuatan password: Kuat.");
        }
    }

    private void handleRegister() {
        errorBanner.setVisible(false);
        RegisterForm form = new RegisterForm();
        if (!binder.writeBeanIfValid(form)) {
            return;
        }
        executeAuth(
                () -> authUseCase.register(form.getUsername(), form.getFullName(), form.getPassword()),
                false
        );
    }

    public static class RegisterForm {
        private String username = "";
        private String fullName = "";
        private String password = "";

        public String getUsername() { return username; }
        public void setUsername(String username) { this.username = username; }
        public String getFullName() { return fullName; }
        public void setFullName(String fullName) { this.fullName = fullName; }
        public String getPassword() { return password; }
        public void setPassword(String password) { this.password = password; }
    }
}
