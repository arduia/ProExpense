package com.arduia.expense.feature.sync

import com.arduia.expense.data.Result
import io.ktor.client.HttpClient
import io.ktor.client.engine.okhttp.OkHttp
import io.ktor.client.request.HttpRequestBuilder
import io.ktor.client.request.forms.MultiPartFormDataContent
import io.ktor.client.request.forms.formData
import io.ktor.client.request.get
import io.ktor.client.request.header
import io.ktor.client.request.parameter
import io.ktor.client.request.patch
import io.ktor.client.request.post
import io.ktor.client.request.setBody
import io.ktor.client.statement.HttpResponse
import io.ktor.client.statement.bodyAsBytes
import io.ktor.http.ContentType
import io.ktor.http.Headers
import io.ktor.http.HttpHeaders
import io.ktor.http.contentType
import java.io.IOException

/**
 * Drive REST v3 transport (REQ-SYNC-1), scoped to the private `appDataFolder` (narrow scope, R11).
 * Never logs record content or tokens. JSON is a tiny regex extractor because the answers are a few
 * flat, known fields, which does not justify a serialization dependency.
 */
class KtorDriveRemoteDataSource(
    private val tokenStore: EncryptedSyncTokenStore,
    private val client: HttpClient = HttpClient(OkHttp),
) : DriveRemoteDataSource {
    override suspend fun listFiles(): Result<List<RemoteFile>> =
        call {
            val files = mutableListOf<RemoteFile>()
            var pageToken: String? = null
            do {
                val json =
                    client
                        .get(DRIVE_FILES_BASE) {
                            bearerAuth()
                            parameter("spaces", "appDataFolder")
                            parameter("fields", "nextPageToken,files(id,name)")
                            parameter("pageSize", "100")
                            pageToken?.let { parameter("pageToken", it) }
                        }.checked()
                        .bodyAsBytes()
                        .decodeToString()
                files +=
                    FILE_PATTERN.findAll(json).mapNotNull { match ->
                        val id = extractJsonString(match.value, "id") ?: return@mapNotNull null
                        val name = extractJsonString(match.value, "name") ?: return@mapNotNull null
                        RemoteFile(id, name)
                    }
                pageToken = extractJsonString(json, "nextPageToken")
            } while (pageToken != null)
            files
        }

    override suspend fun download(fileId: String): Result<ByteArray> =
        call {
            client
                .get("$DRIVE_FILES_BASE/$fileId") {
                    bearerAuth()
                    parameter("alt", "media")
                }.checked()
                .bodyAsBytes()
        }

    override suspend fun upload(
        name: String,
        existingFileId: String?,
        bytes: ByteArray,
    ): Result<RemoteFile> =
        call {
            val json =
                if (existingFileId == null) {
                    client
                        .post(DRIVE_UPLOAD_BASE) {
                            bearerAuth()
                            parameter("uploadType", "multipart")
                            setBody(
                                MultiPartFormDataContent(
                                    formData {
                                        append(
                                            "metadata",
                                            """{"name":"$name","parents":["appDataFolder"]}""",
                                            Headers.build {
                                                append(HttpHeaders.ContentType, "application/json; charset=UTF-8")
                                            },
                                        )
                                        append(
                                            "file",
                                            bytes,
                                            Headers.build { append(HttpHeaders.ContentType, "text/plain") },
                                        )
                                    },
                                ),
                            )
                        }
                } else {
                    client.patch("$DRIVE_UPLOAD_BASE/$existingFileId") {
                        bearerAuth()
                        parameter("uploadType", "media")
                        contentType(ContentType.Text.Plain)
                        setBody(bytes)
                    }
                }.checked().bodyAsBytes().decodeToString()
            RemoteFile(id = extractJsonString(json, "id") ?: existingFileId ?: throw DriveApiException(0), name = name)
        }

    private suspend fun <T> call(block: suspend () -> T): Result<T> =
        try {
            Result.Success(block())
        } catch (e: DriveApiException) {
            Result.Error(e.message.orEmpty(), e)
        } catch (e: DriveSignInExpiredException) {
            Result.Error(e.message.orEmpty(), e)
        } catch (e: IOException) {
            Result.Error("No connection to Drive", DriveOfflineException(e))
        }

    private fun HttpResponse.checked(): HttpResponse {
        val code = status.value
        return when {
            code == HTTP_UNAUTHORIZED -> throw DriveSignInExpiredException()
            code !in HTTP_OK_RANGE -> throw DriveApiException(code)
            else -> this
        }
    }

    private fun HttpRequestBuilder.bearerAuth() {
        val token = tokenStore.readAccessToken() ?: throw DriveSignInExpiredException()
        header(HttpHeaders.Authorization, "Bearer $token")
    }

    private companion object {
        const val DRIVE_FILES_BASE = "https://www.googleapis.com/drive/v3/files"
        const val DRIVE_UPLOAD_BASE = "https://www.googleapis.com/upload/drive/v3/files"
        const val HTTP_UNAUTHORIZED = 401
        val HTTP_OK_RANGE = 200..299
        val FILE_PATTERN = Regex("""\{[^{}]*"id"\s*:\s*"[^"]*"[^{}]*\}""")

        fun extractJsonString(
            json: String,
            key: String,
        ): String? = Regex("\"$key\"\\s*:\\s*\"((?:[^\"\\\\]|\\\\.)*)\"").find(json)?.groupValues?.get(1)
    }
}
