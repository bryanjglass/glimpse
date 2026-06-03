import { defineConfig } from "vite";

// The shell is a normal Vite app build (index.html + hashed assets). Its output
// is copied into backend-core's static resources, so Spring Boot serves it as
// the application's welcome page at `/`.
export default defineConfig({
  base: "/",
  build: {
    outDir: "dist",
    emptyOutDir: true,
  },
});
