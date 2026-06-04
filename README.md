# Glimpse

A skeleton for a **plugin-based Spring Boot application where a single plugin
JAR carries both its backend (controllers/services) and its frontend (compiled
JS/CSS).** Drop the JAR on the classpath and the application gains an API *and*
the UI that drives it — no frontend rebuild, no central registry to edit.

It mirrors the backend's Spring Boot auto-configuration model on the frontend:
the host discovers plugins at **runtime** from the classpath, exactly the way
Spring discovers auto-configurations.

```
┌──────────────────────────────────────────────────────────────────┐
│  example-app  (Spring Boot fat JAR, embedded server)               │
│                                                                    │
│   depends on ──▶ backend-core ──▶ serves the web shell at /        │
│                    │               serves GET /api/plugins         │
│                    │                                               │
│   depends on ──▶ example plugin (ONE jar) ─┬─ /api/example/**      │
│                                            └─ /glimpse/plugins/...  │
│                                               example/plugin.js     │
└──────────────────────────────────────────────────────────────────┘

Runtime flow:
  browser → GET /            → shell (from backend-core jar)
          → GET /api/plugins → [{ id, name, version, entry }]   (auto-discovered)
          → import(entry)    → plugin.js (from the plugin jar)
          → mount()          → plugin UI calls GET /api/example/ping (same jar)
```

## Modules

| Module | Type | What it is |
| --- | --- | --- |
| `backend/core` | Gradle `java-library` JAR | The plugin **host**: `/api/plugins` endpoint + the bundled web **shell** served at `/`. |
| `frontend/core` (`@glimpse/frontend-core`) | pnpm/Vite library | The host runtime (`createPluginHost`) and the plugin authoring API (`definePlugin`) + shared TS types. |
| `frontend/shell` (`@glimpse/shell`) | pnpm/Vite app | The host HTML page. Built and bundled into `backend-core`'s static resources. |
| `plugins/example` | Gradle `java-library` JAR | An example plugin: backend controller/service **+** its compiled frontend, all in **one JAR**. |
| `plugins/example/frontend` (`@glimpse/plugin-example-frontend`) | pnpm/Vite library | The example plugin's UI, built to a single self-contained `plugin.js`. |
| `plugins/time` | Gradle `java-library` JAR | A second plugin (a server-synced live clock), to show plugins compose. |
| `plugins/time/frontend` (`@glimpse/plugin-time-frontend`) | pnpm/Vite library | The time plugin's UI module. |
| `app/example-app` | Spring Boot fat JAR | The deliverable app. Selects `core` + both plugins and packages an executable JAR with an embedded server. |

```
glimpse/
├── settings.gradle.kts          # Gradle modules
├── build.gradle.kts             # Java conventions + hermetic Node/pnpm + frontend build tasks
├── buildSrc/                     # glimpse.plugin-module convention plugin
├── gradle/libs.versions.toml    # version catalog (Spring Boot 4.0.6)
├── pnpm-workspace.yaml          # frontend workspace
├── backend/core/                # host: java + (bundled) shell assets
├── frontend/core/               # @glimpse/frontend-core  (host runtime + authoring API)
├── frontend/shell/              # @glimpse/shell          (host page)
├── plugins/example/             # one module → one JAR (backend + frontend)
│   ├── src/main/java/...        #   controllers + services + auto-config
│   └── frontend/                #   @glimpse/plugin-example-frontend
└── app/example-app/             # Spring Boot fat JAR that composes them
```

## How the two plugin systems connect

**Backend (unchanged from a normal Spring Boot plugin):** each plugin JAR lists
its `@AutoConfiguration` class in
`META-INF/spring/org.springframework.boot.autoconfigure.AutoConfiguration.imports`.
Having the JAR on the classpath wires in its beans.

**Frontend (the new part):** the plugin's auto-configuration also contributes a
`FrontendPluginManifest` bean describing where its UI module lives:

```java
@Bean
FrontendPluginManifest examplePluginManifest() {
    return new FrontendPluginManifest(
        "example", "Example Plugin", "0.1.0",
        "/glimpse/plugins/example/plugin.js");   // served from THIS jar
}
```

`backend-core` collects every such bean and serves the list at `/api/plugins`.
The shell fetches that list and `import()`s each `entry` URL. Those URLs resolve
to static resources packed under `META-INF/resources/...` **inside the plugin's
own JAR**, which Spring Boot serves automatically. So the frontend extends itself
by the same "put a JAR on the classpath" action as the backend.

**The single-JAR trick** lives in each plugin's `build.gradle.kts`: a Gradle
task runs the plugin's Vite build, then copies the output into the JAR's
resources before packaging:

```
buildPluginFrontend (pnpm … build) → copyPluginFrontend → META-INF/resources/glimpse/plugins/example/plugin.js
                                                         → processResources → jar
```

The consuming app needs **no pnpm at all** — the assets are already inside the
dependency JARs.

## Prerequisites

