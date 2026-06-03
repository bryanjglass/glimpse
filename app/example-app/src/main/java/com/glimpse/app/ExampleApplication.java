package com.glimpse.app;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;

/**
 * Example Glimpse application.
 *
 * <p>It contains no controllers or services of its own. Everything it serves —
 * the web shell, the plugin manifest endpoint, the example plugin's API and its
 * UI — arrives via auto-configuration from the {@code backend-core} and
 * {@code plugins:example} JARs on the classpath. To add or remove a feature,
 * change the dependency list in {@code build.gradle.kts}.
 */
@SpringBootApplication
public class ExampleApplication {

    public static void main(String[] args) {
        SpringApplication.run(ExampleApplication.class, args);
    }
}
