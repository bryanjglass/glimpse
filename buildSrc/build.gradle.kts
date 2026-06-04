plugins {
    `kotlin-dsl`
}

repositories {
    gradlePluginPortal()
    mavenCentral()
}

dependencies {
    // So the plugin-module convention can reference the node plugin's PnpmTask
    // type. Keep this version in sync with `gradleNode` in gradle/libs.versions.toml.
    implementation("com.github.node-gradle:gradle-node-plugin:7.1.0")
}
