package org.pluginify.publish

import org.gradle.api.Plugin
import org.gradle.api.Project
import org.gradle.api.model.ObjectFactory
import org.pluginify.publish.internal.PluginifyExtensionImpl
import org.pluginify.publish.task.PublishToPluginifyTask
import javax.inject.Inject

abstract class PluginifyPublisherPlugin @Inject constructor(
    private val objectFactory: ObjectFactory
) : Plugin<Project> {

    override fun apply(project: Project) {
        val extension = project.extensions.create("pluginify", PluginifyExtensionImpl::class.java, objectFactory)
        
        // Initialize the changelog nested object
        extension.changelog.format.convention(Changelog.Format.MARKDOWN)

        // Set conventions to lazily read from gradle properties
        extension.apiUrl.convention(project.provider {
            project.findProperty("PLUGINIFY_API_URL")?.toString() ?: "https://pluginify.org/api/"
        })
        extension.apiKey.convention(project.provider {
            project.findProperty("PLUGINIFY_API_KEY")?.toString()
        })
        extension.apiUser.convention(project.provider {
            project.findProperty("PLUGINIFY_API_USER")?.toString()?.toIntOrNull()
        })
        extension.resourceId.convention(project.provider {
            project.findProperty("PLUGINIFY_RESOURCE_ID")?.toString()?.toIntOrNull()
        })

        project.tasks.register("publishToPluginify", PublishToPluginifyTask::class.java) {
            it.description = "Publishes a new version and update to Pluginify."
            it.group = "publishing"

            // Connect task properties to extension properties
            it.apiUrl.set(extension.apiUrl)
            it.apiKey.set(extension.apiKey)
            it.apiUser.set(extension.apiUser)
            it.resourceId.set(extension.resourceId)

            // Version
            it.versionString.set(extension.versionString.orElse(project.version.toString()))
            it.uploadFile.set(extension.uploadFile)
            it.externalDownloadUrl.set(extension.externalDownloadUrl)

            // Update
            it.updateTitle.set(extension.updateTitle.orElse(project.provider { "Version ${it.versionString.get()}" }))
            it.changelog.set(extension.changelog)
        }
    }
}