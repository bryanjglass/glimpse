import type {
  GlimpsePlugin,
  PluginContext,
  PluginManifestEntry,
} from "./types";

export interface PluginHostOptions {
  /** Element every plugin gets its own child section appended to. */
  root: HTMLElement;
  /** Where to fetch the plugin manifest from. Defaults to `/api/plugins`. */
  manifestUrl?: string;
  /** Lets the embedder override or extend the context handed to plugins. */
  context?: Partial<PluginContext>;
  /**
   * Overrides how a plugin's module is loaded. Defaults to importing
   * `entry.entry` — the production URL served from the plugin's JAR.
   *
   * The dev server uses this to load plugin code from workspace source instead,
   * so Vite can hot-reload it. Discovery (the manifest) is unchanged either way.
   */
  loadModule?: (entry: PluginManifestEntry) => Promise<PluginModule>;
}

/** Shape of a plugin's ES module: a default-exported {@link GlimpsePlugin}. */
export interface PluginModule {
  default?: GlimpsePlugin;
}

export interface LoadedPlugin {
  manifest: PluginManifestEntry;
  plugin: GlimpsePlugin;
  /** Teardown returned by the plugin's `mount`, if any. */
  dispose?: () => void;
}

/**
 * Boot the plugin host:
 *   1. Ask the backend which plugins are installed (it knows because each
 *      plugin JAR contributes a manifest bean via Spring auto-configuration).
 *   2. Dynamically import every plugin's compiled ES module, served from its
 *      own JAR on the classpath.
 *   3. Mount each plugin into its own container.
 *
 * Nothing about a plugin is known at the shell's build time — the shell is
 * built once and discovers plugins purely at runtime, mirroring how the
 * backend discovers them via the classpath.
 */
export async function createPluginHost(
  options: PluginHostOptions,
): Promise<LoadedPlugin[]> {
  const manifestUrl = options.manifestUrl ?? "/api/plugins";

  const context: PluginContext = {
    baseUrl: window.location.origin,
    log: (message, ...args) => console.log("[glimpse]", message, ...args),
    ...options.context,
  };

  const response = await fetch(manifestUrl);
  if (!response.ok) {
    throw new Error(
      `Failed to load plugin manifest from ${manifestUrl}: ${response.status}`,
    );
  }
  const manifest = (await response.json()) as PluginManifestEntry[];

  const loadModule =
    options.loadModule ??
    // @vite-ignore: the URL is only known at runtime and is served by the
    // plugin's JAR, so it must not be resolved/bundled at build time.
    ((entry: PluginManifestEntry) =>
      import(/* @vite-ignore */ entry.entry) as Promise<PluginModule>);

  const loaded: LoadedPlugin[] = [];
  for (const entry of manifest) {
    try {
      const module = await loadModule(entry);
      const plugin = module.default;
      if (!plugin || typeof plugin.mount !== "function") {
        context.log(`Skipping ${entry.id}: module has no default GlimpsePlugin export`);
        continue;
      }

      const container = document.createElement("section");
      container.className = "glimpse-plugin";
      container.dataset.pluginId = plugin.id;
      options.root.appendChild(container);

      const dispose = plugin.mount(container, context);
      loaded.push({
        manifest: entry,
        plugin,
        dispose: typeof dispose === "function" ? dispose : undefined,
      });
      context.log(`Mounted plugin "${entry.id}" (${entry.version})`);
    } catch (error) {
      context.log(`Failed to load plugin "${entry.id}"`, error);
    }
  }

  return loaded;
}
