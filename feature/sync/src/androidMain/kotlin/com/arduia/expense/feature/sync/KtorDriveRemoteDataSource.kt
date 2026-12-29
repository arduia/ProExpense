package com.arduia.expense.feature.sync

import com.arduia.expense.data.Result
import io.ktor.client.HttpClient
import io.ktor.client.engine.okhttp.OkHttp
import io.ktor.client.request.HttpRequestBuilder
import io.ktor.client.request.delete
import io.ktor.client.request.forms.MultiPartFormDataContent
import io.ktor.client.request.forms.formData
import io.ktor.client.request.get
import io.ktor.client.request.header
import io.ktor.client.request.parameter
import io.ktor.client.request.patch
import io.ktor.client.request.post
import io.ktor.client.request.put
import io.ktor.client.request.setBody
import io.ktor.client.statement.HttpResponse
import io.ktor.client.statement.bodyAsBytes
import io.ktor.http.ContentType
import io.ktor.http.Headers
import io.ktor.http.HttpHeaders
import io.ktor.http.contentType
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.add
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.contentOrNull
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.put
import kotlinx.serialization.json.putJsonArray
import kotlinx.serialization.json.putJsonObject
import java.io.IOException

/**
 * Drive REST v3 transport (REQ-SYNC-3), scoped to the private `appDataFolder` (narrow scope, R11).
 * Never logs record content or tokens.
 */
