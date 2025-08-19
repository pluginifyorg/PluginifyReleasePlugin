# Pluginify Publisher Gradle Plugin

[![Gradle Plugin Portal](https://img.shields.io/badge/Gradle%20Plugin%20Portal-v1.0.0-blue.svg)](https://plugins.gradle.org/plugin/org.pluginify.publisher)
[![License: MIT](https://img.shields.io/badge/License-MIT-yellow.svg)](https://opensource.org/licenses/MIT)

A simple and powerful Gradle plugin to automate publishing new versions and resource updates to [Pluginify.org](https://pluginify.org).

This plugin handles version creation, file uploads, and formatting changelogs from Markdown to BBCode, streamlining your entire release workflow.

## Prerequisites

-   A Gradle project.
-   A Pluginify.org account with API access (API Key and User ID).
-   The ID of the resource you want to update.

## Installation

To use the plugin, add it to your `build.gradle.kts` file. You will also need to declare the Gradle Plugin Portal in your `settings.gradle.kts`.

**`settings.gradle.kts`**
```kotlin
plugins {
    id("org.gradle.toolchains.foojay-resolver-convention") version "0.8.0"
}

pluginManagement {
    repositories {
        gradlePluginPortal()
        mavenCentral()
    }
}

rootProject.name = "my-awesome-plugin"
```

**`build.gradle.kts`**
```kotlin
plugins {
    id("org.pluginify.publisher") version "1.0.0" // Replace with the latest version
}
```

## Configuration

The plugin is configured via the `pluginify` block in your `build.gradle.kts`.

### Basic Configuration

```kotlin
pluginify {
    // The ID of the resource you are updating on Pluginify.
    resourceId = 12345

    // The version string for this release (e.g., "1.2.0").
    // Defaults to project.version.
    versionString = "1.2.0"

    // The title of the resource update post.
    // Defaults to "Version {versionString}".
    updateTitle = "Version 1.2.0 - New Features!"

    // Specify the download source (choose one).
    uploadFile = layout.projectDirectory.file("build/libs/my-plugin-1.2.0.jar")
    // OR
    // externalDownloadUrl = "https://github.com/user/repo/releases/download/v1.2.0/my-plugin.jar"

    // Configure the changelog for the update post.
    changelog {
        // ... see changelog options below ...
    }
}
```

### Configuring Credentials (Recommended)

For security, **you should not hardcode your API key and user ID** in your build script. The plugin is designed to read them from your `gradle.properties` file.

Create a `gradle.properties` file in your project's root directory (or your global `~/.gradle/` directory):

**`gradle.properties`**
```properties
# Pluginify API Credentials
PLUGINIFY_API_KEY=your_super_secret_api_key
PLUGINIFY_API_USER=your_numeric_user_id

# You can also set the resource ID here
PLUGINIFY_RESOURCE_ID=12345
```

The plugin will automatically pick up these values. You do not need to set `apiKey`, `apiUser`, or `resourceId` in the `pluginify` block if they are defined here.

### Changelog Configuration

The `changelog { }` block provides three mutually exclusive ways to specify your update message. You must configure exactly one.

#### Option 1: Markdown String (Recommended)

Provide a raw string containing your changelog in Markdown. It will be automatically converted to BBCode.

```kotlin
// build.gradle.kts
pluginify {
    // ...
    changelog {
        markdown = """
            ### Added
            * A new feature that does amazing things.
            
            ### Fixed
            * An old bug that was annoying. `Bug.java`
        """.trimIndent()
    }
}
```

#### Option 2: From a File

Provide a file containing the changelog. The plugin defaults to parsing the file as Markdown, but you can specify the format.

```kotlin
// build.gradle.kts
pluginify {
    // ...
    changelog {
        // Read from a Markdown file (default behavior)
        fromFile = layout.projectDirectory.file("CHANGELOG.md")

        // You can explicitly set the format if needed
        format = org.pluginify.publish.Changelog.Format.MARKDOWN
    }
}
```

If you have a file that already contains BBCode, you can tell the plugin to use it directly without conversion.

```kotlin
// build.gradle.kts
pluginify {
    // ...
    changelog {
        fromFile = layout.projectDirectory.file("release_notes.txt")
        format = org.pluginify.publish.Changelog.Format.BBCODE
    }
}
```

#### Option 3: Raw BBCode

If you prefer to write BBCode directly, you can provide it as a string. This content will be used as-is.

```kotlin
// build.gradle.kts
pluginify {
    // ...
    changelog {
        bbcode = "[B]New Release![/B]\nCheck out the updated files in the [I]downloads[/I] tab."
    }
}
```

## Usage

Once configured, you can publish your resource by running the `publishToPluginify` task from your terminal.

```bash
./gradlew publishToPluginify
```

This task will:
1.  Validate your configuration.
2.  Determine the changelog content and format it.
3.  Create a new version for your resource on Pluginify.
4.  Upload your file or link the external URL.
5.  Post a new resource update with your formatted changelog.


## License

This plugin is available under the [MIT License](https://opensource.org/licenses/MIT).