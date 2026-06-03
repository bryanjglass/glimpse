import { defineConfig } from "vite";

// A plugin frontend is built in library mode to a SINGLE, self-contained ES
// module with a stable filename (`plugin.js`). frontend-core is bundled in
// rather than externalized, so the host can `import()` this file directly off
// the classpath with no import map or shared-module plumbing.
export default defineConfig({
  build: {
    lib: {
      entry: "src/index.ts",
      formats: ["es"],
      fileName: () => "plugin.js",
    },
    emptyOutDir: true,
  },
});
