package com.glimpse.plugin.example;

import com.glimpse.core.plugin.FrontendPluginManifest;
import org.springframework.boot.autoconfigure.AutoConfiguration;
import org.springframework.context.annotation.Bean;

/**
 * Auto-configuration for the example plugin.
 *
 * <p>Because it is listed in this JAR's
 * {@code META-INF/spring/...AutoConfiguration.imports}, simply having the plugin
 * JAR on the classpath wires in:
 * <ul>
 *   <li>the backend {@link ExampleService} and {@link ExampleController}, and</li>
 *   <li>a {@link FrontendPluginManifest} telling the shell where to find this
 *       plugin's compiled UI module — which is served straight out of this same
 *       JAR.</li>
 * </ul>
 */
@AutoConfiguration
public class ExamplePluginAutoConfiguration {

    @Bean
    public ExampleService exampleService() {
        return new ExampleService();
    }

    @Bean
    public ExampleController exampleController(ExampleService exampleService) {
        return new ExampleController(exampleService);
    }

    @Bean
    public FrontendPluginManifest examplePluginManifest() {
        return new FrontendPluginManifest(
                "example",
                "Example Plugin",
                "0.1.0",
                "/glimpse/plugins/example/plugin.js");
    }
}
