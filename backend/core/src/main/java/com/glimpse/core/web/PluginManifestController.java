package com.glimpse.core.web;

import java.util.List;

import com.glimpse.core.plugin.FrontendPluginManifest;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * Serves the list of installed frontend plugins to the web shell.
 *
 * <p>The list is assembled from every {@link FrontendPluginManifest} bean on the
 * classpath, so it grows automatically as plugin JARs are added — no central
 * registry to edit.
 */
@RestController
@RequestMapping("/api/plugins")
public class PluginManifestController {

    private final List<FrontendPluginManifest> plugins;

    public PluginManifestController(List<FrontendPluginManifest> plugins) {
        this.plugins = List.copyOf(plugins);
    }

    @GetMapping
    public List<FrontendPluginManifest> list() {
        return plugins;
    }
}
