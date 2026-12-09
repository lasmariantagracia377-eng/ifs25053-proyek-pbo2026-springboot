package org.delcom.ifs25053proyekpbo2026springboot.framework.view;

import com.vaadin.flow.component.Component;
import com.vaadin.flow.component.Key;
import com.vaadin.flow.component.button.Button;
import com.vaadin.flow.component.button.ButtonVariant;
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
import com.vaadin.flow.router.RouterLink;
import org.delcom.ifs25053proyekpbo2026springboot.domain.entity.User;
import org.delcom.ifs25053proyekpbo2026springboot.domain.exception.DomainException;
import org.delcom.ifs25053proyekpbo2026springboot.framework.auth.AuthSession;
import org.delcom.ifs25053proyekpbo2026springboot.usecase.AuthUseCase;

import java.util.function.Supplier;

/**
 * Kerangka bersama untuk halaman autentikasi (masuk dan pendaftaran akun).
 */
public abstract class AbstractAuthView extends Main implements BeforeEnterObserver {

    protected final AuthUseCase authUseCase;
    protected final AuthSession authSession;

    protected final TextField usernameField = new TextField("Username");
    protected final PasswordField passwordField = new PasswordField("Password");
    protected final Div errorBanner = new Div();

    protected AbstractAuthView(AuthUseCase authUseCase, AuthSession authSession) {
        this.authUseCase = authUseCase;
        this.authSession = authSession;

        addClassName(GridStyles.AUTH_SHELL);
        errorBanner.addClassNames(GridStyles.NOTICE, GridStyles.NOTICE_ERROR);
        errorBanner.setVisible(false);
    }

    @Override
    public void beforeEnter(BeforeEnterEvent event) {
        if (authSession.isLoggedIn()) {
            event.forwardTo("");
        }
    }

    /**
     * Mengatur id, lebar penuh, placeholder, dan indikator wajib pada field username dan password.
     */
    protected void configureAuthFields(String usernameId, String passwordId, boolean requiredIndicator) {
        usernameField.setId(usernameId);
        usernameField.setWidthFull();
        usernameField.setPlaceholder("contoh: rani.putri");

        passwordField.setId(passwordId);
        passwordField.setWidthFull();

        if (requiredIndicator) {
            usernameField.setRequiredIndicatorVisible(true);
            passwordField.setRequiredIndicatorVisible(true);
        }
    }

    /**
     * Menyusun kartu autentikasi dengan logo, judul, banner error, field formulir, tombol kirim, dan tautan navigasi.
     */
    protected void buildAuthCard(
            String titleText,
            String subtitleText,
            String submitText,
            String submitId,
            Runnable onSubmit,
            RouterLink alternateLink,
            Component... formFields
    ) {
        Image logo = new Image("icons/favicon.svg", "Logo JajanKu");
        logo.setWidth("32px");
        logo.setHeight("32px");

        H1 title = new H1(titleText);
        Paragraph subtitle = new Paragraph(subtitleText);
        subtitle.addClassName(GridStyles.MUTED);

        Button submit = new Button(submitText, e -> onSubmit.run());
        submit.setId(submitId);
        submit.addThemeVariants(ButtonVariant.LUMO_PRIMARY);
        submit.setWidthFull();
        submit.addClickShortcut(Key.ENTER);

        VerticalLayout card = new VerticalLayout();
        card.add(logo, title, subtitle, errorBanner);
        card.add(formFields);
        card.add(submit, alternateLink);
        card.addClassName(GridStyles.AUTH_CARD);
        card.setPadding(false);
        card.setSpacing(true);
        add(card);
    }

    /**
     * Menjalankan aksi autentikasi, menyimpan sesi jika berhasil, atau menampilkan pesan error domain.
     */
    protected void executeAuth(Supplier<User> action, boolean remember) {
        errorBanner.setVisible(false);
        try {
            User user = action.get();
            authSession.login(user, remember);
            getUI().ifPresent(ui -> ui.navigate(""));
        } catch (DomainException ex) {
            errorBanner.setText(ex.getMessage());
            errorBanner.setVisible(true);
        }
    }
}
