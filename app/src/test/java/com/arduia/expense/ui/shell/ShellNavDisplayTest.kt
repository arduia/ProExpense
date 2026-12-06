package com.arduia.expense.ui.shell

import android.provider.Settings
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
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
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.getUnclippedBoundsInRoot
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.test.core.app.ApplicationProvider
import com.arduia.expense.testing.ComposeUiTests
import com.arduia.expense.ui.theme.ProArtboard
import com.arduia.expense.ui.theme.ProExpenseTheme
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
        openMidTransition(ShellRoute.Debt)

        systemBack()
        rule.mainClock.autoAdvance = true
        rule.waitForIdle()

        assertEquals(listOf(ShellRoute.Tabs), stack.entries.toList())
        rule.onNodeWithTag(ShellRoute.Debt.id).assertDoesNotExist()
    }

    @Test
    fun nestedBackHandler_insideAnEntry_winsOverThePop() {
        var innerBacks by mutableIntStateOf(0)
        setShell { route ->
            Screen(route)
            if (route == ShellRoute.Debt) BackHandler { innerBacks++ }
        }
        rule.runOnUiThread { stack.open(ShellRoute.Debt) }
        rule.waitForIdle()

        systemBack()
        rule.waitForIdle()

        assertEquals(1, innerBacks)
        assertEquals(ShellRoute.Debt, stack.top)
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

    private companion object {
        const val MAX_FRAMES = 20
        const val MID_STEP_MILLIS = 32L
        const val FULL_SCREEN_MILLIS = 400L
    }
}
