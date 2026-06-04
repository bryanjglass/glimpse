plugins {
    `java-library`
}

dependencies {
    implementation(project(":backend:core"))

    annotationProcessor(platform(libs.spring.boot.bom))
    annotationProcessor(libs.spring.boot.configuration.processor)

    testImplementation(libs.spring.boot.starter.test)
}

// ---------------------------------------------------------------------------
// Frontend: build this plugin's UI module and bundle it into THIS SAME JAR.
// Identical mechanism to plugins/example, just a different filter + asset path.
// ---------------------------------------------------------------------------

@Suppress("UNCHECKED_CAST")
val pnpmInstall = rootProject.extra["pnpmInstallTask"] as TaskProvider<Exec>
val pnpmCommand = rootProject.extra["pnpmCommand"] as String

val frontendDir = projectDir.resolve("frontend")
val generatedFrontend = layout.buildDirectory.dir("generated/frontend")
val pluginAssetPath = "META-INF/resources/glimpse/plugins/time"

val buildPluginFrontend = tasks.register<Exec>("buildPluginFrontend") {
    group = "frontend"
    description = "Builds the @glimpse/plugin-time-frontend ES module with Vite."
    dependsOn(pnpmInstall)
    workingDir = rootProject.projectDir
    commandLine(pnpmCommand, "--filter", "@glimpse/plugin-time-frontend", "build")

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
