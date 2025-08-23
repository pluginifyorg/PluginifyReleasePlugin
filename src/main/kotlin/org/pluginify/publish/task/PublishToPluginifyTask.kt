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
            throw PluginifyConfigurationException("Missing required property: 'apiKey' or 'PLUGINIFY_API_KEY'")
        }
        if (!apiUser.isPresent) {
            throw PluginifyConfigurationException("Missing required property: 'apiUser' or 'PLUGINIFY_API_USER'")
        }
        if (!resourceId.isPresent) {
            throw PluginifyConfigurationException("Missing required property: 'resourceId' or 'PLUGINIFY_RESOURCE_ID'")
        }
        if (!versionString.isPresent || versionString.get().isBlank()) {
            throw PluginifyConfigurationException("Version string cannot be empty")
        }
        if (!uploadFile.isPresent && !externalDownloadUrl.isPresent) {
            throw PluginifyConfigurationException("Either 'uploadFile' or 'externalDownloadUrl' must be provided")
        }
        if (uploadFile.isPresent && externalDownloadUrl.isPresent) {
            throw PluginifyConfigurationException("Cannot specify both 'uploadFile' and 'externalDownloadUrl'")
        }
        if (uploadFile.isPresent) {
            val file = uploadFile.get().asFile
            if (!file.exists()) {
                throw PluginifyValidationException("Upload file does not exist: ${file.absolutePath}")
            }
            if (!file.canRead()) {
                throw PluginifyValidationException("Upload file is not readable: ${file.absolutePath}")
            }
            if (file.length() == 0L) {
                throw PluginifyValidationException("Upload file is empty: ${file.absolutePath}")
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
            throw PluginifyValidationException("Changelog is not configured. Please set 'changelog.markdown', 'changelog.bbcode', or 'changelog.fromFile'")
        }
        if (sources.size > 1) {
            throw PluginifyValidationException("Only one of 'changelog.bbcode', 'changelog.markdown', or 'changelog.fromFile' can be configured")
        }
        
        if (changelogConfig.fromFile.isPresent) {
            val file = changelogConfig.fromFile.get().asFile
            if (!file.exists()) {
                throw PluginifyValidationException("Changelog file does not exist: ${file.absolutePath}")
            }
            if (!file.canRead()) {
                throw PluginifyValidationException("Changelog file is not readable: ${file.absolutePath}")
            }
        }
    }

    private fun generateBBCode(changelogConfig: Changelog): String {
        return when {
            changelogConfig.bbcode.isPresent -> {
                val content = changelogConfig.bbcode.get().trim()
                if (content.isBlank()) {
                    throw PluginifyValidationException("BBCode changelog cannot be empty")
                }
                content
            }
            changelogConfig.markdown.isPresent -> {
                val content = changelogConfig.markdown.get().trim()
                if (content.isBlank()) {
                    throw PluginifyValidationException("Markdown changelog cannot be empty")
                }
                BBCodeTools.convert(content)
            }
            changelogConfig.fromFile.isPresent -> {
                val fileContent = changelogConfig.fromFile.get().asFile.readText().trim()
                if (fileContent.isBlank()) {
                    throw PluginifyValidationException("Changelog file cannot be empty")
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