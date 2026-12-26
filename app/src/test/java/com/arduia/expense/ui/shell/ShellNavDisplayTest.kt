package com.arduia.expense.ui.shell

import android.graphics.Bitmap
import android.provider.Settings
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.Text
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.getUnclippedBoundsInRoot
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.test.performClick
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.core.view.drawToBitmap
import androidx.test.core.app.ApplicationProvider
import com.arduia.expense.domain.Amount
import com.arduia.expense.domain.CurrencyCode
import com.arduia.expense.domain.Money
import com.arduia.expense.testing.ComposeUiTests
import com.arduia.expense.ui.more.BudgetOnScreen
import com.arduia.expense.ui.more.MoreBudgetScreen
import com.arduia.expense.ui.theme.ProArtboard
import com.arduia.expense.ui.theme.ProExpenseTheme
import com.arduia.expense.ui.theme.stepTransition
import com.arduia.expense.ui.theme.tabTransition
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.experimental.categories.Category
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/** REQ-UI-2 R4–R7 (C4, C5, C7, C8, C11) on the Navigation 3 shell (TD-UI-2). */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(qualifiers = "w${ProArtboard.PIXEL_9_PRO_WIDTH_DP}dp-h${ProArtboard.PIXEL_9_PRO_HEIGHT_DP}dp")
@Category(ComposeUiTests::class)
class ShellNavDisplayTest {
    @get:Rule
    val rule = createAndroidComposeRule<ComponentActivity>()

    private lateinit var stack: ShellBackStack

    private fun systemBack() = rule.runOnUiThread { rule.activity.onBackPressedDispatcher.onBackPressed() }

    private fun setShell(
        layoutDirection: LayoutDirection = LayoutDirection.Ltr,
        routeContent: @androidx.compose.runtime.Composable (ShellRoute) -> Unit = { route -> Screen(route) },
    ) {
        stack = ShellBackStack()
        rule.setContent {
            CompositionLocalProvider(LocalLayoutDirection provides layoutDirection) {
                ProExpenseTheme { ShellNavDisplay(backStack = stack, content = routeContent) }
            }
        }
    }

    @androidx.compose.runtime.Composable
    private fun Screen(route: ShellRoute) {
        Box(Modifier.fillMaxSize().testTag(route.id)) { Text(route.id) }
    }

    private fun leftOf(tag: String) = rule.onNodeWithTag(tag).getUnclippedBoundsInRoot().left

    // Pauses the clock and steps until the pushed screen is composed, then into the middle of its motion.
    private fun openMidTransition(route: ShellRoute) {
        rule.mainClock.autoAdvance = false
        rule.runOnUiThread { stack.open(route) }
        var frames = 0
        while (rule.onAllNodes(hasTestTag(route.id)).fetchSemanticsNodes().isEmpty() && frames < MAX_FRAMES) {
            rule.mainClock.advanceTimeByFrame()
            frames++
        }
        rule.mainClock.advanceTimeBy(MID_STEP_MILLIS)
    }

    @Test
    fun c4_push_slidesInFromTheEndEdge_thenRests() {
        setShell()
        val width = rule.onRoot().getUnclippedBoundsInRoot().let { it.right - it.left }

        openMidTransition(ShellRoute.Reports)
        val mid = leftOf(ShellRoute.Reports.id)
        rule.mainClock.advanceTimeBy(FULL_SCREEN_MILLIS)

        assertTrue("mid-push left $mid should be between 0 and $width", mid > 0.dp && mid < width)
        assertEquals(0.dp, leftOf(ShellRoute.Reports.id))
    }

    @Test
    fun c4_rtl_pushComesFromTheLeft() {
        setShell(layoutDirection = LayoutDirection.Rtl)

        openMidTransition(ShellRoute.Reports)

        assertTrue(leftOf(ShellRoute.Reports.id) < 0.dp)
    }

    @Test
    fun c4_systemBack_popsToTheScreenBelow() {
        setShell()
        rule.runOnUiThread { stack.open(ShellRoute.Reports) }
        rule.waitForIdle()

        systemBack()
        rule.waitForIdle()

        assertEquals(listOf(ShellRoute.Tabs), stack.entries.toList())
        rule.onNodeWithTag(ShellRoute.Tabs.id).assertIsDisplayed()
        rule.onNodeWithTag(ShellRoute.Reports.id).assertDoesNotExist()
    }

