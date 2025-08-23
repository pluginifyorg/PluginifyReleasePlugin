package org.pluginify.publish.task

import org.gradle.testfixtures.ProjectBuilder
import org.junit.jupiter.api.Assertions.*
import org.junit.jupiter.api.BeforeEach
import org.junit.jupiter.api.Test
import org.pluginify.publish.PluginifyPublisherPlugin

class PublishToPluginifyTaskTest {

    private val project = ProjectBuilder.builder().build()

    @BeforeEach
    fun setup() {
        project.plugins.apply(PluginifyPublisherPlugin::class.java)
    }

    @Test
    fun `plugin registers task correctly`() {
        val task = project.tasks.getByName("publishToPluginify")
        assertNotNull(task)
        assertTrue(task is PublishToPluginifyTask)
        assertEquals("publishing", task.group)
        assertEquals("Publishes a new version and update to Pluginify.", task.description)
    }

    @Test
    fun `plugin creates extension correctly`() {
        val extension = project.extensions.getByName("pluginify")
        assertNotNull(extension)
        assertTrue(extension is org.pluginify.publish.PluginifyExtension)
    }
}