plugins {
    `java-gradle-plugin`
    id("com.gradle.plugin-publish") version "1.3.1"
    kotlin("jvm") version "2.2.0"
}

group = "org.pluginify"
version = "1.0.0-SNAPSHOT"

repositories {
    mavenCentral()
}

dependencies {
    implementation("io.ktor:ktor-client-cio:2.3.12")
    implementation("io.ktor:ktor-client-content-negotiation:2.3.12")
    implementation("io.ktor:ktor-serialization-kotlinx-json:2.3.12")
    implementation("org.jetbrains.kotlinx:kotlinx-coroutines-core:1.8.1")
    testImplementation(kotlin("test"))
}

gradlePlugin {
    website = "https://github.com/pluginifyorg/PluginifyReleasePlugin"
    vcsUrl = "https://github.com/pluginifyorg/PluginifyReleasePlugin.git"

    plugins {
        register("pluginifyPublish") {
            id = "org.pluginify.publish"
            displayName = "Pluginify Publish Plugin"
            description = "A plugin to publish resources to pluginify.org"
            tags = listOf("pluginify", "spigot")
            implementationClass = "org.pluginify.publish.PluginifyPublisherPlugin"
        }
    }
}

tasks.test {
    useJUnitPlatform()
}
kotlin {
    jvmToolchain(21)
}