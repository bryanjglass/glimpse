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

/** A currently-mounted plugin, tracked so it can be hot-swapped in dev. */
interface MountedPlugin {
  container: HTMLElement;
  context: PluginContext;
  plugin: GlimpsePlugin;
  dispose?: () => void;
}

// Registry of live plugin instances, keyed by plugin id. In dev, the shell and
// every plugin import the same @glimpse/frontend-core module instance, so this
// is a shared singleton that acceptPluginUpdate() can reach into to remount a
// plugin in place. In prod it is simply populated once at startup.
const mountedPlugins = new Map<string, MountedPlugin>();

/** Mount a plugin into its container and record it in the registry. */
function mountPlugin(instance: MountedPlugin): void {
  const dispose = instance.plugin.mount(instance.container, instance.context);
  instance.dispose = typeof dispose === "function" ? dispose : undefined;
  mountedPlugins.set(instance.plugin.id, instance);
}

/**
 * Hot-swap a plugin in place, without a full page reload.
 *
 * Called from a plugin module's own `import.meta.hot.accept` handler during
 * development: it tears down the running instance and re-mounts the updated
 * plugin into the same container with the same context. No-op if the plugin
 * isn't currently mounted (a normal load will pick it up instead).
 */
export function acceptPluginUpdate(next: GlimpsePlugin | undefined): void {
  if (!next) {
    return;
  }
  const instance = mountedPlugins.get(next.id);
  if (!instance) {
    return;
  }
  instance.context.log(`Hot-swapping plugin "${next.id}"`);
  instance.dispose?.();
  instance.container.replaceChildren();
  instance.plugin = next;
  mountPlugin(instance);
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

      const instance: MountedPlugin = { container, context, plugin };
      mountPlugin(instance);
      loaded.push({
        manifest: entry,
        plugin,
        get dispose() {
          return instance.dispose;
        },
      });
      context.log(`Mounted plugin "${entry.id}" (${entry.version})`);
    } catch (error) {
      context.log(`Failed to load plugin "${entry.id}"`, error);
    }
  }

  return loaded;
}
