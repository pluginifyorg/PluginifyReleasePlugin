package org.pluginify.publish.task

import kotlinx.coroutines.runBlocking
import org.gradle.api.DefaultTask
import org.gradle.api.GradleException
import org.gradle.api.file.RegularFileProperty
import org.gradle.api.provider.Property
import org.gradle.api.tasks.*
import org.pluginify.publish.Changelog
import org.pluginify.publish.PluginifyConfigurationException
import org.pluginify.publish.PluginifyValidationException
import org.pluginify.publish.internal.BBCodeTools
import org.pluginify.publish.internal.PluginifyApiClient
import java.io.File

abstract class PublishToPluginifyTask : DefaultTask() {

    @get:Input abstract val apiUrl: Property<String>
    @get:Input @get:Optional abstract val apiKey: Property<String>
    @get:Input @get:Optional abstract val apiUser: Property<Int>
    @get:Input @get:Optional abstract val resourceId: Property<Int>
    @get:Input abstract val versionString: Property<String>
    @get:Input abstract val updateTitle: Property<String>

    @get:Nested abstract val changelog: Property<Changelog>

    @get:InputFile @get:Optional abstract val uploadFile: RegularFileProperty
    @get:Input @get:Optional abstract val externalDownloadUrl: Property<String>

    @TaskAction
    fun publish() {
        try {
            validateConfiguration()
            val checkedApiKey = apiKey.get()
            val checkedApiUser = apiUser.get()
            val checkedResourceId = resourceId.get()

            val changelogConfig = changelog.get()
            validateChangelog(changelogConfig)

            val bbCode = generateBBCode(changelogConfig)

            val client = PluginifyApiClient(
                apiUrl = apiUrl.get(),
                apiKey = checkedApiKey,
                apiUser = checkedApiUser,
                resourceId = checkedResourceId
            )

            runBlocking {
                client.use { apiClient ->
                    apiClient.publish(
                        versionString = versionString.get(),
                        updateTitle = updateTitle.get(),
                        bbCodeMessage = bbCode,
                        uploadFile = uploadFile.orNull?.asFile,
                        externalDownloadUrl = externalDownloadUrl.orNull
                    )
                }
            }
        } catch (e: PluginifyConfigurationException) {
            throw GradleException("Configuration error: ${e.message}", e)
        } catch (e: PluginifyValidationException) {
            throw GradleException("Validation error: ${e.message}", e)
        } catch (e: Exception) {
            throw GradleException("Failed to publish to Pluginify: ${e.message}", e)
        }
    }

    private fun validateConfiguration() {
        if (!apiKey.isPresent) {
            throw PluginifyConfigurationException(
                "Missing Pluginify API key. Add 'PLUGINIFY_API_KEY=your_key_here' to gradle.properties or set apiKey in the pluginify block.\n" +
                "Get your API key from: https://pluginify.org/account/api"
            )
        }
        if (!apiUser.isPresent) {
            throw PluginifyConfigurationException(
                "Missing Pluginify user ID. Add 'PLUGINIFY_API_USER=your_user_id' to gradle.properties or set apiUser in the pluginify block.\n" +
                "Find your user ID at: https://pluginify.org/account/api"
            )
        }
        if (!resourceId.isPresent) {
            throw PluginifyConfigurationException(
                "Missing resource ID. Add 'PLUGINIFY_RESOURCE_ID=12345' to gradle.properties or set resourceId in the pluginify block.\n" +
                "Find your resource ID in the URL: https://pluginify.org/resources/your-plugin.ID/"
            )
        }
        if (!versionString.isPresent || versionString.get().isBlank()) {
            throw PluginifyConfigurationException(
                "Version string cannot be empty. Set versionString in the pluginify block or ensure project.version is set."
            )
        }
        if (!uploadFile.isPresent && !externalDownloadUrl.isPresent) {
            throw PluginifyConfigurationException(
                "No download source configured. You must set either:\n" +
                "  • uploadFile = layout.buildDirectory.file(\"libs/my-plugin.jar\")  // Upload file to Pluginify\n" +
                "  • externalDownloadUrl = \"https://github.com/user/repo/releases/...\"  // Link to external download"
            )
        }
        if (uploadFile.isPresent && externalDownloadUrl.isPresent) {
            throw PluginifyConfigurationException(
                "Cannot specify both uploadFile and externalDownloadUrl. Choose one download method only."
            )
        }
        if (uploadFile.isPresent) {
            val file = uploadFile.get().asFile
            if (!file.exists()) {
                throw PluginifyValidationException(
                    "Upload file does not exist: ${file.absolutePath}\n" +
                    "Make sure to run the build task first: ./gradlew build publishToPluginify"
                )
            }
            if (!file.canRead()) {
                throw PluginifyValidationException(
                    "Upload file is not readable: ${file.absolutePath}\n" +
                    "Check file permissions and ensure the build completed successfully."
                )
            }
            if (file.length() == 0L) {
                throw PluginifyValidationException(
                    "Upload file is empty: ${file.absolutePath}\n" +
                    "This usually means the build failed. Check the build output and run: ./gradlew clean build"
                )
            }
        }
    }

