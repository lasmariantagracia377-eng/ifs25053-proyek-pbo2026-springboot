package org.delcom.ifs25053proyekpbo2026springboot;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;

/**
 * Titik masuk utama aplikasi JajanKu.
 */
@SpringBootApplication
public class App {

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
