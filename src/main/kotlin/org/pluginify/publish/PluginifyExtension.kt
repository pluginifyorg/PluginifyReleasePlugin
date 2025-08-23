package org.pluginify.publish

import org.gradle.api.Action
import org.gradle.api.file.RegularFileProperty
import org.gradle.api.provider.Property

/**
 * Configuration extension for the Pluginify Publisher plugin.
 * 
 * This extension allows you to configure how your Minecraft plugin releases
 * are published to Pluginify.org, including version information, download sources,
 * and changelog content.
 * 
 * ## Basic Usage
 * ```kotlin
 * pluginify {
 *     resourceId = 12345
 *     versionString = "1.2.0"
 *     uploadFile = layout.buildDirectory.file("libs/my-plugin-1.2.0.jar")
 *     
 *     changelog {
 *         markdown = """
 *             ## What's New
 *             * Added cool new feature
 *             * Fixed annoying bug
 *         """.trimIndent()
 *     }
 * }
 * ```
 * 
 * ## Authentication
 * The plugin reads API credentials from your `gradle.properties`:
 * ```properties
 * PLUGINIFY_API_KEY=your_api_key_here
 * PLUGINIFY_API_USER=your_user_id_here
 * PLUGINIFY_RESOURCE_ID=your_resource_id_here
 * ```
 */
interface PluginifyExtension {
    /**
     * The Pluginify API base URL.
     * 
     * Defaults to `"https://pluginify.org/api/"` and can be overridden via
     * the `PLUGINIFY_API_URL` Gradle property for testing or custom installations.
     */
    val apiUrl: Property<String>
    /**
     * Your Pluginify API key for authentication.
     * 
     * **Security Note**: This should be set via the `PLUGINIFY_API_KEY` Gradle property
     * rather than hardcoded in your build script. You can find your API key in your
     * Pluginify account settings.
     * 
     * @see <a href="https://pluginify.org/account/api">Pluginify API Settings</a>
     */
    val apiKey: Property<String>
    /**
     * Your Pluginify user ID for authentication.
     * 
     * This should be set via the `PLUGINIFY_API_USER` Gradle property.
     * You can find your user ID in your Pluginify account settings.
     */
    val apiUser: Property<Int>
    /**
     * The ID of the resource you want to update on Pluginify.
     * 
     * You can find this in the URL when viewing your resource on Pluginify.org,
     * or set it via the `PLUGINIFY_RESOURCE_ID` Gradle property.
     * 
     * Example: For `https://pluginify.org/resources/my-plugin.12345/`, the resource ID is `12345`.
     */
    val resourceId: Property<Int>
    /**
     * The version string for this release.
     * 
     * If not specified, defaults to `project.version`. This version will be displayed
     * on your resource page and in the version history.
     * 
     * Examples: `"1.0.0"`, `"2.1.3-SNAPSHOT"`, `"1.5.0-beta1"`
     */
    val versionString: Property<String>
    /**
     * The title of the resource update post.
     * 
     * If not specified, defaults to `"Version {versionString}"`. This appears as
     * the title of the update announcement on your resource page.
     * 
     * Examples: `"Version 1.2.0 - New Features!"`, `"Hotfix 1.1.1"`
     */
    val updateTitle: Property<String>

    /**
     * The file to be uploaded as the resource download.
     * 
     * Either this or [externalDownloadUrl] must be set, but not both.
     * The file will be uploaded to Pluginify and made available for download.
     * 
     * Example:
     * ```kotlin
     * uploadFile = layout.buildDirectory.file("libs/my-plugin-1.2.0.jar")
     * ```
     */
    val uploadFile: RegularFileProperty

    /**
     * A URL pointing to an external download location.
     * 
     * Either this or [uploadFile] must be set, but not both.
     * Use this when hosting your files elsewhere (e.g., GitHub Releases).
     * 
     * Example:
     * ```kotlin
     * externalDownloadUrl = "https://github.com/user/repo/releases/download/v1.2.0/plugin.jar"
     * ```
     */
    val externalDownloadUrl: Property<String>

    /**
     * The changelog configuration for the resource update.
     * 
     * Configure this using the [changelog] block to specify how your
     * release notes should be formatted and displayed.
     */
    val changelog: Changelog

    /**
     * Configures the changelog using the nested [Changelog] block.
     * 
     * Example:
     * ```kotlin
     * changelog {
     *     markdown = """
     *         ## Changes in v1.2.0
     *         * Added new command: `/myplugin reload`
     *         * Fixed bug with player data saving
     *         * **Breaking**: Changed config format
     *     """.trimIndent()
     * }
     * ```
     * 
     * @param action the configuration action
     */
    fun changelog(action: Action<in Changelog>)
}