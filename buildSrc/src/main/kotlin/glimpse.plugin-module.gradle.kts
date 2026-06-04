import com.github.gradle.node.pnpm.task.PnpmTask
import org.gradle.api.artifacts.VersionCatalogsExtension

/**
 * Convention for a Glimpse plugin module: a single JAR carrying backend
 * controllers/services AND the compiled frontend assets that extend the UI.
 *
 * The Gradle module name is treated as the plugin id (e.g. `:plugins:example`
 * -> "example"). It drives, by convention:
 *   - the pnpm package that is built:  `@glimpse/plugin-<id>-frontend`
 *   - the classpath location the assets are served from, which Spring Boot
 *     exposes statically:              `META-INF/resources/glimpse/plugins/<id>`
 *
 * A plugin module's whole build script is therefore just:
 *
 *     plugins { id("glimpse.plugin-module") }
 */

plugins {
    `java-library`
}

// The `libs` catalog (from gradle/libs.versions.toml) is available on the
// target project; read it through the standard API so this precompiled script
// plugin does not depend on generated type-safe accessors.
val libs = extensions.getByType<VersionCatalogsExtension>().named("libs")
fun lib(alias: String) = libs.findLibrary(alias).orElseThrow {
    GradleException("Missing version catalog library: $alias")
}

dependencies {
    // Brings the plugin SPI (FrontendPluginManifest) plus, transitively, Spring
    // MVC and the Boot auto-configuration machinery.
    "implementation"(project(":backend:core"))

    "annotationProcessor"(platform(lib("spring-boot-bom")))
    "annotationProcessor"(lib("spring-boot-configuration-processor"))

    "testImplementation"(lib("spring-boot-starter-test"))
}

// ---------------------------------------------------------------------------
// Frontend: build this plugin's UI module and bundle it INTO THIS SAME JAR.
//
// The result is the key idea of the project: one artifact carrying both the
// backend code and the compiled JS the frontend needs to extend the UI.
// ---------------------------------------------------------------------------

val pluginId = project.name
val pnpmFilter = "@glimpse/plugin-$pluginId-frontend"
val pluginAssetPath = "META-INF/resources/glimpse/plugins/$pluginId"

val frontendDir = projectDir.resolve("frontend")
val generatedFrontend = layout.buildDirectory.dir("generated/frontend")

// The actual pnpm build runs in the ROOT project, which owns the single
// hermetic Node/pnpm install (the node plugin is applied there). This plugin
// module only copies the result into its JAR. `buildFrontendCore` is built
// first because the plugin frontend imports @glimpse/frontend-core.
val buildPluginFrontend = rootProject.tasks.register<PnpmTask>("buildFrontend_$pluginId") {
    group = "frontend"
    description = "Builds the $pnpmFilter ES module with Vite."
    dependsOn(rootProject.tasks.named("buildFrontendCore"))
    environment.put("CI", "true")
    args.set(listOf("--filter", pnpmFilter, "build"))

    inputs.dir(frontendDir.resolve("src"))
    inputs.file(frontendDir.resolve("vite.config.ts"))
    inputs.file(frontendDir.resolve("package.json"))
    outputs.dir(frontendDir.resolve("dist"))
}

val copyPluginFrontend = tasks.register<Copy>("copyPluginFrontend") {
    group = "frontend"
    description = "Bundles the compiled plugin JS into the JAR's classpath resources."
    dependsOn(buildPluginFrontend)
    from(frontendDir.resolve("dist"))
    into(generatedFrontend.map { it.dir(pluginAssetPath) })
}

sourceSets.named("main") {
    resources.srcDir(generatedFrontend)
}

tasks.named("processResources") {
    dependsOn(copyPluginFrontend)
}