class KtorDriveRemoteDataSource(
    private val token: () -> String?,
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
                            parameter("fields", "nextPageToken,files($FILE_FIELDS)")
                            parameter("pageSize", PAGE_SIZE)
                            pageToken?.let { parameter("pageToken", it) }
                        }.checked()
                        .bodyAsBytes()
                        .decodeToString()
                val page = parse(json)
                files += page.list("files").map(::remoteFile)
                pageToken = page.text("nextPageToken")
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
        label: String?,
    ): Result<RemoteFile> =
        call {
            val json =
                if (existingFileId == null) {
                    client
                        .post(DRIVE_UPLOAD_BASE) {
                            bearerAuth()
                            parameter("uploadType", "multipart")
                            parameter("fields", FILE_FIELDS)
                            setBody(
                                MultiPartFormDataContent(
                                    formData {
                                        append(
                                            "metadata",
                                            metadata(name, label),
                                            Headers.build {
                                                append(HttpHeaders.ContentType, "application/json; charset=UTF-8")
                                            },
                                        )
                                        append(
                                            "file",
                                            bytes,
                                            Headers.build {
                                                append(HttpHeaders.ContentType, "application/octet-stream")
                                            },
                                        )
                                    },
                                ),
                            )
                        }
                } else {
                    client.patch("$DRIVE_UPLOAD_BASE/$existingFileId") {
                        bearerAuth()
                        parameter("uploadType", "media")
                        parameter("fields", FILE_FIELDS)
                        contentType(ContentType.Application.OctetStream)
                        setBody(bytes)
                    }
                }.checked().bodyAsBytes().decodeToString()
            remoteFile(parse(json))
        }

    /** Google keeps nothing of an upload that did not arrive completely. */
    override suspend fun uploadLarge(
        name: String,
        bytes: ByteArray,
        mark: BackupMark,
    ): Result<RemoteFile> =
        call {
            val opened =
                client
                    .post(DRIVE_UPLOAD_BASE) {
                        bearerAuth()
                        parameter("uploadType", "resumable")
                        parameter("fields", FILE_FIELDS)
                        header("X-Upload-Content-Type", ZIP_TYPE)
                        header("X-Upload-Content-Length", bytes.size)
                        contentType(ContentType.Application.Json)
                        setBody(backupMetadata(name, mark))
                    }.checked()
            val place = opened.headers[HttpHeaders.Location] ?: throw DriveApiException(NO_ANSWER)
            // The address itself is the permission to send this one file.
            val answer =
                client
                    .put(place) {
                        contentType(ContentType.parse(ZIP_TYPE))
                        setBody(bytes)
                    }.checked()
            remoteFile(parse(answer.bodyAsBytes().decodeToString()))
        }

    override suspend fun delete(fileId: String): Result<Unit> =
        call {
            val response = client.delete("$DRIVE_FILES_BASE/$fileId") { bearerAuth() }
            // Already gone is what was asked for.
            if (response.status.value != HTTP_NOT_FOUND) response.checked()
        }

    override suspend fun startToken(): Result<String> =
        call {
            val answer = client.get("$DRIVE_CHANGES_BASE/startPageToken") { bearerAuth() }.checked()
            parse(answer.bodyAsBytes().decodeToString()).text("startPageToken") ?: throw DriveApiException(NO_ANSWER)
        }

    override suspend fun changesSince(token: String): Result<RemoteChanges> =
        call {
            val files = mutableMapOf<String, RemoteFile>()
            val removed = mutableSetOf<String>()
            var next: String = token
            var last: String? = null
            while (last == null) {
                val page = changes(next)
                page.list("changes").forEach { change ->
                    val id = change.text("fileId") ?: return@forEach
                    val file = change["file"] as? JsonObject
                    if (file == null || change.isTrue("removed") || file.isTrue("trashed")) {
                        files -= id
                        removed += id
                    } else {
                        files[id] = remoteFile(file)
                        removed -= id
                    }
                }
                last = page.text("newStartPageToken")
                next = page.text("nextPageToken") ?: last ?: throw DriveApiException(NO_ANSWER)
            }
            RemoteChanges(files.values.toList(), removed, last)
        }

    private suspend fun changes(pageToken: String): JsonObject =
        client
            .get(DRIVE_CHANGES_BASE) {
                bearerAuth()
                parameter("pageToken", pageToken)
                parameter("spaces", "appDataFolder")
                parameter("includeRemoved", "true")
                parameter(
                    "fields",
                    "nextPageToken,newStartPageToken,changes(fileId,removed,file(trashed,$FILE_FIELDS))",
                )
                parameter("pageSize", PAGE_SIZE)
            }.checked()
            .bodyAsBytes()
            .decodeToString()
            .let(::parse)

    private fun metadata(
        name: String,
        label: String?,
    ): String =
        buildJsonObject {
            put("name", name)
            putJsonArray("parents") { add("appDataFolder") }
            label?.let { putJsonObject("appProperties") { put(LABEL_PROPERTY, it) } }
        }.toString()

    private fun backupMetadata(
        name: String,
        mark: BackupMark,
    ): String =
        buildJsonObject {
            put("name", name)
            put("mimeType", ZIP_TYPE)
            putJsonArray("parents") { add("appDataFolder") }
            putJsonObject("appProperties") {
                put(KIND_PROPERTY, KIND_BACKUP)
                mark.records?.let { put(RECORDS_PROPERTY, it.toString()) }
                put(LOCKED_PROPERTY, mark.hasPassword.toString())
            }
        }.toString()

    private fun JsonObject.backupMark(): BackupMark? {
        val properties = (this["appProperties"] as? JsonObject)?.takeIf { it.text(KIND_PROPERTY) == KIND_BACKUP }
        return properties?.let { BackupMark(it.text(RECORDS_PROPERTY)?.toIntOrNull(), it.isTrue(LOCKED_PROPERTY)) }
    }

    private fun remoteFile(json: JsonObject) =
        RemoteFile(
            id = json.text("id") ?: throw DriveApiException(NO_ANSWER),
            name = json.text("name").orEmpty(),
            label = (json["appProperties"] as? JsonObject)?.text(LABEL_PROPERTY),
            checksum = json.text("md5Checksum").orEmpty(),
            createdAt = json.text("createdTime").orEmpty(),
            backup = json.backupMark(),
        )

    private fun parse(json: String): JsonObject =
        try {
            Json.parseToJsonElement(json).jsonObject
        } catch (_: IllegalArgumentException) {
            throw DriveApiException(NO_ANSWER)
        }

    private fun JsonObject.text(name: String) = (this[name] as? JsonPrimitive)?.contentOrNull

    private fun JsonObject.isTrue(name: String) = text(name) == "true"

    private fun JsonObject.list(name: String) = (this[name] as? JsonArray).orEmpty().map { it.jsonObject }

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
        val bearer = token() ?: throw DriveSignInExpiredException()
        header(HttpHeaders.Authorization, "Bearer $bearer")
    }

    private companion object {
        const val DRIVE_FILES_BASE = "https://www.googleapis.com/drive/v3/files"
        const val DRIVE_UPLOAD_BASE = "https://www.googleapis.com/upload/drive/v3/files"
        const val HTTP_UNAUTHORIZED = 401
        val HTTP_OK_RANGE = 200..299
        const val DRIVE_CHANGES_BASE = "https://www.googleapis.com/drive/v3/changes"
        const val HTTP_NOT_FOUND = 404
        const val NO_ANSWER = 0
        const val PAGE_SIZE = "1000"

        /** Key and value of a property together may have 124 bytes; the label needs about 100. */
        const val LABEL_PROPERTY = "l"

        /** On the user's backups; readable, so that the list can be shown without downloading them. */
        const val KIND_PROPERTY = "kind"
        const val KIND_BACKUP = "backup"
        const val RECORDS_PROPERTY = "records"
        const val LOCKED_PROPERTY = "locked"
        const val ZIP_TYPE = "application/zip"
        const val FILE_FIELDS = "id,name,md5Checksum,createdTime,appProperties"
    }
}
