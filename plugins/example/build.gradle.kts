plugins {
    `java-library`
}

dependencies {
    // Brings the plugin SPI (FrontendPluginManifest) plus, transitively, Spring
    // MVC and the Boot auto-configuration machinery.
    implementation(project(":backend:core"))

    annotationProcessor(platform(libs.spring.boot.bom))
    annotationProcessor(libs.spring.boot.configuration.processor)

    testImplementation(libs.spring.boot.starter.test)
}

// ---------------------------------------------------------------------------
// Frontend: build this plugin's UI module and bundle it INTO THIS SAME JAR.
//
// The result is the key idea of the project: one artifact carrying both the
// backend controllers/services and the compiled JS the frontend needs to
// extend the UI. Served from META-INF/resources/, Spring Boot exposes it at
// `/glimpse/plugins/example/plugin.js` — exactly the URL the backend manifest
// advertises to the shell.
// ---------------------------------------------------------------------------

@Suppress("UNCHECKED_CAST")
val pnpmInstall = rootProject.extra["pnpmInstallTask"] as TaskProvider<Exec>
val pnpmCommand = rootProject.extra["pnpmCommand"] as String

val frontendDir = projectDir.resolve("frontend")
val generatedFrontend = layout.buildDirectory.dir("generated/frontend")
val pluginAssetPath = "META-INF/resources/glimpse/plugins/example"

val buildPluginFrontend = tasks.register<Exec>("buildPluginFrontend") {
    group = "frontend"
    description = "Builds the @glimpse/plugin-example-frontend ES module with Vite."
    dependsOn(pnpmInstall)
    workingDir = rootProject.projectDir
    commandLine(pnpmCommand, "--filter", "@glimpse/plugin-example-frontend", "build")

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
