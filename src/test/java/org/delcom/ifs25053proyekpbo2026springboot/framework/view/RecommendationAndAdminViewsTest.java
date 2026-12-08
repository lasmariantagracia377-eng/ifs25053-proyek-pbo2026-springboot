package org.delcom.ifs25053proyekpbo2026springboot.framework.view;

import com.github.mvysny.kaributesting.v10.MockVaadin;
import com.github.mvysny.kaributesting.v10.Routes;
import com.vaadin.flow.component.UI;
import com.vaadin.flow.component.button.Button;
import com.vaadin.flow.component.dialog.Dialog;
import com.vaadin.flow.component.html.H1;
import com.vaadin.flow.component.html.Pre;
import com.vaadin.flow.component.select.Select;
import com.vaadin.flow.server.VaadinService;
import com.vaadin.flow.spring.SpringServlet;
import org.delcom.ifs25053proyekpbo2026springboot.domain.entity.PlaceCategory;
import org.delcom.ifs25053proyekpbo2026springboot.domain.entity.PlaceStatus;
import org.delcom.ifs25053proyekpbo2026springboot.domain.entity.RecommendationMode;
import org.delcom.ifs25053proyekpbo2026springboot.domain.entity.User;
import org.delcom.ifs25053proyekpbo2026springboot.domain.model.PlaceDraft;
import org.delcom.ifs25053proyekpbo2026springboot.framework.auth.AuthSession;
import org.delcom.ifs25053proyekpbo2026springboot.framework.view.component.PlaceCard;
import org.delcom.ifs25053proyekpbo2026springboot.usecase.AuthUseCase;
import org.delcom.ifs25053proyekpbo2026springboot.usecase.PlaceUseCase;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.ApplicationContext;
import org.springframework.test.context.ActiveProfiles;

import java.util.UUID;

import static com.github.mvysny.kaributesting.v10.LocatorJ._click;
import static com.github.mvysny.kaributesting.v10.LocatorJ._find;
import static com.github.mvysny.kaributesting.v10.LocatorJ._get;
import static com.github.mvysny.kaributesting.v10.LocatorJ._setValue;
import static org.assertj.core.api.Assertions.assertThat;

@SpringBootTest
@ActiveProfiles("test")
class RecommendationAndAdminViewsTest {

    @Autowired
    private ApplicationContext applicationContext;

    @Autowired
    private AuthUseCase authUseCase;

    @Autowired
    private PlaceUseCase placeUseCase;

    @Autowired
    private AuthSession authSession;

    private User regularUser;
    private User adminUser;

    @BeforeEach
    void setUp() {
        Routes routes = new Routes().autoDiscoverViews("org.delcom.ifs25053proyekpbo2026springboot.framework.view");
        SpringServlet servlet = new SpringServlet(applicationContext, true);
        MockVaadin.setup(UI::new, servlet);
        routes.register(VaadinService.getCurrent().getContext());

        regularUser = authUseCase.register("usr_" + UUID.randomUUID().toString().substring(0, 8), "Citra", "pass1234");
        placeUseCase.create(regularUser.id(), new PlaceDraft(
                "Soto Medan", PlaceCategory.WARUNG, "Balige", null, 25_000L, "Soto Ayam", "",
                PlaceStatus.WISHLIST, null, true, null, null, false));
        adminUser = authUseCase.login("admin", "admin-test-password");
    }

    @AfterEach
    void tearDown() {
        MockVaadin.tearDown();
    }

    @Test
    void recommendationsFallbackPayloadPreviewAndAdminReadOnlyGuardWork() {
        authSession.login(regularUser, false);
        UI.getCurrent().navigate("recommendations");
        assertThat(_get(H1.class).getText()).isEqualTo("Rekomendasi Makan Hari Ini");

        // Preview data yang dikirim ke AI
        _click(_get(Button.class, spec -> spec.withText("Lihat data yang dikirim ke AI")));
        Dialog previewDialog = _get(Dialog.class);
        assertThat(_get(previewDialog, Pre.class).getText()).contains("Soto Medan").doesNotContain("pass1234");
        _click(_get(previewDialog, Button.class, spec -> spec.withText("Tutup")));

        // Jalankan mode Dari Catatanku (otomatis fallback karena api-key test kosong)
        _click(_get(Button.class, spec -> spec.withText("Cari Rekomendasi")));
        assertThat(_find(Button.class, spec -> spec.withText("Lihat Detail Tempat"))).hasSize(1);

        // Jalankan mode Ide Baru
        _setValue(_get(Select.class, spec -> spec.withLabel("Sumber Pilihan")), RecommendationMode.EXPLORE);
        _click(_get(Button.class, spec -> spec.withText("Cari Rekomendasi")));
        assertThat(_find(Button.class, spec -> spec.withText("Salin Kata Kunci"))).isNotEmpty();

        // Non-admin mencoba buka halaman admin -> ditolak
        UI.getCurrent().navigate("users");
        assertThat(_get(H1.class).getText()).isEqualTo("Akses Ditolak");

        // Login sebagai admin -> bisa memantau users dan tempat user secara read-only
        authSession.login(adminUser, false);
        UI.getCurrent().navigate("users");
        assertThat(_get(H1.class).getText()).isEqualTo("Daftar Pengguna (Read-Only)");

        UI.getCurrent().navigate("users/" + regularUser.id() + "/places");
        assertThat(_get(H1.class).getText()).contains("Citra").contains("Read-Only");
        assertThat(_find(PlaceCard.class)).hasSize(1);
        assertThat(_find(Button.class, spec -> spec.withText("Tandai Dikunjungi"))).isEmpty();
    }
}
