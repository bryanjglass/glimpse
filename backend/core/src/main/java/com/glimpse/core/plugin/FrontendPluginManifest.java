package com.glimpse.core.plugin;

/**
 * Describes one plugin's frontend contribution.
 *
 * <p>Every plugin JAR contributes one of these as a Spring bean (typically from
 * its auto-configuration). {@code backend-core} collects them all and serves
 * them as JSON at {@code /api/plugins}. The web shell reads that list and
 * dynamically imports each {@link #entry()} module — which is itself served as a
 * static resource straight out of the plugin's JAR.
 *
 * @param id      stable identifier, must match the plugin's frontend {@code id}
 * @param name    human-readable display name
 * @param version plugin version, surfaced to the shell for diagnostics
 * @param entry   URL path of the plugin's compiled ES module, e.g.
 *                {@code /glimpse/plugins/example/plugin.js}
 */
public record FrontendPluginManifest(
        String id,
        String name,
        String version,
        String entry) {
}
