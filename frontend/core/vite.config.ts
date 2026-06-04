import { defineConfig } from "vite";

// frontend-core is published as a small ES-module library. It is consumed at
// build time by the shell (for the host runtime) and by every plugin (for the
// `definePlugin` authoring helper and shared types).
export default defineConfig({
  build: {
    lib: {
      entry: "src/index.ts",
      formats: ["es"],
      fileName: () => "glimpse-frontend-core.js",
    },
    // The library is intentionally dependency-free, so nothing is externalized.
    emptyOutDir: true,
  },
});
