package org.pluginify.publish.internal

import org.gradle.api.Action
import org.gradle.api.file.RegularFileProperty
import org.gradle.api.model.ObjectFactory
import org.gradle.api.provider.Property
import org.pluginify.publish.Changelog
import org.pluginify.publish.PluginifyExtension
import javax.inject.Inject

abstract class PluginifyExtensionImpl @Inject constructor(
    private val objects: ObjectFactory
) : PluginifyExtension {

    override val changelog: Changelog = objects.newInstance(Changelog::class.java)

    override fun changelog(action: Action<in Changelog>) {
        action.execute(changelog)
    }
}