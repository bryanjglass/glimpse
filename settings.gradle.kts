pluginManagement {
    repositories {
        gradlePluginPortal()
        mavenCentral()
    }
}

plugins {
    // Auto-provisions a matching JDK toolchain when one is not installed locally.
    id("org.gradle.toolchains.foojay-resolver-convention") version "1.0.0"
}

rootProject.name = "glimpse"

// Backend core: the plugin host runtime + the web shell assets.
include(":backend:core")

// An example plugin: a single JAR carrying backend controllers/services AND
// the compiled frontend assets that extend the UI.
include(":plugins:example")

// A second plugin, to show plugins compose: the app picks up both.
include(":plugins:time")

// An example application: a Spring Boot fat JAR that selects core + plugins.
include(":app:example-app")
