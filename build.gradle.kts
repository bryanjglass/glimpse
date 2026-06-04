// Root build script.
//
// Responsibilities:
//   1. Apply shared Java conventions (toolchain, test engine, repositories) to
//      every JVM subproject.
//   2. Own the hermetic frontend toolchain. The node-gradle plugin downloads a
//      pinned Node and pnpm into the project, so the build never depends on a
//      system pnpm or the shell/IDE PATH. Every pnpm task lives here in the root
//      (the single owner of the Node install); subprojects depend on the
//      outputs of these tasks.

import com.github.gradle.node.pnpm.task.PnpmInstallTask
import com.github.gradle.node.pnpm.task.PnpmTask

plugins {
    base
    // The node plugin is on the build classpath via buildSrc, so it is applied
    // here without a version. Its version is pinned in buildSrc/build.gradle.kts
    // (kept in sync with `gradleNode` in gradle/libs.versions.toml).
    id("com.github.node-gradle.node")
}

// The Java language level the whole project targets. Defaults to 25 (the
// requested baseline) but can be overridden for environments that do not yet
// have a JDK 25 toolchain available, e.g.:
//
//     ./gradlew build -Pglimpse.javaVersion=21
//
val glimpseJavaVersion: Int = (findProperty("glimpse.javaVersion") as String? ?: "25").toInt()

// ---------------------------------------------------------------------------
// Hermetic Node + pnpm. `download = true` makes Gradle fetch the pinned Node
// (per-platform) into .gradle/nodejs and pnpm into .gradle/pnpm, then run every
// PnpmTask with absolute paths — no reliance on a system install.
// ---------------------------------------------------------------------------
node {
    download.set(true)
    version.set(libs.versions.node.get())
    pnpmVersion.set(libs.versions.pnpm.get())
    workDir.set(layout.projectDirectory.dir(".gradle/nodejs"))
    pnpmWorkDir.set(layout.projectDirectory.dir(".gradle/pnpm"))
    nodeProjectDir.set(layout.projectDirectory)
}

// Install all workspace dependencies. `pnpmInstall` is registered by the plugin;
// we just point it at the workspace manifests and keep it non-interactive.
val pnpmInstall = tasks.named<PnpmInstallTask>("pnpmInstall") {
    // Avoid pnpm's interactive node_modules-purge prompt in headless runs.
    environment.put("CI", "true")
    inputs.file(rootProject.file("pnpm-workspace.yaml"))
    inputs.file(rootProject.file("pnpm-lock.yaml"))
}

/** Helper to declare a pnpm-driven workspace build with sensible wiring. */
fun registerPnpmBuild(
    taskName: String,
    filter: String,
    sourceDir: File,
    extraInputs: List<File> = emptyList(),
    configure: PnpmTask.() -> Unit = {},
) = tasks.register<PnpmTask>(taskName) {
    group = "frontend"
    dependsOn(pnpmInstall)
    environment.put("CI", "true")
    args.set(listOf("--filter", filter, "build"))

    inputs.dir(sourceDir.resolve("src"))
    inputs.file(sourceDir.resolve("package.json"))
    (extraInputs).forEach { if (it.isDirectory) inputs.dir(it) else inputs.file(it) }
    outputs.dir(sourceDir.resolve("dist"))
    configure()
}

// Build @glimpse/frontend-core first: the shell and every plugin import it and
// resolve it to its built dist/, so it must exist before their Vite builds run.
// (`pnpm --filter <pkg>` builds only that package, not its dependencies.)
val frontendCoreDir = rootProject.file("frontend/core")
val buildFrontendCore = registerPnpmBuild(
    "buildFrontendCore",
    "@glimpse/frontend-core",
    frontendCoreDir,
    extraInputs = listOf(
        frontendCoreDir.resolve("vite.config.ts"),
        frontendCoreDir.resolve("tsconfig.json"),
        rootProject.file("tsconfig.base.json"),
    ),
) {
    description = "Builds @glimpse/frontend-core, the shared host runtime + authoring API."
}

// Build the web shell (served by backend-core at `/`). Depends on frontend-core.
val shellDir = rootProject.file("frontend/shell")
registerPnpmBuild(
    "buildShell",
    "@glimpse/shell",
    shellDir,
    extraInputs = listOf(
        shellDir.resolve("index.html"),
        shellDir.resolve("vite.config.ts"),
    ),
) {
    description = "Builds the @glimpse/shell host page with Vite."
    dependsOn(buildFrontendCore)
}

subprojects {
    repositories {
        mavenCentral()
    }

    plugins.withType<JavaPlugin> {
        extensions.configure<JavaPluginExtension> {
            toolchain {
                languageVersion.set(JavaLanguageVersion.of(glimpseJavaVersion))
            }
        }

        tasks.withType<Test>().configureEach {
            useJUnitPlatform()
        }

        tasks.withType<JavaCompile>().configureEach {
            options.encoding = "UTF-8"
        }
    }
}
