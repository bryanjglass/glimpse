// Root build script.
//
// Responsibilities:
//   1. Apply shared Java conventions (toolchain, test engine, repositories) to
//      every JVM subproject.
//   2. Provide the `pnpmInstall` task that every frontend-building module hangs
//      its work off of, so the whole monorepo can be built with a single
//      Gradle invocation.

plugins {
    base
}

// The Java language level the whole project targets. Defaults to 25 (the
// requested baseline) but can be overridden for environments that do not yet
// have a JDK 25 toolchain available, e.g.:
//
//     ./gradlew build -Pglimpse.javaVersion=21
//
val glimpseJavaVersion: Int = (findProperty("glimpse.javaVersion") as String? ?: "25").toInt()

val isWindows = System.getProperty("os.name").lowercase().contains("win")
val pnpmCommand = if (isWindows) "pnpm.cmd" else "pnpm"

// One pnpm install for the entire workspace. Frontend build tasks in the
// subprojects depend on this so a clean `./gradlew build` bootstraps node deps.
val pnpmInstall = tasks.register<Exec>("pnpmInstall") {
    group = "frontend"
    description = "Installs all pnpm workspace dependencies."
    workingDir = rootDir
    commandLine(pnpmCommand, "install")
    // Keep pnpm non-interactive in headless/CI environments (no TTY to confirm
    // prompts such as a node_modules purge).
    environment("CI", "true")

    // List manifests explicitly rather than scanning the tree, so Gradle never
    // mistakes a module's build output for an input of this task.
    inputs.file(rootProject.file("pnpm-workspace.yaml"))
    inputs.files(
        rootProject.file("package.json"),
        rootProject.file("frontend/core/package.json"),
        rootProject.file("frontend/shell/package.json"),
        rootProject.file("plugins/example/frontend/package.json"),
        rootProject.file("plugins/time/frontend/package.json"),
    )
    outputs.dir(rootProject.file("node_modules"))
}

// Expose the install task and pnpm executable name to subprojects.
extra["pnpmInstallTask"] = pnpmInstall
extra["pnpmCommand"] = pnpmCommand

// Build @glimpse/frontend-core first. Both the shell and every plugin frontend
// import it as a workspace dependency and resolve it to its built `dist/`, so
// it must exist before any of those Vite builds run. (`pnpm --filter <pkg>`
// builds only that package, not its dependencies, so this can't be left
// implicit.) The per-module frontend tasks depend on this.
val frontendCoreDir = rootProject.file("frontend/core")
val buildFrontendCore = tasks.register<Exec>("buildFrontendCore") {
    group = "frontend"
    description = "Builds @glimpse/frontend-core, the shared host runtime + authoring API."
    dependsOn(pnpmInstall)
    workingDir = rootDir
    commandLine(pnpmCommand, "--filter", "@glimpse/frontend-core", "build")
    environment("CI", "true")

    inputs.dir(frontendCoreDir.resolve("src"))
    inputs.file(frontendCoreDir.resolve("package.json"))
    inputs.file(frontendCoreDir.resolve("vite.config.ts"))
    inputs.file(frontendCoreDir.resolve("tsconfig.json"))
    inputs.file(rootProject.file("tsconfig.base.json"))
    outputs.dir(frontendCoreDir.resolve("dist"))
}
extra["buildFrontendCoreTask"] = buildFrontendCore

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
