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
// Frontend: bundle the web shell into this JAR's static resources so
// backend-core serves the host page at `/`. The shell is built by the root
// `buildShell` task (which owns the hermetic Node/pnpm toolchain); here we just
// copy its output into the JAR.
// ---------------------------------------------------------------------------

val shellDir = rootProject.file("frontend/shell")
val generatedFrontend = layout.buildDirectory.dir("generated/frontend")

val copyShell = tasks.register<Copy>("copyShell") {
    group = "frontend"
    description = "Copies the built shell into static resources served at `/`."
    dependsOn(rootProject.tasks.named("buildShell"))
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
