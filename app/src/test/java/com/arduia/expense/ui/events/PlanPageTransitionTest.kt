package com.arduia.expense.ui.events

import androidx.activity.ComponentActivity
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.test.assertHeightIsAtLeast
import androidx.compose.ui.test.getBoundsInRoot
import androidx.compose.ui.test.junit4.StateRestorationTester
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.unit.dp
import com.arduia.expense.feature.plan.ui.detail.PlanDetailScreen
import com.arduia.expense.feature.plan.ui.detail.PlanPageActions
import com.arduia.expense.feature.plan.ui.detail.PlanPageUi
import com.arduia.expense.feature.plan.ui.detail.previewClosedPage
import com.arduia.expense.feature.plan.ui.detail.previewEventPage
import com.arduia.expense.feature.plan.ui.detail.previewGroupPage
import com.arduia.expense.feature.plan.ui.detail.previewTripPage
import com.arduia.expense.testing.ComposeUiTests
import com.arduia.expense.ui.theme.ProArtboard
import com.arduia.expense.ui.theme.ProExpenseTheme
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.experimental.categories.Category
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

// REQ-PLN-6 R6–R8 and its state matrix — the About section on a plan's page, frame by frame.
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [33], qualifiers = "w${ProArtboard.PIXEL_9_PRO_WIDTH_DP}dp-h${ProArtboard.PIXEL_9_PRO_HEIGHT_DP}dp")
@Category(ComposeUiTests::class)
class PlanPageTransitionTest {
    @get:Rule
    val rule = createAndroidComposeRule<ComponentActivity>()

    private var page by mutableStateOf<PlanPageUi?>(null)
    private var edits = 0
    private val long = (1..12).joinToString("\n") { "Line $it" }

    private fun show(initial: PlanPageUi?) {
        page = initial
        rule.setContent {
            ProExpenseTheme { PlanDetailScreen(state = page, actions = PlanPageActions(onEditPlan = { edits++ })) }
        }
    }

    private fun has(text: String) = rule.onAllNodesWithText(text).fetchSemanticsNodes().isNotEmpty()

    /** Every frame after [change]: is the loaded page shown, and is each of [texts] on it? */
    private fun frames(
        texts: List<String>,
        change: () -> Unit,
    ): List<List<Boolean>> {
        rule.mainClock.autoAdvance = false
        rule.runOnUiThread(change)
        val seen =
            (1..FRAMES).map {
                rule.mainClock.advanceTimeByFrame()
                texts.map(::has)
            }
        rule.mainClock.autoAdvance = true
        return seen
    }

    @Test
    fun aLoadedPlanBringsItsAboutSectionInTheSameFrame() {
        show(null)
        val seen = frames(listOf("Must-have", "About")) { page = previewEventPage.copy(about = "Hall 2") }
        assertTrue("$seen", seen.all { (loaded, about) -> loaded == about } && seen.last() == listOf(true, true))
    }

    @Test
    fun aChangedDescriptionNeverLeavesThePageWithoutOne() {
        show(previewEventPage.copy(about = "Hall 2"))
        val seen = frames(listOf("Hall 2", "Hall 3")) { page = previewEventPage.copy(about = "Hall 3") }
        assertTrue("$seen", seen.all { (old, new) -> old != new } && seen.last() == listOf(false, true))
    }

    @Test
    fun aClearedDescriptionTakesItsWholeSectionAway() {
        show(previewEventPage.copy(about = "Hall 2"))
        val seen = frames(listOf("Hall 2", "About")) { page = previewEventPage.copy(about = null) }
        assertTrue("$seen", seen.all { (text, heading) -> text == heading } && seen.last() == listOf(false, false))
    }

    // C9 — Show more is there from the first frame, so the page never jumps.
    @Test
    fun longTextIsShortenedWithItsLinkFromTheFirstFrame() {
        show(null)
        val seen = frames(listOf("About", "Show more")) { page = previewEventPage.copy(about = long) }
        assertTrue("$seen", seen.all { (about, more) -> about == more } && seen.last() == listOf(true, true))
    }

    @Test
    fun showMoreOpensAllOfItAndShowLessShortensItAgain() {
        show(previewEventPage.copy(about = long))
        val short = height(long)
        rule
            .onNodeWithText("Show more")
            .performScrollTo()
            .assertHeightIsAtLeast(48.dp)
            .performClick()
        assertTrue(height(long) > short * 2)
        rule.onNodeWithText("Show less").performScrollTo().performClick()
        assertEquals(short, height(long))
        assertTrue(has("Show more"))
    }

    @Test
    fun allShownStaysAfterTheScreenIsRecreatedButNotForANewText() {
        page = previewEventPage.copy(about = long)
        val restoration = StateRestorationTester(rule)
        restoration.setContent { ProExpenseTheme { PlanDetailScreen(state = page, actions = PlanPageActions()) } }
        rule.onNodeWithText("Show more").performScrollTo().performClick()
        restoration.emulateSavedInstanceStateRestore()
        assertTrue(has("Show less"))
        rule.runOnUiThread { page = previewEventPage.copy(about = "$long\nLine 13") }
        rule.waitForIdle()
        assertTrue(has("Show more"))
    }

    @Test
    fun fourLinesAreShownInFullWithoutALink() {
        show(previewEventPage.copy(about = "1\n2\n3\n4"))
        assertTrue(!has("Show more") && !has("Show less"))
    }

    // C3, R7 — nothing at all without a description, on every plan type.
    @Test
    fun aPlanWithoutADescriptionHasNoAboutSection() {
        show(null)
        listOf(previewEventPage, previewTripPage, previewGroupPage, previewClosedPage).forEach {
            rule.runOnUiThread { page = it.copy(about = null) }
            rule.waitForIdle()
            assertTrue(it.title, has(it.title) && !has("About"))
        }
    }

    // C10, R8
    @Test
    fun anActivePlanOffersEditAndAClosedOneOnlyShowsTheText() {
        show(previewEventPage.copy(about = "Hall 2"))
        rule
            .onNodeWithText("Edit plan")
            .performScrollTo()
            .assertHeightIsAtLeast(48.dp)
            .performClick()
        rule.runOnIdle { assertEquals(1, edits) }
        rule.runOnUiThread { page = previewClosedPage.copy(about = "Hall 2") }
        rule.waitForIdle()
        assertTrue(has("Hall 2") && !has("Edit plan"))
    }

    // R6 — below the money summary and above everything else.
    @Test
    fun theSectionSitsBetweenTheSummaryAndTheRest() {
        show(previewGroupPage.copy(about = "Hall 2"))
        val about = rule.onNodeWithText("About").getBoundsInRoot().top
        assertTrue(rule.onNodeWithText(previewGroupPage.title).getBoundsInRoot().bottom < about)
        assertTrue(about < rule.onNodeWithText("Add money").getBoundsInRoot().top)
    }

    private fun height(text: String) = rule.onNodeWithText(text).getBoundsInRoot().let { it.bottom - it.top }

    private companion object {
        const val FRAMES = 30
    }
}
