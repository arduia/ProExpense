package com.arduia.expense.ui.capture

import com.arduia.expense.feature.logging.capture.AiModelFile
import com.arduia.expense.feature.logging.capture.AiModelRelease
import com.arduia.expense.feature.logging.capture.android.ChecksumMismatchException
import com.arduia.expense.feature.logging.capture.android.ModelDownloader
import com.arduia.expense.feature.logging.capture.android.ModelFileSource
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Job
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.withContext
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Assert.fail
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import java.io.ByteArrayInputStream
import java.io.ByteArrayOutputStream
import java.io.File
import java.io.IOException
import java.io.InputStream
import java.security.MessageDigest
import java.util.zip.ZipEntry
import java.util.zip.ZipOutputStream

/** US-LOG-11 (REQ-PRD-1 R26, R28; C31, C32): only a fully verified model is installed. */
class ModelDownloaderTest {
    @get:Rule
    val temp = TemporaryFolder()

    private val speech = zip("model/conf/model.conf" to "conf", "model/am/final.mdl" to "weights")
    private val text = "eng-data".toByteArray()

    private fun zip(vararg entries: Pair<String, String>): ByteArray {
        val bytes = ByteArrayOutputStream()
        ZipOutputStream(bytes).use { out ->
            entries.forEach { (name, body) ->
                out.putNextEntry(ZipEntry(name))
                out.write(body.toByteArray())
                out.closeEntry()
            }
        }
        return bytes.toByteArray()
    }

    private fun sha(bytes: ByteArray): String {
        val digest = MessageDigest.getInstance("SHA-256").digest(bytes)
        return digest.joinToString("") { "%02x".format(it) }
    }

    private fun release(
        version: String = "1.0",
        speechSha: String = sha(speech),
    ) = AiModelRelease(
        version = version,
        files =
            listOf(
                AiModelFile("speech.zip", "https://example.org/speech.zip", speech.size.toLong(), speechSha),
                AiModelFile("eng.traineddata", "https://example.org/eng.traineddata", text.size.toLong(), sha(text)),
            ),
    )

    private val files = mapOf("https://example.org/speech.zip" to speech, "https://example.org/eng.traineddata" to text)
    private val source = ModelFileSource { url -> ByteArrayInputStream(files.getValue(url)) }

    @Test
    fun verifiedFiles_areUnpackedIntoTheVersionFolder() =
        runBlocking {
            val root = temp.newFolder("ai")
            var last = 0L to 0L
            val dir = ModelDownloader(source).download(release(), root) { done, total -> last = done to total }

            assertEquals(File(root, "1.0"), dir)
            assertTrue(File(dir, "speech/model/conf/model.conf").isFile)
            assertTrue(File(dir, "tessdata/eng.traineddata").isFile)
            assertFalse(File(dir, "speech.zip").exists())
            assertFalse(File(root, "1.0.part").exists())
            assertEquals(last.second, last.first)
        }

    @Test
    fun checksumMismatch_removesThePartAndKeepsTheInstalledVersion() =
        runBlocking {
            val root = temp.newFolder("ai")
            File(root, "0.9").apply { mkdirs() }.resolve("keep").writeText("old")
            try {
                ModelDownloader(source).download(release(speechSha = "0".repeat(64)), root) { _, _ -> }
                fail("expected a checksum mismatch")
            } catch (expected: ChecksumMismatchException) {
                assertFalse(File(root, "1.0.part").exists())
                assertFalse(File(root, "1.0").exists())
                assertEquals("old", File(root, "0.9/keep").readText())
            }
        }

    @Test
    fun connectionLostMidStream_leavesNothingInstalled() =
        runBlocking {
            val root = temp.newFolder("ai")
            val broken =
                ModelFileSource {
                    object : InputStream() {
                        private var sent = 0

                        override fun read(): Int = if (sent++ < 10) 1 else throw IOException("connection lost")
                    }
                }
            try {
                ModelDownloader(broken).download(release(), root) { _, _ -> }
                fail("expected the stream to fail")
            } catch (expected: IOException) {
                assertTrue(root.listFiles().isNullOrEmpty())
            }
        }

    @Test
    fun zipEntryOutsideItsFolder_isRefused() =
        runBlocking {
            val root = temp.newFolder("ai")
            val evil = zip("../../escape.txt" to "x")
            val evilSource = ModelFileSource { url -> ByteArrayInputStream(if (url.endsWith(".zip")) evil else text) }
            try {
                ModelDownloader(evilSource).download(release(speechSha = sha(evil)), root) { _, _ -> }
                fail("expected the zip entry to be refused")
            } catch (expected: IllegalStateException) {
                assertFalse(File(temp.root, "escape.txt").exists())
                assertTrue(root.listFiles().isNullOrEmpty())
            }
        }

    @Test
    fun cancelledDownload_removesThePart() =
        runBlocking {
            val root = temp.newFolder("ai")
            val job = Job().apply { cancel() }
            try {
                withContext(job) { ModelDownloader(source).download(release(), root) { _, _ -> } }
                fail("expected cancellation")
            } catch (expected: CancellationException) {
                assertTrue(root.listFiles().isNullOrEmpty())
            }
        }
}
