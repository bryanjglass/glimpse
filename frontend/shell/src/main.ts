import {
  createPluginHost,
  type GlimpsePlugin,
  type PluginManifestEntry,
} from "@glimpse/frontend-core";
import "./style.css";

const root = document.getElementById("glimpse-plugins");
if (!root) {
  throw new Error("Missing #glimpse-plugins mount point");
}

// --- Dev-only plugin loading ------------------------------------------------
// In production the host imports each plugin's compiled `plugin.js` straight
// from its JAR (the manifest `entry` URL). In dev we instead load the plugin's
// TypeScript source through Vite so edits hot-reload. Discovery is identical:
// the list of plugins still comes from the backend's /api/plugins.
//
// `import.meta.glob` is evaluated by Vite at dev time and expands to a lazy
// import map keyed by source path, scoped to the monorepo's plugin packages.
const devPluginSources = import.meta.env.DEV
  ? import.meta.glob<{ default: GlimpsePlugin }>(
      "../../../plugins/*/frontend/src/index.ts",
    )
  : {};

const devLoaderById = new Map<
  string,
  () => Promise<{ default?: GlimpsePlugin }>
>();
for (const [path, loader] of Object.entries(devPluginSources)) {
  const match = path.match(/\/plugins\/([^/]+)\/frontend\//);
  if (match) {
    devLoaderById.set(match[1], loader);
  }
}

function devLoadModule(entry: PluginManifestEntry) {
  const loader = devLoaderById.get(entry.id);
  if (!loader) {
    throw new Error(
      `No workspace source found for plugin "${entry.id}". ` +
        `Expected plugins/${entry.id}/frontend/src/index.ts`,
    );
  }
  return loader();
}
// ---------------------------------------------------------------------------

createPluginHost({
  root,
  loadModule: import.meta.env.DEV ? devLoadModule : undefined,
})
  .then((loaded) => {
    if (loaded.length === 0) {
      root.innerHTML =
        '<p class="glimpse-empty">No plugins installed. Add a plugin JAR to the classpath and reload.</p>';
    }
  })
  .catch((error) => {
    root.innerHTML = `<pre class="glimpse-error">${String(error)}</pre>`;
  });
