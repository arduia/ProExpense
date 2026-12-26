package com.arduia.expense.ui.reports

import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsEnabled
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.hasClickAction
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.isToggleable
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onLast
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performTextClearance
import androidx.compose.ui.test.performTextInput
import com.arduia.expense.data.Result
import com.arduia.expense.feature.reports.DownloadContent
import com.arduia.expense.feature.reports.DownloadForm
import com.arduia.expense.feature.reports.DownloadTarget
import com.arduia.expense.feature.reports.MadeReport
import com.arduia.expense.feature.reports.ReportBuilder
import com.arduia.expense.feature.reports.ReportChoicesStore
import com.arduia.expense.feature.reports.ReportFile
import com.arduia.expense.feature.reports.ReportFileWriter
import com.arduia.expense.feature.reports.ReportFormat
import com.arduia.expense.feature.reports.ReportInputs
import com.arduia.expense.feature.reports.ReportMaker
import com.arduia.expense.feature.reports.ReportOptions
import com.arduia.expense.feature.reports.ReportTab
import com.arduia.expense.feature.reports.ReportsSource
import com.arduia.expense.feature.reports.entry.ReportsLinks
import com.arduia.expense.feature.reports.entry.ReportsSession
import com.arduia.expense.feature.reports.ui.ReportsFlow
import com.arduia.expense.feature.reports.ui.ReportsPageSetup
import com.arduia.expense.feature.reports.ui.preview.ReportSample
import com.arduia.expense.feature.reports.words.ReportCategoryLook
import com.arduia.expense.testing.ComposeUiTests
import com.arduia.expense.ui.theme.ProExpenseTheme
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.plus
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.TestCoroutineScheduler
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.datetime.TimeZone
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.experimental.categories.Category
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import java.io.IOException

/** The report builder as it is used: taps, what follows them and the way back (REQ-REP-2 R15–R22). */
@OptIn(ExperimentalTestApi::class, ExperimentalCoroutinesApi::class)
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [33], qualifiers = "w400dp-h1600dp")
@Category(ComposeUiTests::class)
class ReportDownloadFlowTest {
    private val clock = TestCoroutineScheduler()

    // The session gets its own dispatcher on this clock: on the rule's unconfined one it would go on in the worker
    // thread after building and race the loading timer, which the app's main thread cannot do.
    @get:Rule
    val rule = createAndroidComposeRule<ComponentActivity>(UnconfinedTestDispatcher(clock))

    private val choices =
        object : ReportChoicesStore {
            override var lastTab = ReportTab.Spending
            override var download = ReportOptions()
        }
    private var isShown by mutableStateOf(true)
    private var isBack = false
    private var made: MadeReport? = null
    private var hold = CompletableDeferred(Unit)
    private var isFull = false
    private val files =
        object : ReportFileWriter {
            override suspend fun write(
                content: DownloadContent,
                form: DownloadForm,
            ): ReportFile {
                hold.await()
                if (isFull) throw IOException("full")
                return ReportFile("/none", "report", "text/plain")
            }

            override fun discard(file: ReportFile) = Unit
        }
    private lateinit var session: ReportsSession

    private fun open() {
        val inputs = ReportInputs(ReportSample.sources, ReportSample.Today, TimeZone.UTC)
        val source =
            ReportsSource(
                inputs = { flowOf(Result.Success(inputs)) },
                refresh = {},
                build = { inputs, period -> ReportBuilder.build(inputs, period) },
            )
        rule.setContent {
            val scope = rememberCoroutineScope() + StandardTestDispatcher(clock)
            if (!::session.isInitialized) {
                val maker = ReportMaker(files, { file, _ -> file })
                session = ReportsSession(scope, { source }, { flowOf(ReportCategoryLook()) }, choices, { maker })
            }
            ProExpenseTheme {
                if (isShown) {
                    val holder = session.visit(ReportSample.SundayFirst).holder
                    LaunchedEffect(holder) { holder.start() }
                    val state by holder.state.collectAsState()
                    ReportsFlow(
                        state = state,
                        setup = ReportsPageSetup(),
                        holder = holder,
                        download = session.visit(ReportSample.SundayFirst).download,
                        links = ReportsLinks(onBack = { isBack = true }, onReportMade = { made = it }),
                    )
                }
            }
        }
        rule.waitUntil(WAIT) {
            session
                .visit(ReportSample.SundayFirst)
                .holder
                .state.value.page != null
        }
        openBuilder()
    }

