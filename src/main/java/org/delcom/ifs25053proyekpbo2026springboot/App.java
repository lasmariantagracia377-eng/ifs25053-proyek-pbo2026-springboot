package org.delcom.ifs25053proyekpbo2026springboot;

import com.vaadin.flow.component.dependency.StyleSheet;
import com.vaadin.flow.component.page.AppShellConfigurator;
import com.vaadin.flow.component.page.Meta;
import com.vaadin.flow.component.page.Push;
import com.vaadin.flow.router.PageTitle;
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
}