- **JDK 25** (the configured default). No local JDK 25? See *Java version* below.
- The Gradle wrapper (`./gradlew`) pins Gradle 9.5.1; no system Gradle needed.
- **No Node or pnpm required to build.** The build is hermetic: the
  [node-gradle](https://github.com/node-gradle/gradle-node-plugin) plugin
  downloads a pinned Node and pnpm into `.gradle/` and runs them with absolute
  paths, so it never depends on a system install or your shell/IDE `PATH`.
  (Node + pnpm via `corepack` are only needed for the optional `pnpm dev` HMR
  loop below.)

## Build & run

```bash
# Build everything and produce the runnable fat JAR. Gradle downloads Node/pnpm
# on first run, drives the Vite builds, and bundles the assets into the JARs.
./gradlew :app:example-app:bootJar

# Run it.
java -jar app/example-app/build/libs/example-app.jar
#   or: ./gradlew :app:example-app:bootRun
```

Then open <http://localhost:8080> — the shell loads, discovers the example
plugin, imports its JS from the plugin JAR, and mounts a widget that calls the
plugin's own backend.

Quick API check:

```bash
curl http://localhost:8080/api/plugins        # [{"id":"example",...},{"id":"time",...}]
curl http://localhost:8080/api/example/ping    # {"message":"Hello from the example plugin!",...}
curl http://localhost:8080/api/time/now        # {"iso":"...","zone":"...","epochMillis":...}
```

### Java version

The project targets **Java 25** by default (`glimpse.javaVersion=25` in
`gradle.properties`). The `foojay-resolver` plugin will auto-provision a JDK 25
toolchain if one isn't installed. To build against a JDK you already have:

```bash
./gradlew build -Pglimpse.javaVersion=21
```

## Develop with hot reload (HMR)

For day-to-day frontend work you don't want to rebuild a JAR on every keystroke.
Run the backend and the Vite dev server side by side:

```bash
# Terminal 1 — backend API + plugin discovery on :8080
./gradlew :app:example-app:bootRun

# Terminal 2 — shell dev server on :5173 with HMR (proxies /api to :8080)
pnpm dev
```

Open <http://localhost:5173>. What happens:

- The shell is served by Vite with **hot module replacement**.
- It still calls `/api/plugins` (proxied to the backend), so **plugin discovery
  is identical to production** — the backend, with the plugin JARs on its
  classpath, decides what's installed.
- In dev the shell loads each plugin's code from its **workspace TypeScript
  source** (via a `import.meta.glob` over `plugins/*/frontend/src`) instead of
  the built `plugin.js`.
- Editing a plugin **hot-swaps it in place** — no full page reload. Each plugin
  is a self-accepting HMR boundary; on change the host disposes the running
  instance and re-mounts the updated plugin into the same container.
- `pnpm dev` also runs `@glimpse/frontend-core` in watch mode, so changes to the
  host runtime / authoring API are picked up too.

The dev-vs-prod swap is a single seam: the host's `loadModule` hook. The shell
passes a source-loading implementation when `import.meta.env.DEV` is set and
falls back to the production "import the JAR-served URL" path otherwise — see
`frontend/shell/src/main.ts` and `createPluginHost` in `frontend/core`.

### Plugin hot-swap

Each plugin opts into in-place HMR with a few lines at the bottom of its
`src/index.ts`:

```ts
if (import.meta.hot) {
  import.meta.hot.accept((module) => acceptPluginUpdate(module?.default));
}
```

The literal `import.meta.hot.accept` makes Vite treat the plugin as its own HMR
boundary, so updates stop there instead of cascading to a page reload.
`acceptPluginUpdate` (from `@glimpse/frontend-core`) looks the plugin up in the
host's live registry, runs its teardown, clears its container, and re-mounts the
new version. It works because in dev the shell and every plugin share a single
`@glimpse/frontend-core` module instance — so the registry is one shared object.
In production `import.meta.hot` is undefined, so this block (and the import) are
dropped from the bundle entirely.

## Add your own plugin

1. **Create a Gradle module** `plugins/<name>/` whose entire build script is:

   ```kotlin
   // plugins/<name>/build.gradle.kts
   plugins { id("glimpse.plugin-module") }
   ```

   That convention plugin (in `buildSrc`) wires the Spring dependencies and the
   frontend build/bundle steps. The module name is the plugin id: it derives the
   pnpm package built (`@glimpse/plugin-<name>-frontend`) and the asset path
   (`META-INF/resources/glimpse/plugins/<name>`). Add `include(":plugins:<name>")`
   to `settings.gradle.kts`.
2. **Backend:** add your `@RestController`/services and an `@AutoConfiguration`
   that also exposes a `FrontendPluginManifest` bean. List the auto-config in
   `META-INF/spring/...AutoConfiguration.imports`.
3. **Frontend:** create `plugins/<name>/frontend/` as a workspace package
   (`@glimpse/plugin-<name>-frontend`) whose `src/index.ts` does
   `export default definePlugin({ id, mount })`. It is picked up automatically by
   the `plugins/*/frontend` glob in `pnpm-workspace.yaml`. Optionally add the
   `import.meta.hot.accept` snippet (see *Plugin hot-swap* above) for in-place
   HMR.
4. **Use it:** add `implementation(project(":plugins:<name>"))` to
   `app/example-app/build.gradle.kts` (or any consumer app). Done — backend and
   UI both light up.

## Tech stack

- Java 25 · Spring Boot 4.0.6 (Spring Framework 7) · Gradle 9.5.1 (wrapper)
- TypeScript 5.9 · Vite 6 · pnpm workspaces
- Hermetic frontend toolchain via node-gradle 7.1.0 (pinned Node 22 + pnpm 10,
  downloaded by Gradle — no system Node/pnpm needed to build)
