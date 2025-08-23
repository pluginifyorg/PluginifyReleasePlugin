package org.pluginify.publish.internal

import io.ktor.client.*
import io.ktor.client.call.*
import io.ktor.client.engine.cio.*
import io.ktor.client.plugins.contentnegotiation.*
import io.ktor.client.request.*
import io.ktor.client.request.forms.*
import io.ktor.client.statement.HttpResponse
import io.ktor.http.*
import io.ktor.serialization.kotlinx.json.*
import io.ktor.utils.io.streams.asInput
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json
import org.pluginify.publish.PluginifyApiException
import org.pluginify.publish.PluginifyUploadException
import java.io.Closeable
import java.io.File

@Serializable
private data class AttachmentKeyResponse(val key: String)

@Serializable
private data class SuccessResponse(val success: Boolean)

class PluginifyApiClient(
    private val apiUrl: String,
    private val apiKey: String,
    private val apiUser: Int,
    private val resourceId: Int,
) : Closeable {
    private val client = HttpClient(CIO) {
        install(ContentNegotiation) {
            json(Json {
                ignoreUnknownKeys = true
                prettyPrint = false
            })
        }
    }

    override fun close() {
        client.close()
    }

    private suspend fun post(path: String, block: HttpRequestBuilder.() -> Unit): HttpResponse {
        return client.post("$apiUrl$path") {
            header("XF-Api-Key", apiKey)
            header("XF-Api-User", apiUser.toString())
            apply(block)
        }
    }

    suspend fun publish(
        versionString: String,
        updateTitle: String,
        bbCodeMessage: String,
        uploadFile: File?,
        externalDownloadUrl: String?
    ) {
        println("Publishing to Pluginify...")

        try {
            if (uploadFile != null) {
                val attachmentKey = uploadAttachment(uploadFile)
                createNewVersionWithUpload(versionString, attachmentKey)
            } else {
                createNewVersionWithExternalUrl(versionString, externalDownloadUrl!!)
            }

            createResourceUpdate(updateTitle, bbCodeMessage)
            println("Successfully published version $versionString to Pluginify!")
        } catch (e: Exception) {
            when (e) {
                is PluginifyApiException, is PluginifyUploadException -> throw e
                else -> throw PluginifyApiException("Failed to publish: ${e.message}", cause = e)
            }
        }
    }

    private suspend fun uploadAttachment(file: File): String {
        println("Uploading attachment: ${file.name}")
        val response = post("/attachments/") {
            setBody(MultiPartFormDataContent(
                formData {
                    append("type", "resource_version")
                    append("context[resource_id]", resourceId.toString())
                    appendInput(
                        key = "file",
                        headers = Headers.build { append(HttpHeaders.ContentDisposition, "filename=${file.name}") },
                        size = file.length()
                    ) { file.inputStream().asInput() }
                }
            ))
        }

        if (!response.status.isSuccess()) {
            val errorBody = try { response.body<String>() } catch (e: Exception) { "Unable to read error response" }
            throw PluginifyUploadException("Failed to upload attachment: ${response.status} - $errorBody")
        }

        val keyResponse = response.body<AttachmentKeyResponse>()
        println("Attachment uploaded successfully. Key: ${keyResponse.key}")
        return keyResponse.key
    }

    private suspend fun createNewVersionWithUpload(versionString: String, attachmentKey: String) {
        println("Creating new resource version (local download)...")
        val response = post("/resource-versions/") {
            contentType(ContentType.Application.FormUrlEncoded)
            setBody(listOf(
                "resource_id" to resourceId.toString(),
                "version_string" to versionString,
                "version_type" to "local",
                "version_attachment_key" to attachmentKey
            ).formUrlEncode())
        }
        if (!response.status.isSuccess()) {
            val errorBody = try { response.body<String>() } catch (e: Exception) { "Unable to read error response" }
            throw PluginifyApiException("Failed to create resource version: ${response.status} - $errorBody", response.status.value)
        }
    }

    private suspend fun createNewVersionWithExternalUrl(versionString: String, downloadUrl: String) {
        println("Creating new resource version (external download)...")
        val response = post("/resource-versions/") {
            contentType(ContentType.Application.FormUrlEncoded)
            setBody(listOf(
                "resource_id" to resourceId.toString(),
                "version_string" to versionString,
                "version_type" to "external",
                "external_download_url" to downloadUrl
            ).formUrlEncode())
        }
        if (!response.status.isSuccess()) {
            val errorBody = try { response.body<String>() } catch (e: Exception) { "Unable to read error response" }
            throw PluginifyApiException("Failed to create resource version: ${response.status} - $errorBody", response.status.value)
        }
    }

    private suspend fun createResourceUpdate(title: String, message: String) {
        println("Creating resource update...")
        val response = post("/resource-updates/") {
            contentType(ContentType.Application.FormUrlEncoded)
            setBody(listOf(
                "resource_id" to resourceId.toString(),
                "title" to title,
                "message" to message
            ).formUrlEncode())
        }
        if (!response.status.isSuccess()) {
            val errorBody = try { response.body<String>() } catch (e: Exception) { "Unable to read error response" }
            throw PluginifyApiException("Failed to create resource update: ${response.status} - $errorBody", response.status.value)
        }
    }
}