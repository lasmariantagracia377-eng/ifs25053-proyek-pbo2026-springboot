package org.delcom.ifs25053proyekpbo2026springboot.framework.view;

import com.github.mvysny.kaributesting.v10.MockVaadin;
import com.github.mvysny.kaributesting.v10.Routes;
import com.vaadin.flow.component.UI;
import com.vaadin.flow.component.button.Button;
import com.vaadin.flow.component.html.H1;
import com.vaadin.flow.component.textfield.PasswordField;
import com.vaadin.flow.component.textfield.TextField;
import com.vaadin.flow.server.VaadinService;
import com.vaadin.flow.spring.SpringServlet;
import org.delcom.ifs25053proyekpbo2026springboot.framework.auth.AuthSession;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.ApplicationContext;
import org.springframework.test.context.ActiveProfiles;

import static com.github.mvysny.kaributesting.v10.LocatorJ._click;
import static com.github.mvysny.kaributesting.v10.LocatorJ._get;
import static com.github.mvysny.kaributesting.v10.LocatorJ._setValue;
import static org.assertj.core.api.Assertions.assertThat;

@SpringBootTest
@ActiveProfiles("test")
class AuthAndProfileViewsTest {

    @Autowired
    private ApplicationContext applicationContext;

    @Autowired
    private AuthSession authSession;

    @BeforeEach
    void setUp() {
        Routes routes = new Routes().autoDiscoverViews("org.delcom.ifs25053proyekpbo2026springboot.framework.view");
        SpringServlet servlet = new SpringServlet(applicationContext, true);
        MockVaadin.setup(UI::new, servlet);
        routes.register(VaadinService.getCurrent().getContext());
    }

    @AfterEach
    void tearDown() {
        MockVaadin.tearDown();
    }

    @Test
    void unauthenticatedRedirectsToLoginAndRegisterLogsInAndUpdatesProfile() {
        UI.getCurrent().navigate("profile");
        assertThat(_get(H1.class).getText()).isEqualTo("Masuk ke JajanKu");

        UI.getCurrent().navigate("register");
        assertThat(_get(H1.class).getText()).isEqualTo("Buat Akun JajanKu");

        _setValue(_get(TextField.class, spec -> spec.withLabel("Username")), "rani.karibu");
        _setValue(_get(TextField.class, spec -> spec.withLabel("Nama Lengkap")), "Rani Karibu");
        _setValue(_get(PasswordField.class, spec -> spec.withLabel("Password")), "secret123");
        _click(_get(Button.class, spec -> spec.withText("Daftar Akun")));

        assertThat(authSession.isLoggedIn()).isTrue();
        assertThat(_get(H1.class).getText()).isEqualTo("Hari ini makan apa?");

        UI.getCurrent().navigate("profile");
        assertThat(_get(H1.class).getText()).isEqualTo("Profil Saya");
        _setValue(_get(TextField.class, spec -> spec.withLabel("Nama Lengkap")), "Rani Terupdate");
        _click(_get(Button.class, spec -> spec.withText("Simpan Profil")));
        assertThat(authSession.getCurrentUser().orElseThrow().fullName()).isEqualTo("Rani Terupdate");

        _click(_get(Button.class, spec -> spec.withText("Keluar")));
        assertThat(authSession.isLoggedIn()).isFalse();
        assertThat(_get(H1.class).getText()).isEqualTo("Masuk ke JajanKu");
    }
}
