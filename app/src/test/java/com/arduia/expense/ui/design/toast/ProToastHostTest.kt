package com.arduia.expense.ui.design.toast

import android.provider.Settings
import androidx.activity.ComponentActivity
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.platform.AccessibilityManager
import androidx.compose.ui.platform.LocalAccessibilityManager
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.assert
import androidx.compose.ui.test.assertHeightIsAtLeast
import androidx.compose.ui.test.assertWidthIsAtLeast
import androidx.compose.ui.test.getUnclippedBoundsInRoot
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performSemanticsAction
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.unit.dp
import com.arduia.expense.testing.ComposeUiTests
import com.arduia.expense.ui.design.ProToastAction
import com.arduia.expense.ui.design.ProToastData
import com.arduia.expense.ui.design.ProToastHost
import com.arduia.expense.ui.design.ProToastKind
import com.arduia.expense.ui.theme.ProExpenseTheme
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.experimental.categories.Category
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/** REQ-UI-5 R6–R9, R12 and the TD-UI-5 state matrix, one frame at a time: what is on screen in every frame. */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [33])
@Category(ComposeUiTests::class)
class ProToastHostTest {
    @get:Rule
    val rule = createAndroidComposeRule<ComponentActivity>()

    private var first by mutableStateOf<ProToastData?>(null)
    private var second by mutableStateOf<ProToastData?>(null)
    private var secondHostShown by mutableStateOf(true)
    private var firstDismissed = 0
    private var undone = 0

    private val undo = ProToastAction(UNDO) { undone++ }

    @Before
    fun stepTheClockByHand() {
        rule.mainClock.autoAdvance = false
    }

    private fun show(accessibility: AccessibilityManager? = null) {
        rule.setContent {
            CompositionLocalProvider(LocalAccessibilityManager provides accessibility) {
                ProExpenseTheme {
                    ProToastHost(
                        toast = first,
                        onDismiss = {
                            firstDismissed++
                            first = null
                        },
                    )
                    if (secondHostShown) ProToastHost(toast = second, onDismiss = { second = null })
                }
            }
        }
        rule.mainClock.advanceTimeByFrame()
    }

    /** The texts on screen in each frame of the next [millis]. */
    private fun frames(millis: Long): List<List<String>> {
        val end = rule.mainClock.currentTime + millis
        return buildList {
            while (rule.mainClock.currentTime < end) {
                rule.mainClock.advanceTimeByFrame()
                add(TEXTS.filter { isShown(it) })
            }
        }
    }

    private fun isShown(text: String) = rule.onAllNodesWithText(text).fetchSemanticsNodes().isNotEmpty()

    /** How long [text] is on screen from now, or null when it is still there after [limit]. */
    private fun millisUntilGone(
        text: String,
        limit: Long = 40_000,
    ): Long? {
        val start = rule.mainClock.currentTime
        while (!isShown(text) && rule.mainClock.currentTime - start < MAX_WAIT) rule.mainClock.advanceTimeByFrame()
        assertTrue("$text never appeared", isShown(text))
        while (rule.mainClock.currentTime - start < limit) {
            rule.mainClock.advanceTimeByFrame()
            if (!isShown(text)) return rule.mainClock.currentTime - start
        }
        return null
    }

    private fun assertAbout(
        expected: Long,
        actual: Long?,
    ) = assertTrue("expected about $expected ms, was $actual", actual != null && actual in expected..expected + SLACK)

    private fun saved() = ProToastData(ProToastKind.Done, SAVED)

    private fun deleted() = ProToastData(ProToastKind.Removed, DELETED, action = undo)

    @Test
    fun c1_c8_staysItsTime_andKeepsItsTextUntilItHasLeft() {
        show()
        first = saved()

        assertAbout(3_000, millisUntilGone(SAVED))

        assertEquals(1, firstDismissed)
        assertNull(first)
    }

    @Test
    fun r8_risesIn_andLeavesTheSameWay() {
        show()
        first = saved()
        val tops = mutableListOf<Float>()

        fun record() {
            rule.mainClock.advanceTimeByFrame()
            if (isShown(SAVED)) {
                tops +=
                    rule
                        .onNodeWithText(SAVED)
                        .getUnclippedBoundsInRoot()
                        .top.value
            }
        }
        repeat(FRAMES_TO_SETTLE) { record() }
        val settled = tops.last()
        assertTrue("enters from below", tops.first() > settled)

        tops.clear()
        first = null
        repeat(FRAMES_TO_SETTLE) { record() }
        assertTrue("leaves downwards", tops.isNotEmpty() && tops.last() > settled)
    }

    @Test
    fun c13_reducedMotion_onlyFades() {
        Settings.Global.putFloat(rule.activity.contentResolver, Settings.Global.ANIMATOR_DURATION_SCALE, 0f)
        show()
        first = saved()
        val tops =
            (0..FRAMES_TO_SETTLE).mapNotNull {
                rule.mainClock.advanceTimeByFrame()
                if (isShown(SAVED)) rule.onNodeWithText(SAVED).getUnclippedBoundsInRoot().top else null
            }
        assertEquals(1, tops.distinct().size)
    }

    @Test
    fun r7_aNewToast_neverSitsOverTheOldAction() {
        show()
        first = deleted()
        assertEquals(listOf(DELETED, UNDO), frames(500).last())

        first = saved()
        val seen = frames(1_000)

        assertTrue("$seen", seen.drop(1).all { it == listOf(SAVED) })
        assertAbout(2_000, millisUntilGone(SAVED))
        assertEquals(0, undone)
    }

