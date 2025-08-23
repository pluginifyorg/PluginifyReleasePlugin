package org.pluginify.publish

import org.junit.jupiter.api.Assertions.*
import org.junit.jupiter.api.Test

class PluginifyExceptionTest {

    @Test
    fun `PluginifyConfigurationException can be created with message only`() {
        val exception = PluginifyConfigurationException("Test message")
        assertEquals("Test message", exception.message)
        assertNull(exception.cause)
    }

    @Test
    fun `PluginifyConfigurationException can be created with message and cause`() {
        val cause = RuntimeException("Original error")
        val exception = PluginifyConfigurationException("Test message", cause)
        assertEquals("Test message", exception.message)
        assertEquals(cause, exception.cause)
    }

    @Test
    fun `PluginifyApiException can store status code`() {
        val exception = PluginifyApiException("API error", 404)
        assertEquals("API error", exception.message)
        assertEquals(404, exception.statusCode)
    }

    @Test
    fun `PluginifyValidationException inherits from PluginifyException`() {
        val exception = PluginifyValidationException("Validation failed")
        assertTrue(exception is PluginifyException)
        assertEquals("Validation failed", exception.message)
    }

    @Test
    fun `PluginifyUploadException inherits from PluginifyException`() {
        val exception = PluginifyUploadException("Upload failed")
        assertTrue(exception is PluginifyException)
        assertEquals("Upload failed", exception.message)
    }
}