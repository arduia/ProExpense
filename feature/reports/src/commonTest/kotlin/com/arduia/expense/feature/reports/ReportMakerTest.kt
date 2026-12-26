package com.arduia.expense.feature.reports

import com.arduia.expense.data.Result
import com.arduia.expense.date.CalendarStart
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertIs
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.advanceTimeBy
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.currentTime
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest

/** From the tap on Save or Send to a finished file, a stop or a failure (REQ-REP-2 R25, C30–C33). */
@OptIn(ExperimentalCoroutinesApi::class)
class ReportMakerTest {
    private class Files : ReportFileWriter {
        val kept = mutableListOf<ReportFile>()
        val forms = mutableListOf<DownloadForm>()
        val entries = mutableListOf<Int>()
        var hold = CompletableDeferred(Unit)
        var problem: Exception? = null

        override suspend fun write(
            content: DownloadContent,
            form: DownloadForm,
        ): ReportFile {
            hold.await()
            problem?.let { throw it }
            forms += form
            entries += content.entryCount(form.options)
            return ReportFile("/r/${kept.size}", "report.pdf", "application/pdf").also(kept::add)
        }

        override fun discard(file: ReportFile) {
            kept.remove(file)
        }
    }

    private class Choices : ReportChoicesStore {
        override var lastTab = ReportTab.Spending
        override var download = ReportOptions()
    }

    private val may = ReportPeriod.month(day("2026-05-31"))
    private val files = Files()
    private var protect = ReportFileProtector { file, password -> file.copy(name = "$password.zip") }
    private val inputs = MutableStateFlow(ReportInputs(ReportSources(mayRecords), day("2026-05-31"), zone))
    private val seen = mutableListOf<DownloadUiState?>()

    private fun run(test: suspend TestScope.(ReportDownloadHolder) -> Unit) =
        runTest {
            val slow = StandardTestDispatcher(testScheduler)
            val scope = CoroutineScope(UnconfinedTestDispatcher(testScheduler))
            val maker = ReportMaker(files, { file, password -> protect.protect(file, password) }, slow)
            val holder = ReportDownloadHolder(scope, inputs, Choices(), { CalendarStart(SUNDAY) }, maker, worker = slow)
            holder.open(may)
            advanceUntilIdle()
            scope.launch { holder.state.collect(seen::add) }
            seen.clear()
            test(holder)
            scope.cancel()
        }

    private val ReportDownloadHolder.now get() = checkNotNull(state.value)

    // C30: the message stays long enough to be read, and nothing else is shown in between.
    @Test
    fun make_showsTheMessageForHalfASecond_thenHandsTheFileOver() =
        run { holder ->
            val start = currentTime
            holder.make(DownloadTarget.Save, "en")
            advanceTimeBy(ReportMaker.SHOWN_MILLIS - 1)
            assertEquals(DownloadTarget.Save, holder.now.making)
            advanceUntilIdle()
            assertEquals(ReportMaker.SHOWN_MILLIS, currentTime - start)
            assertEquals(listOf(DownloadTarget.Save to false, null to true), seen.map { it?.making to (it?.made != null) })
            assertEquals(DownloadTarget.Save, holder.now.made?.target)
        }

    @Test
    fun make_usesTheEntriesAsTheyAreNow_andTheAppsLanguage() =
        run { holder ->
            inputs.value = ReportInputs(ReportSources(mayRecords.take(3)), day("2026-05-31"), zone)
            holder.make(DownloadTarget.Send, "th")
            advanceUntilIdle()
            assertEquals(listOf(3), files.entries)
            assertEquals(
                "th",
                files.forms
                    .single()
                    .options.language,
            )
            assertNull(holder.now.form.options.language, "the choice itself stays: follow the app")
        }

    @Test
    fun secondTap_whileMaking_makesNothingMore() =
        run { holder ->
            holder.make(DownloadTarget.Save, "en")
            holder.make(DownloadTarget.Send, "en")
            advanceUntilIdle()
            assertEquals(1, files.kept.size)
        }

    // C17
    @Test
    fun password_protectsTheFile() =
        run { holder ->
            holder.password("secret")
            holder.make(DownloadTarget.Save, "en")
            advanceUntilIdle()
            assertEquals(
                "secret.zip",
                holder.now.made
                    ?.file
                    ?.name,
            )
        }

    // C32
    @Test
    fun stop_beforeTheFileIsWritten_goesBackToTheSameChoices() =
        run { holder ->
            files.hold = CompletableDeferred()
            holder.name("Mine")
            holder.make(DownloadTarget.Save, "en")
            advanceTimeBy(ReportMaker.SHOWN_MILLIS * 2)
            assertNotNull(holder.now.making, "a long report keeps the message")
            holder.stopMaking()
            files.hold.complete(Unit)
            advanceUntilIdle()
            assertNull(holder.now.making)
            assertNull(holder.now.made)
            assertNull(holder.now.failed)
            assertEquals("Mine", holder.now.form.name)
            assertEquals(emptyList(), files.kept)
        }

    @Test
    fun stop_afterTheFileIsWritten_leavesNoFileBehind() =
        run { holder ->
            holder.make(DownloadTarget.Save, "en")
            advanceTimeBy(1)
            runCurrent()
            assertEquals(1, files.kept.size)
            holder.stopMaking()
            advanceUntilIdle()
            assertEquals(emptyList(), files.kept)
        }

    // R22, R25: locking the app closes the page.
    @Test
    fun closing_stopsTheWork_andRemovesWhatWasNotTaken() =
        run { holder ->
            holder.make(DownloadTarget.Save, "en")
            advanceUntilIdle()
            holder.close()
            assertEquals(emptyList(), files.kept)
            assertNull(holder.state.value)
        }

    // C33
    @Test
    fun failure_isTold_andTryingAgainWorks() =
        run { holder ->
            files.problem = IllegalStateException("full")
            holder.make(DownloadTarget.Send, "en")
            advanceUntilIdle()
            assertEquals(DownloadTarget.Send, holder.now.failed)
            assertNull(holder.now.making)
            files.problem = null
            holder.make(DownloadTarget.Send, "en")
            assertNull(holder.now.failed)
            advanceUntilIdle()
            assertNotNull(holder.now.made)
        }

    @Test
    fun failedProtection_neverLeavesTheOpenFile() =
        runTest {
            val maker = ReportMaker(files, { _, _ -> error("no zip") }, StandardTestDispatcher(testScheduler))
            val made = maker.make(inputs.value, DownloadForm(may, password = "secret"))
            assertIs<Result.Error>(made)
            assertTrue(files.kept.isEmpty())
        }
}
