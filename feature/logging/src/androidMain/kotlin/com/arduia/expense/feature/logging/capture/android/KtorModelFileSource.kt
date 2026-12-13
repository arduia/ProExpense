package com.arduia.expense.feature.logging.capture.android

import io.ktor.client.HttpClient
import io.ktor.client.engine.okhttp.OkHttp
import io.ktor.client.request.get
import io.ktor.client.statement.bodyAsChannel
import io.ktor.http.isSuccess
import io.ktor.utils.io.jvm.javaio.toInputStream
import java.io.IOException
import java.io.InputStream

/** The only network call of REQ-PRD-1: a model file the user asked for; no header, cookie or body about them (R2). */
class KtorModelFileSource(
    private val client: HttpClient = HttpClient(OkHttp) { followRedirects = true },
) : ModelFileSource {
    override suspend fun open(url: String): InputStream {
        require(url.startsWith("https://")) { "Model files are fetched over HTTPS only" }
        val response = client.get(url)
        if (!response.status.isSuccess()) throw IOException("HTTP ${response.status.value}")
        return response.bodyAsChannel().toInputStream()
    }

    suspend fun text(url: String): String = open(url).bufferedReader().use { it.readText() }
}
