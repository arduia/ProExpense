package com.arduia.expense.feature.sync

import com.arduia.expense.data.Result
import io.ktor.client.HttpClient
import io.ktor.client.engine.okhttp.OkHttp
import kotlinx.coroutines.test.runTest
import okhttp3.Interceptor
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.Protocol
import okhttp3.Request
import okhttp3.Response
import okhttp3.ResponseBody.Companion.toResponseBody
import okio.Buffer
import kotlin.test.Test
import kotlin.test.assertContentEquals
import kotlin.test.assertEquals
import kotlin.test.assertIs
import kotlin.test.assertNull

/** REQ-MORE-5 R27: how a backup goes to Google Drive, as Google describes it for large files. */
class KtorDriveUploadTest {
    private val requests = mutableListOf<Request>()

    private fun drive(answer: (Request) -> Response.Builder) =
        KtorDriveRemoteDataSource(
            token = { "secret" },
            client =
                HttpClient(OkHttp) {
                    engine {
                        addInterceptor(
                            Interceptor { chain ->
                                requests += chain.request()
                                answer(chain.request())
                                    .request(chain.request())
                                    .protocol(Protocol.HTTP_1_1)
                                    .message("")
                                    .build()
                            },
                        )
                    }
                },
        )

    private fun json(
        text: String,
        code: Int = 200,
    ) = Response.Builder().code(code).body(text.toResponseBody("application/json".toMediaType()))

    private fun Request.content() = Buffer().also { body?.writeTo(it) }.readByteArray()

    @Test
    fun theFileIsAnnounced_thenSentToTheAddressGoogleGives() =
        runTest {
            val place = "https://www.googleapis.com/upload/drive/v3/files?uploadType=resumable&upload_id=7"
            val bytes = ByteArray(6_000_000) { it.toByte() }
            val drive =
                drive {
                    if (it.method == "POST") {
                        json("").header("Location", place)
                    } else {
                        json(FILE)
                    }
                }

            val sent = assertIs<Result.Success<RemoteFile>>(drive.uploadLarge("a.zip", bytes, BackupMark(450, true))).data

            assertEquals(BackupMark(450, true), sent.backup)
            assertNull(sent.label)
            val (announced, content) = requests
            assertEquals("resumable", announced.url.queryParameter("uploadType"))
            assertEquals("6000000", announced.header("X-Upload-Content-Length"))
            assertEquals("Bearer secret", announced.header("Authorization"))
            assertEquals(
                """{"name":"a.zip","mimeType":"application/zip","parents":["appDataFolder"],""" +
                    """"appProperties":{"kind":"backup","records":"450","locked":"true"}}""",
                announced.content().decodeToString(),
            )
            assertEquals(place, content.url.toString())
            assertEquals("PUT", content.method)
            assertNull(content.header("Authorization"))
            assertContentEquals(bytes, content.content())
        }

    @Test
    fun aRefusal_isNoFile() =
        runTest {
            val drive = drive { json("{}", code = 403) }
            val answer = assertIs<Result.Error>(drive.uploadLarge("a.zip", byteArrayOf(1), BackupMark(1, false)))
            assertEquals(403, assertIs<DriveApiException>(answer.cause).status)
            assertEquals(1, requests.size)
        }

    private companion object {
        const val FILE =
            """{"id":"7","name":"a.zip","createdTime":"2026-12-29T10:00:00.000Z",""" +
                """"appProperties":{"kind":"backup","records":"450","locked":"true"}}"""
    }
}