    private fun validateChangelog(changelogConfig: Changelog) {
        val sources = listOfNotNull(
            changelogConfig.bbcode.orNull,
            changelogConfig.markdown.orNull,
            changelogConfig.fromFile.orNull
        )

        if (sources.isEmpty()) {
            throw PluginifyValidationException(
                "Changelog is not configured. Add a changelog block to your pluginify configuration:\n" +
                "  changelog {\n" +
                "    markdown = \"\"\"\n" +
                "      ## What's New\n" +
                "      - Added new feature\n" +
                "      - Fixed bug\n" +
                "    \"\"\".trimIndent()\n" +
                "  }"
            )
        }
        if (sources.size > 1) {
            throw PluginifyValidationException(
                "Multiple changelog sources configured. Use only ONE of:\n" +
                "  • changelog.markdown = \"...\"\n" +
                "  • changelog.bbcode = \"...\"\n" +
                "  • changelog.fromFile = file(\"CHANGELOG.md\")"
            )
        }
        
        if (changelogConfig.fromFile.isPresent) {
            val file = changelogConfig.fromFile.get().asFile
            if (!file.exists()) {
                throw PluginifyValidationException(
                    "Changelog file does not exist: ${file.absolutePath}\n" +
                    "Create the file or use inline changelog instead:\n" +
                    "  changelog { markdown = \"## Changes...\" }"
                )
            }
            if (!file.canRead()) {
                throw PluginifyValidationException(
                    "Changelog file is not readable: ${file.absolutePath}\n" +
                    "Check file permissions or use inline changelog instead."
                )
            }
        }
    }

    private fun generateBBCode(changelogConfig: Changelog): String {
        return when {
            changelogConfig.bbcode.isPresent -> {
                val content = changelogConfig.bbcode.get().trim()
                if (content.isBlank()) {
                    throw PluginifyValidationException(
                        "BBCode changelog cannot be empty. Provide meaningful release notes:\n" +
                        "  changelog { bbcode = \"[B]What's New[/B]\\n[LIST][*]New feature[/LIST]\" }"
                    )
                }
                content
            }
            changelogConfig.markdown.isPresent -> {
                val content = changelogConfig.markdown.get().trim()
                if (content.isBlank()) {
                    throw PluginifyValidationException(
                        "Markdown changelog cannot be empty. Provide meaningful release notes:\n" +
                        "  changelog { markdown = \"## Changes\\n- Added new feature\" }"
                    )
                }
                BBCodeTools.convert(content)
            }
            changelogConfig.fromFile.isPresent -> {
                val fileContent = changelogConfig.fromFile.get().asFile.readText().trim()
                if (fileContent.isBlank()) {
                    throw PluginifyValidationException(
                        "Changelog file is empty: ${changelogConfig.fromFile.get().asFile.absolutePath}\n" +
                        "Add content to the file or use inline changelog instead."
                    )
                }
                when (changelogConfig.format.get()) {
                    Changelog.Format.MARKDOWN -> BBCodeTools.convert(fileContent)
                    Changelog.Format.BBCODE -> fileContent
                }
            }
            else -> throw PluginifyValidationException("Changelog is not configured")
        }
    }
}