    @Test
    fun c5_tabSwitch_crossFadesInPlace_withoutSliding() {
        var tab by mutableStateOf("home")
        rule.setContent {
            ProExpenseTheme {
                val motion = ProExpenseTheme.motion
                AnimatedContent(targetState = tab, transitionSpec = { motion.tabTransition() }, label = "tabs") { t ->
                    Box(Modifier.fillMaxSize().testTag(t)) { Text(t) }
                }
            }
        }
        rule.mainClock.autoAdvance = false
        rule.runOnUiThread { tab = "more" }
        var frames = 0
        while (rule.onAllNodes(hasTestTag("more")).fetchSemanticsNodes().isEmpty() && frames < MAX_FRAMES) {
            rule.mainClock.advanceTimeByFrame()
            frames++
        }
        rule.mainClock.advanceTimeBy(MID_STEP_MILLIS)

        assertEquals(0f, leftOf("more").value, 0.5f)
        assertEquals(0f, leftOf("home").value, 0.5f)
        rule.mainClock.autoAdvance = true
        rule.waitForIdle()
        assertTrue(rule.onAllNodes(hasTestTag("home")).fetchSemanticsNodes().isEmpty())
    }

    // The window behind the app is blue (theme windowBackground). Both screens are black, so any blue
    // in a frame is the window showing through — the blue blink seen switching Home → Journal.
    @Test
    fun c5_tabSwitch_neverShowsTheWindowBehind() {
        var tab by mutableStateOf("home")
        rule.setContent {
            Box(Modifier.fillMaxSize().background(WINDOW_BLUE)) {
                ProExpenseTheme {
                    val motion = ProExpenseTheme.motion
                    AnimatedContent(
                        targetState = tab,
                        transitionSpec = { motion.tabTransition() },
                        label = "tabs",
                    ) { t ->
                        Box(Modifier.fillMaxSize().testTag(t).background(Color.Black))
                    }
                }
            }
        }
        rule.mainClock.autoAdvance = false

        rule.runOnUiThread { tab = "journal" }

        assertNoWindowShowsThrough()
    }

    @Test
    fun c4_pushAndPop_neverShowTheWindowBehind() {
        stack = ShellBackStack()
        rule.setContent {
            Box(Modifier.fillMaxSize().background(WINDOW_BLUE)) {
                ProExpenseTheme {
                    ShellNavDisplay(backStack = stack) { route ->
                        Box(Modifier.fillMaxSize().background(Color.Black))
                    }
                }
            }
        }
        rule.mainClock.autoAdvance = false

        rule.runOnUiThread { stack.open(ShellRoute.Reports) }
        assertNoWindowShowsThrough()
        rule.runOnUiThread { stack.pop() }
        assertNoWindowShowsThrough()
    }

    // R9 backstop: an entry that paints nothing still shows the theme paper, never the window.
    @Test
    fun c12_entryWithoutABackground_stillHidesTheWindow() {
        var paper = Color.Unspecified
        stack = ShellBackStack()
        rule.setContent {
            Box(Modifier.fillMaxSize().background(WINDOW_BLUE)) {
                ProExpenseTheme {
                    paper = ProExpenseTheme.colors.paper
                    ShellNavDisplay(backStack = stack) { _ -> }
                }
            }
        }
        rule.runOnUiThread { stack.open(ShellRoute.Reports) }
        rule.waitForIdle()

        val pixels = drawFrame()
        val middle = Color(pixels.getPixel(pixels.width / 2, pixels.height / 2))

        assertEquals(paper.toArgb(), middle.toArgb())
    }

