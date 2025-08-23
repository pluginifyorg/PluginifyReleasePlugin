plugins {
    `java-gradle-plugin`
    id("com.gradle.plugin-publish") version "1.3.1"
    kotlin("jvm") version "2.2.0"
}

group = "org.pluginify"
version = "1.0.0"

repositories {
    mavenCentral()
}

dependencies {
    implementation("io.ktor:ktor-client-cio:2.3.12")
    implementation("io.ktor:ktor-client-content-negotiation:2.3.12")
    implementation("io.ktor:ktor-serialization-kotlinx-json:2.3.12")
    implementation("org.jetbrains.kotlinx:kotlinx-coroutines-core:1.8.1")
    
    testImplementation(kotlin("test"))
    testImplementation("org.junit.jupiter:junit-jupiter:5.10.1")
    testImplementation("org.mockito:mockito-core:5.8.0")
    testImplementation("org.mockito:mockito-inline:5.2.0")
    testImplementation(gradleTestKit())
}

gradlePlugin {
    website = "https://github.com/pluginifyorg/PluginifyReleasePlugin"
    vcsUrl = "https://github.com/pluginifyorg/PluginifyReleasePlugin.git"

    plugins {
        register("pluginifyPublish") {
            id = "org.pluginify.publish"
            displayName = "Pluginify Publish Plugin"
            description = "A Gradle plugin to automate publishing new versions and resource updates to Pluginify.org"
            tags = listOf("pluginify", "spigot", "minecraft", "publishing", "release")
            implementationClass = "org.pluginify.publish.PluginifyPublisherPlugin"
        }
    }
}

tasks.test {
    useJUnitPlatform()
    testLogging {
        events("passed", "skipped", "failed")
        exceptionFormat = org.gradle.api.tasks.testing.logging.TestExceptionFormat.FULL
    }
}

// Add static analysis
tasks.withType<org.jetbrains.kotlin.gradle.tasks.KotlinCompile> {
    compilerOptions {
        freeCompilerArgs.addAll(
            "-Xjsr305=strict",
            "-opt-in=kotlin.RequiresOptIn"
        )
    }
}

// Ensure all source files have proper encoding
tasks.withType<JavaCompile> {
    options.encoding = "UTF-8"
}
kotlin {
    jvmToolchain(21)
}