package com.arduia.expense.ui.reports

import android.content.Context
import android.provider.Settings
import androidx.activity.ComponentActivity
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.getUnclippedBoundsInRoot
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.unit.dp
import androidx.test.core.app.ApplicationProvider
import com.arduia.expense.data.Result
import com.arduia.expense.feature.reports.ReportBuilder
import com.arduia.expense.feature.reports.ReportChoicesStore
import com.arduia.expense.feature.reports.ReportInputs
import com.arduia.expense.feature.reports.ReportMaker
import com.arduia.expense.feature.reports.ReportOptions
import com.arduia.expense.feature.reports.ReportSources
import com.arduia.expense.feature.reports.ReportTab
import com.arduia.expense.feature.reports.ReportsSource
import com.arduia.expense.feature.reports.entry.ReportsFeatureUi
import com.arduia.expense.feature.reports.entry.ReportsLinks
import com.arduia.expense.feature.reports.entry.ReportsSession
import com.arduia.expense.feature.reports.ui.preview.ReportSample
import com.arduia.expense.feature.reports.words.ReportCategoryLook
import com.arduia.expense.testing.ComposeUiTests
import com.arduia.expense.ui.shell.ShellBackStack
import com.arduia.expense.ui.shell.ShellNavDisplay
import com.arduia.expense.ui.shell.ShellRoute
import com.arduia.expense.ui.shell.rememberRouteArrived
import com.arduia.expense.ui.theme.ProExpenseTheme
import io.mockk.mockk
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.onStart
import kotlinx.coroutines.plus
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.TestCoroutineScheduler
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.datetime.TimeZone
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.experimental.categories.Category
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

/** REQ-UI-6 R11–R13 through the app's real navigation: every frame from the tap to the finished page. */
@OptIn(ExperimentalCoroutinesApi::class, ExperimentalTestApi::class)
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [33], qualifiers = "w400dp-h1600dp")
@Category(ComposeUiTests::class)
class ReportsOpeningTest {
    private val clock = TestCoroutineScheduler()

    @get:Rule
    val rule = createAndroidComposeRule<ComponentActivity>(UnconfinedTestDispatcher(clock))

    private val choices =
        object : ReportChoicesStore {
            override var lastTab = ReportTab.Spending
            override var download = ReportOptions()
        }
    private val data = MutableStateFlow(answer(ReportSample.sources))
    private val entry = ShellRoute.Record("shoes")
    private lateinit var stack: ShellBackStack
    private lateinit var session: ReportsSession

    /** Where the page stood each time reading began. */
    private val readAt = mutableListOf<Float>()

    private enum class Seen { Loading, Page, FirstUse, Error, Junk }

    private fun answer(sources: ReportSources): Result<ReportInputs> =
        Result.Success(ReportInputs(sources, ReportSample.Today, TimeZone.UTC))

    private fun isShown(text: String) = rule.onAllNodes(hasText(text)).fetchSemanticsNodes().isNotEmpty()

    /** What Reports shows in this frame; the short fade shows two of them at once. */
    private fun seenNow(): Set<Seen> {
        val seen =
            buildSet {
                if (isShown(LOADING)) add(Seen.Loading)
                if (isShown("Highest day")) add(Seen.Page)
                if (isShown(FIRST)) add(Seen.FirstUse)
                if (isShown(AGAIN)) add(Seen.Error)
            }
        val hasPageParts = isShown("Last month") || isShown("Download") || isShown("Cancel")
        return if (seen.isEmpty() || (seen == setOf(Seen.Loading) && hasPageParts)) setOf(Seen.Junk) else seen
    }

    private fun setShell(vararg open: ShellRoute) {
        stack = ShellBackStack(open.toList())
        val source =
            ReportsSource(
                inputs = {
                    data.onStart {
                        readAt +=
                            rule
                                .onNode(hasTestTag(TAG))
                                .getUnclippedBoundsInRoot()
                                .left.value
                    }
                },
                refresh = {},
                build = { inputs, period -> ReportBuilder.build(inputs, period) },
            )
        rule.setContent {
            val scope = rememberCoroutineScope() + StandardTestDispatcher(clock)
            if (!::session.isInitialized) {
                val maker = ReportMaker(mockk(), mockk())
                session = ReportsSession(scope, { source }, { flowOf(ReportCategoryLook()) }, choices, { maker })
            }
            ProExpenseTheme {
                ShellNavDisplay(stack) { route ->
                    if (route == ShellRoute.Reports) {
                        Box(Modifier.fillMaxSize().testTag(TAG)) {
                            ReportsFeatureUi.ReportsFlow(
                                session = session,
                                links = ReportsLinks(onBack = { stack.close(ShellRoute.Reports) }),
                                isArrived = rememberRouteArrived(),
                            )
                        }
                    } else {
                        Box(Modifier.fillMaxSize().testTag(route.id))
                    }
                }
            }
        }
    }

