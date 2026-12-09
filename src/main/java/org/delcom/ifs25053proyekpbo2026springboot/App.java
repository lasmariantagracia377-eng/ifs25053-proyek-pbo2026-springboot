package org.delcom.ifs25053proyekpbo2026springboot;

import com.vaadin.flow.component.dependency.StyleSheet;
import com.vaadin.flow.component.page.AppShellConfigurator;
import com.vaadin.flow.component.page.Inline;
import com.vaadin.flow.component.page.Meta;
import com.vaadin.flow.component.page.Push;
import com.vaadin.flow.router.PageTitle;
import com.vaadin.flow.server.AppShellSettings;
import com.vaadin.flow.theme.lumo.Lumo;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;

/**
 * Titik masuk utama aplikasi JajanKu.
 */
@SpringBootApplication
@StyleSheet(Lumo.STYLESHEET)
@StyleSheet("styles.css")
@Push
@PageTitle("JajanKu - Catatan Tempat Makan")
@Meta(name = "viewport", content = "width=device-width, initial-scale=1")
@Meta(name = "description", content = "JajanKu adalah aplikasi catatan tempat makan favorit, wishlist kuliner, dan rekomendasi menu berbasis AI.")
public class App implements AppShellConfigurator {

    static Launcher launcher = SpringApplication::run;

    @FunctionalInterface
    interface Launcher {
        void run(Class<?> source, String[] args);
    }

    public static void main(String[] args) {
        DotEnv.load();
        launcher.run(App.class, args);
    }
    
    @Override
    public void configurePage(AppShellSettings settings) {
        settings.addFavIcon("icon", "icons/icon.png", "192x192");
        settings.addLink("icon", "icons/favicon.svg");
        settings.addInlineWithContents(
                Inline.Position.APPEND,
                """
                (function () {
                    const mark = () => {
                        const el = document.querySelector('vaadin-connection-indicator');
                        if (el && !el.hasAttribute('role')) {
                            el.setAttribute('role', 'region');
                            el.setAttribute('aria-label', 'Status koneksi');
                        }
                    };
                    const observeBody = () => {
                        mark();
                        if (document.body) {
                            new MutationObserver(mark).observe(document.body, { childList: true });
                        }
                    };
                    if (document.readyState === 'loading') {
                        document.addEventListener('DOMContentLoaded', observeBody);
                    } else {
                        observeBody();
                    }
                })();
                """,
                Inline.Wrapping.JAVASCRIPT
        );
    }
}
