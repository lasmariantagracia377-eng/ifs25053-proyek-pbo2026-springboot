package org.delcom.ifs25053proyekpbo2026springboot.framework.view;

import com.vaadin.flow.component.Key;
import com.vaadin.flow.component.button.Button;
import com.vaadin.flow.component.button.ButtonVariant;
import com.vaadin.flow.component.html.Div;
import com.vaadin.flow.component.html.H1;
import com.vaadin.flow.component.html.Image;
import com.vaadin.flow.component.html.Main;
import com.vaadin.flow.component.html.Paragraph;
import com.vaadin.flow.component.html.Span;
import com.vaadin.flow.component.orderedlayout.VerticalLayout;
import com.vaadin.flow.component.textfield.PasswordField;
import com.vaadin.flow.component.textfield.TextField;
import com.vaadin.flow.data.binder.Binder;
import com.vaadin.flow.data.value.ValueChangeMode;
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
 * Halaman pendaftaran akun baru JajanKu.
 */
@Route("register")
@PageTitle("Daftar Akun - JajanKu")
public class RegisterView extends Main implements BeforeEnterObserver {

    private final AuthUseCase authUseCase;
    private final AuthSession authSession;

    private final TextField usernameField = new TextField("Username");
    private final TextField fullNameField = new TextField("Nama Lengkap");
    private final PasswordField passwordField = new PasswordField("Password");
    private final Span strengthHint = new Span("Minimal 4 karakter.");
    private final Div errorBanner = new Div();
    private final Binder<RegisterForm> binder = new Binder<>(RegisterForm.class);

    public RegisterView(AuthUseCase authUseCase, AuthSession authSession) {
        this.authUseCase = authUseCase;
        this.authSession = authSession;

        addClassName(GridStyles.AUTH_SHELL);

        Image logo = new Image("icons/favicon.svg", "Logo JajanKu");
        logo.setWidth("32px");
        logo.setHeight("32px");

        H1 title = new H1("Buat Akun JajanKu");
        Paragraph subtitle = new Paragraph("Catat warung, kafe, dan jajanan favoritmu sendiri.");
        subtitle.addClassName(GridStyles.MUTED);

        usernameField.setId("register-username");
        usernameField.setWidthFull();
        usernameField.setPlaceholder("contoh: rani.putri");
        fullNameField.setId("register-fullname");
        fullNameField.setWidthFull();
        fullNameField.setPlaceholder("Nama panggilan atau lengkap");


        passwordField.setId("register-password");   
        passwordField.setWidthFull();
        passwordField.setValueChangeMode(ValueChangeMode.EAGER);
        passwordField.addValueChangeListener(e -> updateStrength(e.getValue()));
        strengthHint.addClassName(GridStyles.STRENGTH);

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

        errorBanner.addClassNames(GridStyles.NOTICE, GridStyles.NOTICE_ERROR);
        errorBanner.setVisible(false);

        Button submit = new Button("Daftar Akun", e -> handleRegister());
        submit.setId("register-submit");
        submit.addThemeVariants(ButtonVariant.LUMO_PRIMARY);
        submit.setWidthFull();
        submit.addClickShortcut(Key.ENTER);

        RouterLink loginLink = new RouterLink("Sudah punya akun? Masuk di sini", LoginView.class);

        VerticalLayout card = new VerticalLayout(
                logo, title, subtitle, errorBanner,
                usernameField, fullNameField, passwordField, strengthHint, submit, loginLink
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
        try {
            User created = authUseCase.register(form.getUsername(), form.getFullName(), form.getPassword());
            authSession.login(created, false);
            getUI().ifPresent(ui -> ui.navigate(""));
        } catch (DomainException ex) {
            errorBanner.setText(ex.getMessage());
            errorBanner.setVisible(true);
        }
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