    // NavDisplay sets the z-order of its own scenes (the leaving one stays on top on pop and
    // predictive back), so this guards Navigation 3; the flow test below guards NavMotion's order.
    @Test
    fun c4_pop_theLeavingScreenSlidesOffAboveTheOneBelow() {
        stack = ShellBackStack()
        rule.setContent {
            ProExpenseTheme {
                ShellNavDisplay(backStack = stack) { route ->
                    Box(Modifier.fillMaxSize().background(if (route == ShellRoute.Tabs) Color.Red else Color.Green))
                }
            }
        }
        rule.runOnUiThread { stack.open(ShellRoute.Reports) }
        rule.waitForIdle()
        rule.mainClock.autoAdvance = false

        rule.runOnUiThread { stack.pop() }

        assertLeavingScreenOnTop(leaving = Color.Green)
    }

    @Test
    fun c13_flowStepBack_theLeavingStepSlidesOffAboveTheOneBelow() {
        var step by mutableIntStateOf(1)
        rule.setContent {
            ProExpenseTheme {
                val motion = ProExpenseTheme.motion
                AnimatedContent(
                    targetState = step,
                    transitionSpec = { motion.stepTransition(initialState, targetState) },
                    label = "steps",
                ) { s ->
                    Box(Modifier.fillMaxSize().background(if (s == 0) Color.Red else Color.Green))
                }
            }
        }
        rule.waitForIdle()
        rule.mainClock.autoAdvance = false

        rule.runOnUiThread { step = 0 }

        assertLeavingScreenOnTop(leaving = Color.Green)
    }

    @Test
    fun c13_reduceMotion_fadeOver_neverShowsTheWindowBehind() {
        var step by mutableIntStateOf(0)
        rule.setContent {
            Box(Modifier.fillMaxSize().background(WINDOW_BLUE)) {
                ProExpenseTheme {
                    val motion = ProExpenseTheme.motion
                    AnimatedContent(
                        targetState = step,
                        transitionSpec = { motion.stepTransition(initialState, targetState, reduceMotion = true) },
                        label = "steps",
                    ) { s ->
                        Box(Modifier.fillMaxSize().testTag("step$s").background(Color.Black))
                    }
                }
            }
        }
        rule.mainClock.autoAdvance = false

        rule.runOnUiThread { step = 1 }
        assertNoWindowShowsThrough()
        rule.runOnUiThread { step = 0 }
        assertNoWindowShowsThrough()
    }

    // Early in a pop both screens cover the middle of the screen: whichever is drawn on top shows there.
    private fun assertLeavingScreenOnTop(leaving: Color) {
        var pixels = drawFrame()
        repeat(POP_PROBE_FRAMES) {
            rule.mainClock.advanceTimeByFrame()
            pixels = drawFrame()
        }
        val middle = Color(pixels.getPixel(pixels.width / 2, pixels.height / 2))

        assertTrue(
            "middle early in the pop should be the leaving screen ($leaving), was $middle",
            if (leaving == Color.Green) middle.green > middle.red else middle.red > middle.green,
        )
    }

    // Drawing every frame keeps the paused clock's animations advancing as they would on screen.
    private fun drawFrame(): Bitmap {
        var bitmap: Bitmap? = null
        rule.runOnUiThread {
            bitmap =
                rule.activity.window.decorView
                    .drawToBitmap()
        }
        return checkNotNull(bitmap)
    }

    private fun assertNoWindowShowsThrough() {
        var frame = 0
        while (frame * FRAME_MILLIS <= FULL_SCREEN_MILLIS + FRAME_MILLIS) {
            rule.mainClock.advanceTimeByFrame()
            val pixels = drawFrame()
            for (i in 1 until SAMPLES) {
                for (j in 1 until SAMPLES) {
                    val c = Color(pixels.getPixel(pixels.width * i / SAMPLES, pixels.height * j / SAMPLES))
                    assertTrue(
                        "frame $frame at ($i,$j): window blue shows through ($c)",
                        c.blue < BLEED_TOLERANCE,
                    )
                }
            }
            frame++
        }
    }

    @Test
    fun c7_reduceMotion_fadesWithoutSliding() {
        Settings.Global.putFloat(
            ApplicationProvider.getApplicationContext<android.content.Context>().contentResolver,
            Settings.Global.ANIMATOR_DURATION_SCALE,
            0f,
        )
        setShell()

        openMidTransition(ShellRoute.Reports)

        assertEquals(0.dp, leftOf(ShellRoute.Reports.id))
    }

