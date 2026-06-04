plugins {
    `java-library`
}

dependencies {
    // The Spring Boot BOM aligns all Spring versions; applied as a Gradle
    // platform so no extra dependency-management plugin is required.
    api(platform(libs.spring.boot.bom))

    // Exposed as `api` so consuming apps inherit Spring MVC + the embedded
    // server simply by depending on backend-core.
    api(libs.spring.boot.starter.web)

    annotationProcessor(platform(libs.spring.boot.bom))
    annotationProcessor(libs.spring.boot.configuration.processor)

    testImplementation(libs.spring.boot.starter.test)
}

// ---------------------------------------------------------------------------
// Frontend: build the web shell and bundle it into this JAR's static resources
// so backend-core serves the host page at `/`.
// ---------------------------------------------------------------------------

@Suppress("UNCHECKED_CAST")
val buildFrontendCore = rootProject.extra["buildFrontendCoreTask"] as TaskProvider<Exec>
val pnpmCommand = rootProject.extra["pnpmCommand"] as String

val shellDir = rootProject.file("frontend/shell")
val generatedFrontend = layout.buildDirectory.dir("generated/frontend")

val buildShell = tasks.register<Exec>("buildShell") {
    group = "frontend"
    description = "Builds the @glimpse/shell host page with Vite."
    // The shell imports @glimpse/frontend-core, so it must be built first.
    dependsOn(buildFrontendCore)
    workingDir = rootProject.projectDir
    commandLine(pnpmCommand, "--filter", "@glimpse/shell", "build")

    inputs.dir(shellDir.resolve("src"))
    inputs.file(shellDir.resolve("index.html"))
    inputs.file(shellDir.resolve("vite.config.ts"))
    inputs.file(shellDir.resolve("package.json"))
    outputs.dir(shellDir.resolve("dist"))
}

val copyShell = tasks.register<Copy>("copyShell") {
    group = "frontend"
    description = "Copies the built shell into static resources served at `/`."
    dependsOn(buildShell)
    from(shellDir.resolve("dist"))
    // Spring Boot serves classpath:/static/** automatically; index.html becomes
    // the welcome page.
    into(generatedFrontend.map { it.dir("static") })
}

sourceSets.named("main") {
    resources.srcDir(generatedFrontend)
}

tasks.named("processResources") {
    dependsOn(copyShell)
}
