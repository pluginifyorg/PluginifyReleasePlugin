# Pluginify Publisher Gradle Plugin

[![Gradle Plugin Portal](https://img.shields.io/badge/Gradle%20Plugin%20Portal-v1.0.0-blue.svg)](https://plugins.gradle.org/plugin/org.pluginify.publish)
[![License: MIT](https://img.shields.io/badge/License-MIT-yellow.svg)](https://opensource.org/licenses/MIT)

A powerful Gradle plugin that automates publishing your Minecraft plugin releases to [Pluginify.org](https://pluginify.org). 

**Features:**
- **One-command publishing** - `./gradlew publishToPluginify`
- **Markdown to BBCode conversion** - Write changelogs in familiar Markdown
- **Flexible file handling** - Upload local files or link to external downloads
- **Secure credential management** - Keep API keys out of your build scripts
- **Comprehensive validation** - Catch configuration errors before publishing
- **CI/CD friendly** - Works great with automated workflows

## Quick Start

### 1. Apply the Plugin

**settings.gradle.kts**
```kotlin
pluginManagement {
    repositories {
        gradlePluginPortal()
        mavenCentral()
    }
}
```

**build.gradle.kts**
```kotlin
plugins {
    id("org.pluginify.publish") version "1.0.0"
}
```

### 2. Configure Credentials

Create `gradle.properties` in your project root:

```properties
# Pluginify API Credentials (add to .gitignore)
PLUGINIFY_API_KEY=your_api_key_from_pluginify_settings
PLUGINIFY_API_USER=your_user_id_from_pluginify
PLUGINIFY_RESOURCE_ID=your_resource_id_from_url
```

> **Finding your credentials:**
> - **API Key & User ID**: **NOT YET AVAILABLE**
> - **Resource ID**: From your resource URL `https://pluginify.org/resources/my-plugin.12345/` → ID is `12345`

### 3. Configure Your Release

**build.gradle.kts**
```kotlin
pluginify {
    resourceId = 12345 // or set via PLUGINIFY_RESOURCE_ID
    versionString = "1.2.0" // defaults to project.version
    updateTitle = "Version 1.2.0 - New Features!" // optional
    
    // Choose ONE download method:
    uploadFile = layout.buildDirectory.file("libs/my-plugin-1.2.0.jar")
    // OR
    externalDownloadUrl = "https://github.com/user/repo/releases/download/v1.2.0/plugin.jar"
    
    // Changelog:
    changelog {
        fromFile = layout.projectDirectory.file("CHANGELOG.md")
    }
}
```

### 4. Publish

```bash
./gradlew publishToPluginify
```

## Configuration Reference

### Authentication Properties

| Property | Description | Where to Find                                    |
|----------|-------------|--------------------------------------------------|
| `PLUGINIFY_API_KEY` | Your API authentication key | **NOT AVAILABLE**                                |
| `PLUGINIFY_API_USER` | Your numeric user ID | User URL: `pluginify.org/members/name.ID/`       |
| `PLUGINIFY_RESOURCE_ID` | The resource you want to update | Resource URL: `pluginify.org/resources/name.ID/` |

### Basic Configuration

```kotlin
pluginify {
    resourceId = 12345           // Required: Your resource ID
    versionString = "1.2.0"      // Optional: defaults to project.version
    updateTitle = "Cool Update!" // Optional: defaults to "Version {version}"
}
```

### Download Sources

Choose **one** of these options:

```kotlin
// Upload file to Pluginify
uploadFile = layout.buildDirectory.file("libs/my-plugin-1.2.0.jar")

// OR link to external download
externalDownloadUrl = "https://github.com/user/repo/releases/download/v1.2.0/plugin.jar"
```

### Changelog Options

Choose **one** of these methods:

#### From File (Recommended)
```kotlin
changelog {
    fromFile = layout.projectDirectory.file("CHANGELOG.md")
    format = Changelog.Format.MARKDOWN // default
}

// For BBCode files:
changelog {
    fromFile = layout.projectDirectory.file("release-notes.txt")  
    format = Changelog.Format.BBCODE
}
```

#### Inline Markdown (Not Recommended)
```kotlin
changelog {
    markdown = """
        ## Changes in v1.2.0
        
        - Added new feature X
        - Fixed bug Y
        - **Breaking**: Changed config format
    """.trimIndent()
}
```

> **Note**: Using files is preferred as it integrates better with conventional commits and changelog generators.

#### Raw BBCode
```kotlin
changelog {
    bbcode = "[B]New Release![/B]\\n[LIST][*]Feature A[*]Bug fix B[/LIST]"
}
```

## Advanced Usage

### GitHub Actions Integration

**.github/workflows/release.yml**
```yaml
name: Release Plugin

on:
  release:
    types: [published]

jobs:
  publish:
    runs-on: ubuntu-latest
    steps:
    - uses: actions/checkout@v4
    
    - uses: actions/setup-java@v4
      with:
        distribution: 'temurin'
        java-version: '21'
    
    - name: Build and Publish
      run: ./gradlew build publishToPluginify
      env:
        PLUGINIFY_API_KEY: ${{ secrets.PLUGINIFY_API_KEY }}
        PLUGINIFY_API_USER: ${{ secrets.PLUGINIFY_API_USER }}
        PLUGINIFY_RESOURCE_ID: ${{ secrets.PLUGINIFY_RESOURCE_ID }}
```

### JReleaser Integration

Generate changelogs from conventional commits:

**build.gradle.kts**
```kotlin
plugins {
    id("org.jreleaser") version "1.8.0"
    id("org.pluginify.publish") version "1.0.0"
}

pluginify {
    resourceId = 12345
    uploadFile = layout.buildDirectory.file("libs/${project.name}-${project.version}.jar")
    
    changelog {
        // Use JReleaser-generated changelog
        fromFile = layout.buildDirectory.file("jreleaser/release/CHANGELOG.md")
    }
}

tasks.named("publishToPluginify") {
    dependsOn("jreleaserChangelog")
}
```

**jreleaser.yml**
```yaml
changelog:
  formatted: ALWAYS
  format: '## What''s Changed\\n{{changelogChanges}}\\n\\n## Contributors\\n{{changelogContributors}}'
  labelers:
    - label: 'feature'
      title: 'feat:'
    - label: 'bug'  
      title: 'fix:'
  categories:
    - title: '### New Features'
      labels: ['feature']
    - title: '### Bug Fixes' 
      labels: ['bug']
```

## Supported Markdown Features
Our Markdown -> BBCode converter is imperfect, but will try to convert:

| Markdown | BBCode Result | Description |
|----------|---------------|-------------|
| `# Header` | `[SIZE=7][B]Header[/B][/SIZE]` | Large headers |
| `## Header` | `[SIZE=6][B]Header[/B][/SIZE]` | Medium headers |
| `**bold**` | `[B]bold[/B]` | Bold text |
| `*italic*` | `[I]italic[/I]` | Italic text |
| `~~strike~~` | `[S]strike[/S]` | Strikethrough |
| `` `code` `` | `[ICODE]code[/ICODE]` | Inline code |
| ` ```code``` ` | `[CODE]code[/CODE]` | Code blocks |
| `[text](url)` | `[URL='url']text[/URL]` | Links |
| `![alt](url)` | `[IMG]url[/IMG]` | Images |
| `> quote` | `[QUOTE]quote[/QUOTE]` | Block quotes |
| `* item` | `[LIST][*]item[/LIST]` | Lists |

## Contributing

- **Issues**: [GitHub Issues](https://github.com/pluginifyorg/PluginifyReleasePlugin/issues)
- **Features**: [GitHub Discussions](https://github.com/pluginifyorg/PluginifyReleasePlugin/discussions)  
- **Pull Requests**: [Contributing Guide](CONTRIBUTING.md)

## License

This plugin is available under the [MIT License](https://opensource.org/licenses/MIT).