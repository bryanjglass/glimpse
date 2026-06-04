plugins {
    java
    // Produces the executable fat JAR (bootJar) with an embedded web server.
    alias(libs.plugins.spring.boot)
}

dependencies {
    implementation(platform(libs.spring.boot.bom))

    // This is the whole composition story: the app picks a core and the
    // plugins it wants. Each plugin JAR brings its backend AND its frontend.
    // Auto-configuration wires everything together at startup.
    implementation(project(":backend:core"))
    implementation(project(":plugins:example"))
    implementation(project(":plugins:time"))

    testImplementation(libs.spring.boot.starter.test)
}
