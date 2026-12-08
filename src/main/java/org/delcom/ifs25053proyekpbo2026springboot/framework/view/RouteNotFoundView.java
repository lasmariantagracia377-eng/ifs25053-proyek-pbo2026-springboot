package org.delcom.ifs25053proyekpbo2026springboot.framework.view;

import com.vaadin.flow.component.html.H1;
import com.vaadin.flow.component.html.Main;
import com.vaadin.flow.component.html.Paragraph;
import com.vaadin.flow.component.orderedlayout.VerticalLayout;
import com.vaadin.flow.router.BeforeEnterEvent;
import com.vaadin.flow.router.ErrorParameter;
import com.vaadin.flow.router.HasErrorParameter;
import com.vaadin.flow.router.NotFoundException;
import com.vaadin.flow.router.PageTitle;
import com.vaadin.flow.router.RouterLink;
import jakarta.servlet.http.HttpServletResponse;

/**
 * Halaman 404 ketika rute tidak ditemukan.
 */
@PageTitle("Halaman Tidak Ditemukan - JajanKu")
public class RouteNotFoundView extends Main implements HasErrorParameter<NotFoundException> {

    public RouteNotFoundView() {
        addClassName(GridStyles.AUTH_SHELL);
        H1 title = new H1("Halaman Tidak Ditemukan");
        Paragraph info = new Paragraph("Alamat yang kamu buka tidak tersedia di JajanKu.");
        info.addClassName(GridStyles.MUTED);
        RouterLink backLink = new RouterLink("Kembali ke Beranda", DashboardView.class);

        VerticalLayout card = new VerticalLayout(title, info, backLink);
        card.addClassName(GridStyles.AUTH_CARD);
        card.setPadding(false);
        add(card);
    }

    @Override
    public int setErrorParameter(BeforeEnterEvent event, ErrorParameter<NotFoundException> parameter) {
        return HttpServletResponse.SC_NOT_FOUND;
    }
}
