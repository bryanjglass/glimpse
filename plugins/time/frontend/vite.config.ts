import { defineConfig } from "vite";

// Library build → a single self-contained `plugin.js`, same as every plugin.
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
