package org.pluginify.publish

sealed class PluginifyException(message: String, cause: Throwable? = null) : Exception(message, cause)

class PluginifyConfigurationException(message: String, cause: Throwable? = null) : PluginifyException(message, cause)

class PluginifyApiException(message: String, val statusCode: Int? = null, cause: Throwable? = null) : PluginifyException(message, cause)

class PluginifyValidationException(message: String, cause: Throwable? = null) : PluginifyException(message, cause)

class PluginifyUploadException(message: String, cause: Throwable? = null) : PluginifyException(message, cause)