    @Test
    fun c8_backDuringPush_landsOnTheScreenBelow() {
        setShell()
        openMidTransition(ShellRoute.Loan)

        systemBack()
        rule.mainClock.autoAdvance = true
        rule.waitForIdle()

        assertEquals(listOf(ShellRoute.Tabs), stack.entries.toList())
        rule.onNodeWithTag(ShellRoute.Loan.id).assertDoesNotExist()
    }

    @Test
    fun nestedBackHandler_insideAnEntry_winsOverThePop() {
        var innerBacks by mutableIntStateOf(0)
        setShell { route ->
            Screen(route)
            if (route == ShellRoute.Loan) BackHandler { innerBacks++ }
        }
        rule.runOnUiThread { stack.open(ShellRoute.Loan) }
        rule.waitForIdle()

        systemBack()
        rule.waitForIdle()

        assertEquals(1, innerBacks)
        assertEquals(ShellRoute.Loan, stack.top)
    }

    @Test
    fun atTheRoot_backIsLeftToTheRootEntry() {
        var rootBacks by mutableIntStateOf(0)
        setShell { route ->
            Screen(route)
            if (route == ShellRoute.Tabs) BackHandler { rootBacks++ }
        }

        systemBack()
        rule.waitForIdle()

        assertEquals(1, rootBacks)
    }

    @Test
    fun c11_coveredEntry_keepsItsSaveableState() {
        setShell { route ->
            var typed by rememberSaveable { mutableStateOf("") }
            Box(Modifier.fillMaxSize().testTag(route.id)) { Text("${route.id}:$typed") }
            if (route == ShellRoute.QuickLog && typed.isEmpty()) typed = "12.50"
        }
        rule.runOnUiThread { stack.open(ShellRoute.QuickLog) }
        rule.waitForIdle()
        rule.runOnUiThread { stack.open(ShellRoute.Categories) }
        rule.waitForIdle()

        systemBack()
        rule.waitForIdle()

        rule.onNodeWithTag(ShellRoute.QuickLog.id).assertIsDisplayed()
        rule
            .onNode(
                androidx.compose.ui.test
                    .hasText("quick-log:12.50"),
            ).assertIsDisplayed()
    }

    // REQ-UI-6 R9: opened from Home or from Reports, back leaves the budget's keypad before the budget itself.
    @Test
    fun budgetKeypad_backReturnsToTheAmount_thenToWhereItWasOpenedFrom() {
        listOf(ShellRoute.Tabs, ShellRoute.Reports).forEachIndexed { turn, opener ->
            if (turn == 0) {
                setShell { route ->
                    if (route == ShellRoute.HomeBudget) {
                        MoreBudgetScreen(
                            budget = BudgetOnScreen.Known(Money(Amount(250_000), CurrencyCode("USD"))),
                            homeCurrency = CurrencyCode("USD"),
                            onSave = { true },
                            onBack = { stack.close(ShellRoute.HomeBudget) },
                        )
                    } else {
                        Screen(route)
                    }
                }
            }
            rule.runOnUiThread {
                if (opener != ShellRoute.Tabs) stack.open(opener)
                stack.open(ShellRoute.HomeBudget)
            }
            rule.onNodeWithText("Edit budget").performClick()
            rule.onNodeWithText("7").assertIsDisplayed()

            systemBack()
            rule.waitForIdle()
            assertEquals(ShellRoute.HomeBudget, stack.entries.last())
            rule.onNodeWithText("7").assertDoesNotExist()
            rule.onNodeWithText("Edit budget").assertIsDisplayed()

            systemBack()
            rule.waitForIdle()
            assertEquals(opener, stack.entries.last())
            rule.onNodeWithText("Edit budget").assertDoesNotExist()
        }
    }

    private companion object {
        const val MAX_FRAMES = 20
        const val FRAME_MILLIS = 16L
        const val SAMPLES = 8
        const val POP_PROBE_FRAMES = 4
        const val BLEED_TOLERANCE = 0.03f
        val WINDOW_BLUE = Color(0xFF2196F3)
        const val MID_STEP_MILLIS = 32L
        const val FULL_SCREEN_MILLIS = 400L
    }
}
