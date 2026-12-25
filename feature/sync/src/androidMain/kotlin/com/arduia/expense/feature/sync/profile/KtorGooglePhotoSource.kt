package com.arduia.expense.feature.sync.profile

import com.arduia.expense.domain.PhotoProcessor
import com.arduia.expense.domain.PhotoResult
import io.ktor.client.HttpClient
import io.ktor.client.engine.okhttp.OkHttp
import io.ktor.client.request.prepareGet
import io.ktor.client.statement.bodyAsChannel
import io.ktor.http.isSuccess
import io.ktor.utils.io.readRemaining
import kotlinx.coroutines.withTimeoutOrNull
import kotlinx.io.readByteArray
import java.io.IOException

/** One request to Google's picture host: no redirects, size and time limits, re-encoded before it is used. */
class KtorGooglePhotoSource(
    private val processor: PhotoProcessor,
    private val client: HttpClient = HttpClient(OkHttp) { followRedirects = false },
) : GooglePhotoSource {
    override suspend fun fetch(url: String): ByteArray? {
        val address = googlePhotoAddress(url) ?: return null
        val bytes =
            try {
                withTimeoutOrNull(TIMEOUT_MILLIS) { download(address) }
            } catch (_: IOException) {
                null
            }
        return bytes?.let { processor.squareJpeg(it) as? PhotoResult.Ready }?.jpeg
    }

    private suspend fun download(address: String): ByteArray? =
        client.prepareGet(address).execute { response ->
            if (!response.status.isSuccess()) return@execute null
            response
                .bodyAsChannel()
                .readRemaining(MAX_BYTES + 1)
                .readByteArray()
                .takeIf { it.size <= MAX_BYTES }
        }

    private companion object {
        const val TIMEOUT_MILLIS = 10_000L
        const val MAX_BYTES = 5L * 1024 * 1024
    }
}
