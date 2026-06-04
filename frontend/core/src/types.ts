/**
 * Shared contract between the host shell and the plugins it loads.
 *
 * Everything in this file is compile-time only: it describes the shape of a
 * plugin and the services the host hands to it. The actual wiring happens in
 * {@link ./host.ts}.
 */

/**
 * Services the host exposes to a plugin when it mounts. Extend this as the
 * platform grows (routing, auth, a shared event bus, design-system tokens...).
 */
export interface PluginContext {
  /** Structured logging routed through the host. */
  log(message: string, ...args: unknown[]): void;
  /** Absolute base URL the app is served from, useful for building API calls. */
  readonly baseUrl: string;
}

/**
 * The unit a plugin author exports as the default export of their bundle.
 */
export interface GlimpsePlugin {
  /** Stable identifier, must match the backend manifest id. */
  readonly id: string;
  /**
   * Render the plugin into the supplied element. May optionally return a
   * teardown function the host will call when the plugin is unmounted.
   */
  mount(element: HTMLElement, context: PluginContext): void | (() => void);
}

/**
 * One entry in the manifest the backend serves at `/api/plugins`. The `entry`
 * field is the URL of the plugin's compiled ES module, served straight out of
 * the plugin's JAR.
 */
export interface PluginManifestEntry {
  readonly id: string;
  readonly name: string;
  readonly version: string;
  readonly entry: string;
}