    @Test
    fun c5_theSameTextAgain_startsItsOwnFullTime() {
        show()
        first = saved()
        frames(2_000)

        first = saved()

        assertAbout(3_000, millisUntilGone(SAVED))
    }

    @Test
    fun c6_aToastInAnotherHost_takesTheTurn_andThereIsNeverASecondBar() {
        show()
        first = deleted()
        frames(1_000)

        second = saved()
        val seen = frames(1_000)

        assertTrue("$seen", seen.none { DELETED in it && SAVED in it })
        assertEquals(listOf(SAVED), seen.last())
        assertNull("the replaced Undo is no longer offered", first)
        assertEquals(1, firstDismissed)
        assertEquals(0, undone)
    }

    @Test
    fun r7_theFirstHostCanTakeTheTurnBack() {
        show()
        first = saved()
        frames(500)
        second = deleted()
        frames(500)

        first = saved()

        assertEquals(listOf(SAVED), frames(500).last())
        assertNull(second)
    }

    @Test
    fun r11_aHostThatLeavesTheScreen_endsItsToast() {
        show()
        second = deleted()
        frames(500)

        secondHostShown = false
        frames(100)
        assertNull(second)

        secondHostShown = true
        assertTrue(frames(500).all { it.isEmpty() })
    }

    @Test
    fun r6_holding_stopsTheTime() {
        show()
        first = saved()
        frames(1_000)

        rule.onNodeWithText(SAVED).performTouchInput { down(center) }
        assertTrue(frames(10_000).all { it == listOf(SAVED) })
        rule.onNodeWithText(SAVED).performTouchInput { up() }

        assertAbout(2_000, millisUntilGone(SAVED))
    }

    private fun drag(
        by: Offset,
        moves: Int = 10,
    ) = rule.onNodeWithText(DELETED).performTouchInput {
        down(center)
        repeat(moves) { moveBy(by / moves.toFloat(), delayMillis = 100) }
        advanceEventTime(200)
        up()
    }

    @Test
    fun c7_swipingItAway_leavesTheEntryDeleted() {
        for (by in listOf(Offset(250f, 0f), Offset(-250f, 0f), Offset(0f, 80f))) {
            firstDismissed = 0
            if (!isComposed) show().also { isComposed = true }
            first = deleted()
            frames(500)

            drag(by)
            frames(500)

            assertFalse("swipe $by", isShown(DELETED))
            assertEquals("swipe $by", 1, firstDismissed)
        }
        assertEquals(0, undone)
    }

    private var isComposed = false

    @Test
    fun r9_aShortDragOrAnUpwardOne_springsBack() {
        show()
        first = deleted()
        frames(500)
        val before = rule.onNodeWithText(DELETED).getUnclippedBoundsInRoot()

        for (by in listOf(Offset(40f, 0f), Offset(0f, -200f))) {
            drag(by)
            frames(600)
            assertEquals("drag $by", before, rule.onNodeWithText(DELETED).getUnclippedBoundsInRoot())
        }
        assertEquals(0, firstDismissed)
    }

    @Test
    fun c3_theAction_runsOnce() {
        show()
        first = deleted()
        frames(500)

        rule.onNodeWithText(UNDO).performClick()
        frames(100)

        assertEquals(1, undone)
    }

    @Test
    fun c11_aLongerActionTimeSetInThePhone_wins() {
        show(
            object : AccessibilityManager {
                override fun calculateRecommendedTimeoutMillis(
                    originalTimeoutMillis: Long,
                    containsIcons: Boolean,
                    containsText: Boolean,
                    containsControls: Boolean,
                ) = if (containsControls) 30_000L else originalTimeoutMillis
            },
        )
        first = deleted()

        assertAbout(30_000, millisUntilGone(DELETED))
    }

    @Test
    fun c12_aProblemIsSpokenAsOne_andTheOthersPolitely() {
        show()
        first = ProToastData(ProToastKind.Problem, "Couldn't delete this entry. Try again.")
        frames(500)
        rule
            .onNodeWithContentDescription("Problem: Couldn't delete this entry. Try again.")
            .assert(SemanticsMatcher.expectValue(SemanticsProperties.LiveRegion, LiveRegionMode.Assertive))

        first = deleted()
        frames(500)
        rule
            .onNodeWithText(DELETED)
            .assert(SemanticsMatcher.expectValue(SemanticsProperties.LiveRegion, LiveRegionMode.Polite))
        rule.onNodeWithText(UNDO).assertHeightIsAtLeast(48.dp).assertWidthIsAtLeast(48.dp)
    }

    @Test
    fun r9_screenReaderDismiss_putsItAway() {
        show()
        first = deleted()
        frames(500)

        rule.onNodeWithText(DELETED).performSemanticsAction(SemanticsActions.Dismiss)
        frames(500)

        assertFalse(isShown(DELETED))
        assertEquals(0, undone)
    }

    private companion object {
        const val SAVED = "Expense saved"
        const val DELETED = "“Bus to office” deleted"
        const val UNDO = "Undo"
        val TEXTS = listOf(SAVED, DELETED, UNDO)
        const val FRAMES_TO_SETTLE = 20
        const val MAX_WAIT = 300L

        // The timer's own step, the movement out and a few frames.
        const val SLACK = 450L
    }
}
