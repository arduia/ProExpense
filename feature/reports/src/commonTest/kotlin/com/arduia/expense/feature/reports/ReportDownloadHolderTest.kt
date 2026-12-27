package com.arduia.expense.feature.reports

import com.arduia.expense.date.CalendarStart
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.collect
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull
import kotlin.test.assertTrue

/** The builder while it is open: every state between a change and its settled content (REQ-REP-2 R15–R22). */
@OptIn(ExperimentalCoroutinesApi::class)
class ReportDownloadHolderTest {
    private class Choices : ReportChoicesStore {
        override var lastTab = ReportTab.Spending
        override var download = ReportOptions()
    }

    private val may = ReportPeriod.month(day("2026-05-31"))
    private val april = ReportPeriod.month(day("2026-04-10"))
    private val records = mayRecords + spent("2026-04-10", 90)
    private val choices = Choices()

    /** Making files has tests of its own. */
    private object NoFiles : ReportFileWriter {
        override suspend fun write(
            content: DownloadContent,
            form: DownloadForm,
        ): ReportFile = error("Nothing is made here")

        override fun discard(file: ReportFile) = Unit
    }

    private class Desk(
        test: TestScope,
        choices: ReportChoicesStore,
    ) {
        val inputs = MutableSharedFlow<ReportInputs>(replay = 1)
        private val idleMaker = ReportMaker(NoFiles, { file, _ -> file })
        private val slow = StandardTestDispatcher(test.testScheduler)
        private val scope = CoroutineScope(UnconfinedTestDispatcher(test.testScheduler))
        val holder = ReportDownloadHolder(scope, inputs, choices, { CalendarStart(SUNDAY) }, idleMaker, worker = slow)
        val seen = mutableListOf<DownloadUiState?>()
        val state get() = checkNotNull(holder.state.value)

        init {
            scope.launch { holder.state.collect(seen::add) }
        }

        fun end() = scope.cancel()
    }

    private fun run(test: suspend TestScope.(Desk) -> Unit) =
        runTest {
            val desk = Desk(this, choices)
            desk.inputs.emit(ReportInputs(ReportSources(records), day("2026-05-31"), zone))
            test(desk)
            desk.end()
        }

    @Test
    fun opening_showsNothingBeforeItsContentIsKnown() =
        run { desk ->
            desk.holder.open(may)
            assertNull(desk.holder.state.value)
            advanceUntilIdle()
            assertEquals(listOf(null, may), desk.seen.map { it?.form?.period })
            assertEquals(25, desk.state.content.entryCount(ReportOptions()))
        }

    @Test
    fun changingDates_keepsTheCountsUntilTheNewOnesAreThere() =
        run { desk ->
            desk.holder.open(may)
            advanceUntilIdle()
            desk.seen.clear()
            desk.holder.show(april)
            advanceUntilIdle()
            assertEquals(listOf(25, 1), desk.seen.map { it?.content?.entryCount(ReportOptions()) })
            assertTrue(desk.seen.all { it != null && it.canMake }, "the buttons never go grey in between")
            assertTrue(desk.seen.all { it?.form?.period == april })
        }

    // R22 / C26
    @Test
    fun closing_forgetsNamePasswordAndDates_andKeepsTheChoices() =
        run { desk ->
            desk.holder.open(may)
            advanceUntilIdle()
            desk.holder.change(ReportOptions(format = ReportFormat.Text))
            desk.holder.name("Mine")
            desk.holder.password("secret")
            desk.holder.show(april)
            assertEquals("secret", desk.state.form.password)
            desk.holder.close()
            assertNull(desk.holder.state.value)
            desk.holder.open(may)
            advanceUntilIdle()
            assertEquals(DownloadForm(may, ReportOptions(format = ReportFormat.Text)), desk.state.form)
        }

    // R22, annotation 1
    @Test
    fun applyDefaults_resetsEverything() =
        run { desk ->
            choices.download = ReportOptions(format = ReportFormat.Csv, hidesNames = true)
            desk.holder.open(may)
            advanceUntilIdle()
            desk.holder.show(april)
            desk.holder.name("Mine")
            desk.holder.password("secret")
            desk.holder.applyDefaults(may)
            advanceUntilIdle()
            assertEquals(DownloadForm(may), desk.state.form)
            assertEquals(ReportOptions(), choices.download)
            assertEquals(may, desk.state.content.report.period)
        }

    // C19 rules, annotation 2
    @Test
    fun emptyNameAndPassword_goBackToNone() =
        run { desk ->
            desk.holder.open(may)
            advanceUntilIdle()
            desk.holder.name("a/b")
            assertEquals("ab", desk.state.form.name)
            desk.holder.name(" ? ")
            assertNull(desk.state.form.name)
            desk.holder.password("")
            assertNull(desk.state.form.password)
        }

    // C21
    @Test
    fun withoutAnyPart_nothingCanBeMade() =
        run { desk ->
            desk.holder.open(may)
            advanceUntilIdle()
            desk.holder.change(ReportOptions(parts = emptySet()))
            assertEquals(false, desk.state.canMake)
        }
}