    private fun openBuilder() {
        tapButton("Download")
        rule.waitUntil(WAIT) { builder() != null }
        rule.waitForIdle()
    }

    private fun builder() =
        session
            .visit(ReportSample.SundayFirst)
            .download.state.value

    /** The page under the sheet has some of the same words; the sheet is drawn after it. */
    private fun tap(text: String) {
        rule
            .onAllNodes(hasText(text) and hasClickAction())
            .onLast()
            .performScrollTo()
            .performClick()
        rule.waitForIdle()
    }

    private fun tapButton(text: String) {
        rule.onNode(hasText(text) and hasClickAction()).performClick()
        rule.waitForIdle()
    }

    private fun systemBack() {
        rule.runOnUiThread { rule.activity.onBackPressedDispatcher.onBackPressed() }
        rule.waitForIdle()
    }

    // Back order: dialog, sheet, page.
    @Test
    fun back_closesTheDialog_thenTheBuilder_thenReports() {
        open()
        tap("Name")
        rule.onNodeWithText("Name of the file").assertIsDisplayed()
        systemBack()
        rule.onNodeWithText("Name of the file").assertDoesNotExist()
        rule.onNodeWithText("Download report").assertIsDisplayed()
        systemBack()
        rule.onNodeWithText("Download report").assertDoesNotExist()
        assertFalse(isBack)
        systemBack()
        assertTrue(isBack)
    }

    // Annotation 2: the name follows the dates and the language until it is edited.
    @Test
    fun name_followsTheDates_untilItIsMine() {
        open()
        tap("Dates")
        tap("Last month")
        rule.onNodeWithText("April 2026 report").assertExists()
        tap("Name")
        rule.onNodeWithContentDescription("Name").performTextClearance()
        rule.onNodeWithContentDescription("Name").performTextInput("Home: spring/")
        tapButton("Use")
        rule.onNodeWithText("Home spring").assertExists()
        tap("This month")
        rule.onNodeWithText("Home spring").assertExists()
        tap("Name")
        rule.onNodeWithContentDescription("Name").performTextClearance()
        tapButton("Use")
        rule.onNodeWithText("May 2026 report").assertExists()
    }

    @Test
    fun language_changesTheSuggestedName_andFoldsAgain() {
        open()
        tap("Language")
        tap("ไทย")
        assertEquals("th", choices.download.language)
        rule.onNodeWithText("English").assertDoesNotExist()
        rule.onNodeWithText("May 2026 report").assertDoesNotExist()
    }

    // C19
    @Test
    fun password_isSetOnlyWhenBothMatch_andCanBeTakenAway() {
        open()
        tap("Password")
        rule.onNodeWithContentDescription("Password").performTextInput("abcd")
        rule.onNodeWithContentDescription("Type it again").performTextInput("abce")
        rule.onNodeWithText("The two passwords are different").assertIsDisplayed()
        rule.onNode(hasText("Set") and hasClickAction()).assertIsNotEnabled()
        rule.onNodeWithContentDescription("Type it again").performTextClearance()
        rule.onNodeWithContentDescription("Type it again").performTextInput("abcd")
        tapButton("Set")
        rule.onNodeWithText("protected by your password", substring = true).assertExists()
        tap("Password")
        rule.onNodeWithContentDescription("Password").performTextClearance()
        rule.onNodeWithContentDescription("Type it again").performTextClearance()
        tapButton("Remove")
        rule.onNodeWithText("not protected by your PIN", substring = true).assertExists()
    }

    // R22: the app locking takes the page away.
    @Test
    fun leavingThePage_closesTheBuilder_andForgetsThePassword() {
        open()
        rule.runOnIdle { session.visit(ReportSample.SundayFirst).download.password("secret") }
        isShown = false
        rule.waitForIdle()
        assertNull(builder())
        isShown = true
        rule.waitForIdle()
        openBuilder()
        assertNull(builder()?.form?.password)
    }

