package com.arduia.expense.ui.reports

import android.app.Activity
import android.content.Intent
import android.net.Uri
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import com.arduia.expense.feature.reports.DownloadTarget
import com.arduia.expense.feature.reports.MadeReport
import com.arduia.expense.feature.reports.ReportFile
import com.arduia.expense.feature.reports.file.ReportFolder
import com.arduia.expense.testing.ComposeUiTests
import com.arduia.expense.ui.theme.ProExpenseTheme
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.experimental.categories.Category
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config
import java.io.ByteArrayOutputStream
import java.io.File
import java.io.IOException
import java.io.OutputStream

/** Out of the app: the save window with the app locked behind it, and the share sheet (REQ-REP-2 R21, C23, C24, C31). */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [33])
@Category(ComposeUiTests::class)
class ReportHandoverTest {
    @get:Rule
    val rule = createAndroidComposeRule<ComponentActivity>()

    private var isLocked by mutableStateOf(false)
    private var ended = 0
    private lateinit var handover: ReportHandover
    private val place = Uri.parse("content://places/1")
    private val copied = ByteArrayOutputStream()
    private lateinit var report: ReportFile

    @Before
    fun open() {
        // The app clears old files in the background when it starts; done here, it cannot take the file below.
        ReportFolder.of(rule.activity).clearOnce(keep = null)
        rule.setContent {
            ProExpenseTheme {
                handover = rememberReportHandover(onSaveEnded = { ended++ })
                if (!isLocked) ReportHandoverToast(handover)
            }
        }
        rule.waitForIdle()
        val file = File(rule.activity.cacheDir, "reports/one/May 2026 report.pdf")
        file.parentFile?.mkdirs()
        file.writeText("pages")
        report = ReportFile(file.path, file.name, "application/pdf")
    }

    private fun save(): Intent {
        rule.runOnUiThread { handover.take(MadeReport(report, DownloadTarget.Save)) }
        rule.waitForIdle()
        return checkNotNull(shadowOf(rule.activity).nextStartedActivityForResult).intent
    }

    private fun answer(
        asked: Intent,
        chosen: Uri?,
    ) {
        val result = if (chosen == null) Activity.RESULT_CANCELED else Activity.RESULT_OK
        rule.runOnUiThread { shadowOf(rule.activity).receiveResult(asked, result, Intent().setData(chosen)) }
        rule.waitForIdle()
    }

    private fun writesTo(out: OutputStream) = shadowOf(rule.activity.contentResolver).registerOutputStream(place, out)

    private fun waitForEnd(times: Int = 1) = rule.waitUntil(WAIT) { ended == times }

    // C23
    @Test
    fun save_asksForAPlace_withTheReportsName() {
        val asked = save()
        assertEquals(Intent.ACTION_CREATE_DOCUMENT, asked.action)
        assertEquals("application/pdf", asked.type)
        assertEquals("May 2026 report.pdf", asked.getStringExtra(Intent.EXTRA_TITLE))
    }

    // C24
    @Test
    fun lockedResult_isStillCopied_andToldAfterUnlocking() {
        writesTo(copied)
        val asked = save()
        isLocked = true
        answer(asked, place)
        waitForEnd()
        assertEquals("pages", copied.toString())
        assertFalse(File(report.path).exists())
        rule.onNodeWithText("May 2026 report.pdf is saved").assertDoesNotExist()
        isLocked = false
        rule.onNodeWithText("May 2026 report.pdf is saved").assertIsDisplayed()
        rule.onNodeWithText("Open").performClick()
        rule.waitForIdle()
        val opened = shadowOf(rule.activity).nextStartedActivity
        assertEquals(Intent.ACTION_VIEW, opened.action)
        assertEquals(place, opened.data)
    }

    // Annotation: closing Android's window is a choice, not a failure.
    @Test
    fun closingTheWindow_saysNothing_andRemovesTheFile() {
        answer(save(), chosen = null)
        assertEquals(0, ended)
        assertFalse(File(report.path).exists())
        rule.onNodeWithText("The report was not saved. Nothing changed in the app.").assertDoesNotExist()
    }

    @Test
    fun failedCopy_isTold_andCanBeTriedAgain() {
        writesTo(
            object : OutputStream() {
                override fun write(byte: Int) = throw IOException("full")
            },
        )
        answer(save(), place)
        waitForEnd()
        rule.onNodeWithText("The report was not saved. Nothing changed in the app.").assertIsDisplayed()
        assertTrue(File(report.path).exists())
        rule.onNodeWithText("Try again").performClick()
        rule.waitForIdle()
        writesTo(copied)
        answer(checkNotNull(shadowOf(rule.activity).nextStartedActivityForResult).intent, place)
        waitForEnd(times = 2)
        rule.onNodeWithText("May 2026 report.pdf is saved").assertIsDisplayed()
        assertEquals("pages", copied.toString())
    }

    // C31
    @Test
    fun send_sharesOneFile_readableOnlyByItsReceiver() {
        rule.runOnUiThread { handover.take(MadeReport(report, DownloadTarget.Send)) }
        val chooser = shadowOf(rule.activity).nextStartedActivity
        assertEquals(Intent.ACTION_CHOOSER, chooser.action)

        @Suppress("DEPRECATION")
        val sent = checkNotNull(chooser.getParcelableExtra<Intent>(Intent.EXTRA_INTENT))

        @Suppress("DEPRECATION")
        val stream = checkNotNull(sent.getParcelableExtra<Uri>(Intent.EXTRA_STREAM))
        assertEquals("${rule.activity.packageName}.fileprovider", stream.authority)
        assertEquals(Intent.FLAG_GRANT_READ_URI_PERMISSION, sent.flags and Intent.FLAG_GRANT_READ_URI_PERMISSION)
        assertTrue(File(report.path).exists())
    }

    private companion object {
        const val WAIT = 5_000L
    }
}
