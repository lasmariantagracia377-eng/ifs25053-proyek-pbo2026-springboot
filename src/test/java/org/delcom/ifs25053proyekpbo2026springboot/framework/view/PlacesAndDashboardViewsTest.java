package org.delcom.ifs25053proyekpbo2026springboot.framework.view;

import com.github.mvysny.kaributesting.v10.MockVaadin;
import com.github.mvysny.kaributesting.v10.Routes;
import com.vaadin.flow.component.UI;
import com.vaadin.flow.component.button.Button;
import com.vaadin.flow.component.combobox.ComboBox;
import com.vaadin.flow.component.dialog.Dialog;
import com.vaadin.flow.component.html.H1;
import com.vaadin.flow.component.textfield.TextField;
import com.vaadin.flow.spring.SpringServlet;
import org.delcom.ifs25053proyekpbo2026springboot.domain.entity.PlaceCategory;
import org.delcom.ifs25053proyekpbo2026springboot.domain.entity.PlaceStatus;
import org.delcom.ifs25053proyekpbo2026springboot.domain.entity.User;
import org.delcom.ifs25053proyekpbo2026springboot.domain.model.PlaceDraft;
import org.delcom.ifs25053proyekpbo2026springboot.framework.auth.AuthSession;
import org.delcom.ifs25053proyekpbo2026springboot.framework.view.component.EmptyState;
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
class PlacesAndDashboardViewsTest {

    @Autowired
    private ApplicationContext applicationContext;

    @Autowired
    private AuthUseCase authUseCase;

    @Autowired
    private PlaceUseCase placeUseCase;

    @Autowired
    private AuthSession authSession;

    private User user;

    @BeforeEach
    void setUp() {
        Routes routes = new Routes().autoDiscoverViews("org.delcom.ifs25053proyekpbo2026springboot.framework.view");
        SpringServlet servlet = new SpringServlet(applicationContext, true);
        MockVaadin.setup(UI::new, servlet);
        routes.register(VaadinServiceAccessor.context());

        user = authUseCase.register("u_" + UUID.randomUUID().toString().substring(0, 8), "Budi Santoso", "pass1234");
        authSession.login(user, false);
    }

    @AfterEach
    void tearDown() {
        MockVaadin.tearDown();
    }

    @Test
    void dashboardQuickCreateAndPlaceListFilterPaginationWork() {
        UI.getCurrent().navigate("");
        assertThat(_get(H1.class).getText()).isEqualTo("Hari ini makan apa?");
        assertThat(_find(EmptyState.class)).hasSize(1);

        // Buat data contoh AI (fallback lokal pada profil test) lalu verifikasi kartu muncul
        _click(_get(Button.class, spec -> spec.withText("Buat Data Contoh AI")));
        assertThat(_find(PlaceCard.class)).hasSize(4);

        // Input cepat minimal nama + kategori lewat PlaceFormDialog
        _click(_get(Button.class, spec -> spec.withText("Catat Tempat Baru")));
        Dialog form = _get(Dialog.class);
        _setValue(_get(form, TextField.class, spec -> spec.withLabel("Nama Tempat")), "Bakso Pak Kumis");
        _setValue(_get(form, ComboBox.class, spec -> spec.withLabel("Kategori")), PlaceCategory.WARUNG);
        _click(_get(form, Button.class, spec -> spec.withText("Simpan Tempat")));

        assertThat(placeUseCase.getStats(user.id()).total()).isEqualTo(5);

        // Tambah 13 tempat lagi untuk menguji pagination 12/halaman
        for (int i = 1; i <= 13; i++) {
            placeUseCase.create(user.id(), new PlaceDraft(
                    "Kafe " + i, PlaceCategory.KAFE, "Balige", null, 20_000L, null, "",
                    PlaceStatus.WISHLIST, null, false, null, null, false));
        }

        UI.getCurrent().navigate("places");
        assertThat(_find(PlaceCard.class)).hasSize(12);
        _click(_get(Button.class, spec -> spec.withText("Muat lebih banyak")));
        assertThat(_find(PlaceCard.class)).hasSize(18);

        // Filter dengan keyword -> muncul 1 kartu lalu tandai sudah dikunjungi
        _setValue(_get(TextField.class, spec -> spec.withLabel("Cari tempat, area, atau menu")), "Pak Kumis");
        assertThat(_find(PlaceCard.class)).hasSize(1);
        _click(_get(Button.class, spec -> spec.withText("Tandai Dikunjungi")));
        Dialog visitedDialog = _get(Dialog.class);
        _click(_get(visitedDialog, Button.class, spec -> spec.withText("Simpan Kunjungan")));

        assertThat(placeUseCase.getStats(user.id()).visited()).isEqualTo(3);
    }

    private static final class VaadinServiceAccessor {
        static com.vaadin.flow.server.VaadinContext context() {
            return com.vaadin.flow.server.VaadinService.getCurrent().getContext();
        }
    }
}
