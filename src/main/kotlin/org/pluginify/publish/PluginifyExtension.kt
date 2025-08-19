package org.pluginify.publish

import org.gradle.api.Action
import org.gradle.api.file.RegularFileProperty
import org.gradle.api.provider.Property

interface PluginifyExtension {
    val apiUrl: Property<String>
    val apiKey: Property<String>
    val apiUser: Property<Int>
    val resourceId: Property<Int>
    val versionString: Property<String>
    val updateTitle: Property<String>

    /**
     * The file to be uploaded as the resource download.
     * Either this or [externalDownloadUrl] must be set.
     */
    val uploadFile: RegularFileProperty

    /**
     * A URL pointing to an external download.
     * Either this or [uploadFile] must be set.
     */
    val externalDownloadUrl: Property<String>

    /**
     * The changelog configuration for the resource update.
     */
    val changelog: Changelog

    /**
     * Configures the changelog using the nested [Changelog] block.
     */
    fun changelog(action: Action<in Changelog>)
}