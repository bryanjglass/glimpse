package com.glimpse.plugin.time;

import com.glimpse.core.plugin.FrontendPluginManifest;
import org.springframework.boot.autoconfigure.AutoConfiguration;
import org.springframework.context.annotation.Bean;

/**
 * Auto-configuration for the time plugin. Having this JAR on the classpath
 * wires in the backend beans and registers the plugin's frontend module with
 * the host — exactly like the example plugin, proving plugins compose.
 */
@AutoConfiguration
public class TimePluginAutoConfiguration {

    @Bean
    public TimeService timeService() {
        return new TimeService();
    }

    @Bean
    public TimeController timeController(TimeService timeService) {
        return new TimeController(timeService);
    }

    @Bean
    public FrontendPluginManifest timePluginManifest() {
        return new FrontendPluginManifest(
                "time",
                "Server Clock",
                "0.1.0",
                "/glimpse/plugins/time/plugin.js");
    }
}
