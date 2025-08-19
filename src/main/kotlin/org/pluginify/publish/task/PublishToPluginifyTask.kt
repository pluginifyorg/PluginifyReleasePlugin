package org.pluginify.publish.task

import kotlinx.coroutines.runBlocking
import org.gradle.api.DefaultTask
import org.gradle.api.GradleException
import org.gradle.api.file.RegularFileProperty
import org.gradle.api.provider.Property
import org.gradle.api.tasks.*
import org.pluginify.publish.Changelog
import org.pluginify.publish.internal.BBCodeTools
import org.pluginify.publish.internal.PluginifyApiClient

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
        val checkedApiKey = apiKey.orNull ?: throw GradleException("Missing required property: 'apiKey' or 'PLUGINIFY_API_KEY'.")
        val checkedApiUser = apiUser.orNull ?: throw GradleException("Missing required property: 'apiUser' or 'PLUGINIFY_API_USER'.")
        val checkedResourceId = resourceId.orNull ?: throw GradleException("Missing required property: 'resourceId' or 'PLUGINIFY_RESOURCE_ID'.")

        val changelogConfig = changelog.get()
        val sources = listOfNotNull(
            changelogConfig.bbcode.orNull,
            changelogConfig.markdown.orNull,
            changelogConfig.fromFile.orNull
        )

        if (sources.size > 1) {
            throw GradleException("Only one of 'changelog.bbcode', 'changelog.markdown', or 'changelog.fromFile' can be configured.")
        }

        val bbCode = when {
            changelogConfig.bbcode.isPresent -> changelogConfig.bbcode.get()
            changelogConfig.markdown.isPresent -> BBCodeTools.convert(changelogConfig.markdown.get())
            changelogConfig.fromFile.isPresent -> {
                val fileContent = changelogConfig.fromFile.get().asFile.readText()
                when (changelogConfig.format.get()) {
                    Changelog.Format.MARKDOWN -> BBCodeTools.convert(fileContent)
                    Changelog.Format.BBCODE -> fileContent
                }
            }
            else -> throw GradleException("Changelog is not configured. Please set 'changelog.markdown', 'changelog.bbcode', or 'changelog.fromFile'.")
        }

        val client = PluginifyApiClient(
            apiUrl = apiUrl.get(),
            apiKey = checkedApiKey,
            apiUser = checkedApiUser,
            resourceId = checkedResourceId
        )

        runBlocking {
            client.publish(
                versionString = versionString.get(),
                updateTitle = updateTitle.get(),
                bbCodeMessage = bbCode,
                uploadFile = uploadFile.orNull?.asFile,
                externalDownloadUrl = externalDownloadUrl.orNull
            )
        }
    }
}