package com.glimpse.core;

import java.util.List;

import com.glimpse.core.plugin.FrontendPluginManifest;
import com.glimpse.core.web.PluginManifestController;
import org.springframework.boot.autoconfigure.AutoConfiguration;
import org.springframework.boot.autoconfigure.condition.ConditionalOnWebApplication;
import org.springframework.context.annotation.Bean;

/**
 * Auto-configuration for the Glimpse plugin host.
 *
 * <p>Registered via {@code META-INF/spring/...AutoConfiguration.imports}, so it
 * activates automatically for any Spring Boot app that has {@code backend-core}
 * on its classpath — no {@code @Import} or component scanning required.
 *
 * <p>It wires up the controller that exposes installed plugins to the shell.
 * Static assets (the shell itself, plus each plugin's compiled JS) are served by
 * Spring Boot's default resource handlers from {@code classpath:/static/} and
 * {@code classpath:/META-INF/resources/}, so no explicit resource configuration
 * is needed here.
 */
@AutoConfiguration
@ConditionalOnWebApplication(type = ConditionalOnWebApplication.Type.SERVLET)
public class GlimpseCoreAutoConfiguration {

    /**
     * @param manifests every {@link FrontendPluginManifest} bean contributed by
     *                  plugins on the classpath; Spring injects an empty list
     *                  when none are present.
     */
    @Bean
    public PluginManifestController pluginManifestController(List<FrontendPluginManifest> manifests) {
        return new PluginManifestController(manifests);
    }
}