    /** Frame by frame until [last] is alone on the screen, leaving out repeats. */
    private fun framesUntil(
        last: Seen,
        start: () -> Unit,
    ): List<Set<Seen>> {
        rule.mainClock.autoAdvance = false
        rule.runOnUiThread(start)
        val frames = mutableListOf<Set<Seen>>()
        val deadline = System.currentTimeMillis() + WAIT_MILLIS
        while (frames.lastOrNull() != setOf(last)) {
            assertTrue("still $frames", System.currentTimeMillis() < deadline)
            rule.mainClock.advanceTimeByFrame()
            // The report is built on a real worker thread, which this clock does not move.
            if (rule.mainClock.currentTime % WORKER_EVERY == 0L) Thread.sleep(1)
            if (rule.onAllNodes(hasTestTag(TAG)).fetchSemanticsNodes().isEmpty()) continue
            seenNow().let { if (it != frames.lastOrNull()) frames += it }
        }
        rule.mainClock.autoAdvance = true
        return frames
    }

    private val loadingThenPage = listOf(setOf(Seen.Loading), setOf(Seen.Loading, Seen.Page), setOf(Seen.Page))

    private fun assertLoadingThen(
        end: Seen,
        frames: List<Set<Seen>>,
    ) {
        assertEquals(loadingThenPage.map { step -> step.map { if (it == Seen.Page) end else it }.toSet() }, frames)
    }

    // T6, T7 / C17
    @Test
    fun open_showsLoading_thenTheWholePage_andReadsOnlyOnceInPlace() {
        setShell()
        val started = rule.mainClock.currentTime
        assertLoadingThen(Seen.Page, framesUntil(Seen.Page) { stack.open(ShellRoute.Reports) })
        assertEquals(listOf(0f), readAt)
        assertTrue(rule.mainClock.currentTime - started >= LOADING_MILLIS)
    }

    @Test
    fun open_withReducedMotion_isTheSame() {
        Settings.Global.putFloat(
            ApplicationProvider.getApplicationContext<Context>().contentResolver,
            Settings.Global.ANIMATOR_DURATION_SCALE,
            0f,
        )
        setShell()
        assertLoadingThen(Seen.Page, framesUntil(Seen.Page) { stack.open(ShellRoute.Reports) })
        assertEquals(1, readAt.size)
    }

    // Restored by Android, Reports is the screen the app starts on: there is no way in to wait for.
    @Test
    fun open_withoutAWayIn_stillArrives() {
        setShell(ShellRoute.Reports)
        assertEquals(setOf(Seen.Page), framesUntil(Seen.Page) {}.last())
        assertEquals(1, readAt.size)
    }

    // The month-ready reminder replaces what is on top while a slide may still be running.
    @Test
    fun open_whileAnotherScreenIsStillSlidingIn_stillArrives() {
        setShell()
        rule.mainClock.autoAdvance = false
        rule.runOnUiThread { stack.open(entry) }
        repeat(FEW_FRAMES) { rule.mainClock.advanceTimeByFrame() }
        val frames =
            framesUntil(Seen.Page) {
                stack.close(entry)
                stack.open(ShellRoute.Reports)
            }
        assertLoadingThen(Seen.Page, frames)
    }

    // C18
    @Test
    fun open_withNothingLogged_goesFromLoadingToTheFirstMessage() {
        data.value = answer(ReportSources())
        setShell()
        assertLoadingThen(Seen.FirstUse, framesUntil(Seen.FirstUse) { stack.open(ShellRoute.Reports) })
    }

    // T8 / C19
    @Test
    fun open_thatFails_offersTryAgain_whichLoadsAgain() {
        data.value = Result.Error("no")
        setShell()
        assertLoadingThen(Seen.Error, framesUntil(Seen.Error) { stack.open(ShellRoute.Reports) })

        rule.mainClock.autoAdvance = false
        rule.onNodeWithText(AGAIN).performClick()
        // Only after the tap: Reports still listens after a failure, and would show the page by itself.
        val frames =
            framesUntil(Seen.Page) { data.value = answer(ReportSample.sources) }
                .dropWhile { it == setOf(Seen.Error) }
        assertEquals(listOf(setOf(Seen.Loading, Seen.Error)) + loadingThenPage, frames)
    }

    // C20
    @Test
    fun backWhileLoading_leaves() {
        setShell()
        rule.mainClock.autoAdvance = false
        rule.runOnUiThread { stack.open(ShellRoute.Reports) }
        while (!isShown(LOADING)) rule.mainClock.advanceTimeByFrame()
        rule.runOnUiThread { rule.activity.onBackPressedDispatcher.onBackPressed() }
        rule.runOnIdle { assertFalse(ShellRoute.Reports in stack) }
    }

    // T9 / C21
    @Test
    fun backFromAnEntry_showsThePageAsItWas_withoutLoading() {
        setShell()
        framesUntil(Seen.Page) { stack.open(ShellRoute.Reports) }
        rule.runOnUiThread { stack.open(entry) }
        rule.waitForIdle()
        rule.onNode(hasTestTag(TAG)).assertDoesNotExist()

        assertEquals(listOf(setOf(Seen.Page)), framesUntil(Seen.Page) { stack.pop() })
        rule.waitForIdle()
        assertEquals(setOf(Seen.Page), seenNow())
        assertEquals(1, readAt.size)
        assertEquals(0.dp, rule.onNode(hasTestTag(TAG)).getUnclippedBoundsInRoot().left)
    }

    private companion object {
        const val TAG = "reports"
        const val LOADING = "Loading your report"
        const val FIRST = "Log your first expense"
        const val AGAIN = "Try again"
        const val LOADING_MILLIS = 300L
        const val WAIT_MILLIS = 20_000L
        const val WORKER_EVERY = 2L
        const val FEW_FRAMES = 5
    }
}