    // C21
    @Test
    fun nothingTicked_turnsBothButtonsOff() {
        open()
        listOf("Spending", "Money", "Plans and year").forEach(::clear)
        rule.onNodeWithText("Tick at least one part").assertIsDisplayed()
        rule.onNode(hasText("Save to phone") and hasClickAction()).assertIsNotEnabled()
        rule.onNode(hasText("Send") and hasClickAction()).assertIsNotEnabled()
        clear("Spending")
        rule.onNode(hasText("Save to phone") and hasClickAction()).assertIsEnabled()
    }

    // US-REP-8 scenario 12
    @Test
    fun send_comesFirst_andSaveIsAtTheEnd() {
        open()
        val send = rule.onNode(hasText("Send") and hasClickAction()).fetchSemanticsNode().boundsInRoot
        val save = rule.onNode(hasText("Save to phone") and hasClickAction()).fetchSemanticsNode().boundsInRoot
        assertTrue(send.right <= save.left)
        assertEquals(send.top, save.top, 1f)
    }

    // US-REP-8 scenario 12: stacked at large text, in the same order.
    @Test
    @Config(fontScale = 2f)
    fun largeText_stacksSendAboveSave() {
        open()
        val send = rule.onNode(hasText("Send") and hasClickAction()).fetchSemanticsNode().boundsInRoot
        val save = rule.onNode(hasText("Save to phone") and hasClickAction()).fetchSemanticsNode().boundsInRoot
        assertTrue(send.bottom <= save.top)
    }

    /** Taps the group's own tick; "Plans and year" is partly ticked, so it fills up first. */
    private fun clear(group: String) {
        val row = hasText(group) and isToggleable()
        if (group == "Plans and year") rule.onNode(row).performScrollTo().performClick()
        rule.onNode(row).performScrollTo().performClick()
        rule.waitForIdle()
    }

    // C20
    @Test
    fun bahtAlone_givesTotalsInBaht() {
        open()
        tap("Currencies")
        rule.onNode(hasText("USD") and isToggleable()).performScrollTo().performClick()
        rule.waitUntil(WAIT) { builder()?.content?.report?.homeCurrency == "THB" }
        rule.onNodeWithText("THB totals need THB ticked on its own.").assertDoesNotExist()
        tap("USD (home)")
        rule.waitUntil(WAIT) { builder()?.content?.report?.homeCurrency == "USD" }
    }

    @Test
    fun applyDefaults_bringsBackTheFirstSetup() {
        open()
        tap("CSV")
        assertEquals(ReportFormat.Csv, choices.download.format)
        tapButton("Apply defaults")
        assertEquals(ReportOptions(), choices.download)
    }

    // C30, C31
    @Test
    fun save_showsTheOverlay_thenHandsTheFileToTheShell() {
        hold = CompletableDeferred()
        open()
        tapButton("Save to phone")
        rule.onNodeWithText("Making your report…").assertIsDisplayed()
        hold.complete(Unit)
        rule.waitUntil(WAIT) { made != null }
        rule.waitForIdle()
        assertEquals(DownloadTarget.Save, made?.target)
        rule.onNodeWithText("Making your report…").assertDoesNotExist()
        rule.onNodeWithText("Download report").assertIsDisplayed()
    }

    // C32: back stops the file and nothing else.
    @Test
    fun back_whileMaking_returnsToTheBuilder() {
        hold = CompletableDeferred()
        open()
        tap("CSV")
        tapButton("Send")
        systemBack()
        rule.onNodeWithText("Making your report…").assertDoesNotExist()
        rule.onNodeWithText("Download report").assertIsDisplayed()
        assertEquals(ReportFormat.Csv, choices.download.format)
        tapButton("Send")
        tapButton("Cancel")
        rule.onNodeWithText("Making your report…").assertDoesNotExist()
        assertNull(made)
    }

    // C33
    @Test
    fun failure_offersToTryAgain() {
        isFull = true
        open()
        tapButton("Send")
        rule.waitUntil(WAIT) { builder()?.failed != null }
        rule.waitForIdle()
        isFull = false
        tapButton("Try again")
        rule.waitUntil(WAIT) { made != null }
        assertEquals(DownloadTarget.Send, made?.target)
    }

    private companion object {
        const val WAIT = 5_000L
    }
}
