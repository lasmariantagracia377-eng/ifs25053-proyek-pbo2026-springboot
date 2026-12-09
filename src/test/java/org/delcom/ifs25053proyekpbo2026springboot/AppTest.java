package org.delcom.ifs25053proyekpbo2026springboot;

import com.vaadin.flow.server.AppShellSettings;
import org.junit.jupiter.api.Test;

import java.util.concurrent.atomic.AtomicBoolean;

import static org.assertj.core.api.Assertions.assertThat;

class AppTest {

    @Test
    void mainLoadsDotEnvAndInvokesLauncher() {
        App.Launcher original = App.launcher;
        AtomicBoolean called = new AtomicBoolean(false);
        try {
            App app = new App();
            app.configurePage(new AppShellSettings());
            App.launcher = (source, args) -> {
                assertThat(source).isEqualTo(App.class);
                assertThat(args).containsExactly("--test");
                called.set(true);
            };
            App.main(new String[]{"--test"});
            assertThat(called).isTrue();
        } finally {
            App.launcher = original;
        }
    }
}
