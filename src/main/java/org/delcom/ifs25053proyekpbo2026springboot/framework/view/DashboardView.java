package org.delcom.ifs25053proyekpbo2026springboot.framework.view;

import com.vaadin.flow.component.html.Div;
import com.vaadin.flow.component.html.H1;
import com.vaadin.flow.router.PageTitle;
import com.vaadin.flow.router.Route;

/**
 * Halaman beranda utama JajanKu.
 */
@Route(value = "", layout = MainLayout.class)
@PageTitle("Beranda - JajanKu")
public class DashboardView extends Div {

    public DashboardView() {
        addClassName(GridStyles.PAGE);
        add(new H1("Beranda JajanKu"));
    }
}
