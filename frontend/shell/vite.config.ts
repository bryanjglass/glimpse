import { defineConfig, searchForWorkspaceRoot } from "vite";

// The shell is a normal Vite app build (index.html + hashed assets). Its output
// is copied into backend-core's static resources, so Spring Boot serves it as
// the application's welcome page at `/`.
//
// In dev (`vite`), the dev server runs on :5173 with HMR and proxies API and
// plugin-asset calls to the Spring Boot backend on :8080, so the same-origin
// fetches in the app work without CORS. Plugin UIs are loaded from workspace
// source (see src/main.ts), which is why the monorepo root must be allowed.
export default defineConfig({
  base: "/",
  build: {
    outDir: "dist",
    emptyOutDir: true,
  },
  server: {
    port: 5173,
    proxy: {
      "/api": "http://localhost:8080",
      "/glimpse": "http://localhost:8080",
    },
    fs: {
      // Permit serving plugin sources that live outside the shell package.
      allow: [searchForWorkspaceRoot(process.cwd())],
    },
  },
});
