package org.delcom.ifs25053proyekpbo2026springboot.framework.view;

import com.vaadin.flow.component.page.LoadingIndicatorConfiguration;
import com.vaadin.flow.server.ServiceInitEvent;
import com.vaadin.flow.server.VaadinServiceInitListener;
import org.springframework.stereotype.Component;

/**
 * Mengatur indikator pemuatan Vaadin agar segera merespons saat navigasi atau aksi berlangsung.
 */
@Component
public class LoadingIndicatorInitListener implements VaadinServiceInitListener {

    @Override
    public void serviceInit(ServiceInitEvent event) {
        event.getSource().addUIInitListener(uiEvent -> {
            LoadingIndicatorConfiguration conf = uiEvent.getUI().getLoadingIndicatorConfiguration();
            conf.setApplyDefaultTheme(true);
            conf.setFirstDelay(150);
            uiEvent.getUI().getPage().executeJs(
                    "const el = document.querySelector('vaadin-connection-indicator');"
                    + "if (el) { el.setAttribute('role', 'region'); el.setAttribute('aria-label', 'Status koneksi'); }"
            );
        });
    }
}
