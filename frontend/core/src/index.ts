export * from "./types";
export * from "./host";

import type { GlimpsePlugin } from "./types";

/**
 * Authoring helper a plugin uses to declare itself. It is a typed identity
 * function: it gives plugin authors editor completion and type-checking while
 * compiling away to nothing at runtime.
 *
 * ```ts
 * export default definePlugin({
 *   id: "example",
 *   mount(el, ctx) { el.textContent = "hello from a plugin"; },
 * });
 * ```
 */
export function definePlugin(plugin: GlimpsePlugin): GlimpsePlugin {
  return plugin;
}
