package com.arduia.expense.feature.logging.capture.android

import com.arduia.expense.feature.logging.capture.AiModelRelease
import kotlinx.coroutines.ensureActive
import java.io.File
import java.io.InputStream
import java.security.MessageDigest
import java.util.zip.ZipInputStream
import kotlin.coroutines.coroutineContext

/** Opens one model file over the network (Ktor in the app, a fake in tests). */
fun interface ModelFileSource {
    suspend fun open(url: String): InputStream
}

class ChecksumMismatchException(
    name: String,
) : Exception("Checksum mismatch for $name")

/**
 * Downloads every file of [AiModelRelease] into a fresh version folder, checking each SHA-256 while it
 * streams; only a fully matched set is moved into place (R26, R28). Any failure or cancellation deletes
 * the partial folder and leaves the installed version untouched (C31, C32).
 */
class ModelDownloader(
    private val source: ModelFileSource,
) {
    suspend fun download(
        release: AiModelRelease,
        rootDir: File,
        onProgress: (doneBytes: Long, totalBytes: Long) -> Unit,
    ): File {
        val staging = File(rootDir, "${release.version}.part").apply { deleteRecursively() }
        val target = File(rootDir, release.version)
        var installed = false
        try {
            staging.mkdirs()
            var done = 0L
            release.files.forEach { file ->
                val out = File(staging, placement(file.name)).apply { parentFile?.mkdirs() }
                val digest = MessageDigest.getInstance("SHA-256")
                source.open(file.url).use { input ->
                    out.outputStream().use { output ->
                        val buffer = ByteArray(BUFFER_BYTES)
                        while (true) {
                            coroutineContext.ensureActive()
                            val read = input.read(buffer)
                            if (read < 0) break
                            digest.update(buffer, 0, read)
                            output.write(buffer, 0, read)
                            done += read
                            onProgress(done, release.sizeBytes)
                        }
                    }
                }
                if (digest.digest().toHex() != file.sha256) throw ChecksumMismatchException(file.name)
                if (file.name.endsWith(".zip")) unzip(out, File(staging, file.name.removeSuffix(".zip")))
            }
            target.deleteRecursively()
            check(staging.renameTo(target)) { "Could not install model ${release.version}" }
            installed = true
            return target
        } finally {
            if (!installed) staging.deleteRecursively()
        }
    }

    /** Tesseract reads `<dir>/tessdata/<lang>.traineddata`. */
    private fun placement(name: String): String = if (name.endsWith(".traineddata")) "$TESSDATA/$name" else name

    private fun unzip(
        zip: File,
        into: File,
    ) {
        val base = into.canonicalFile
        ZipInputStream(zip.inputStream().buffered()).use { stream ->
            generateSequence { stream.nextEntry }.forEach { entry ->
                val out = File(base, entry.name).canonicalFile
                // Zip-slip guard: an entry may never land outside its folder.
                check(out.path.startsWith(base.path + File.separator)) { "Bad entry ${entry.name}" }
                if (entry.isDirectory) {
                    out.mkdirs()
                } else {
                    out.parentFile?.mkdirs()
                    out.outputStream().use { stream.copyTo(it) }
                }
            }
        }
        zip.delete()
    }

    private companion object {
        const val BUFFER_BYTES = 64 * 1024
        const val TESSDATA = "tessdata"
    }
}

internal fun ByteArray.toHex(): String = joinToString("") { "%02x".format(it) }
