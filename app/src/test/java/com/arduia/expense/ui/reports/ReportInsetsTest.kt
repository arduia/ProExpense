package com.arduia.expense.ui.reports

import androidx.activity.ComponentActivity
import androidx.compose.runtime.Composable
import androidx.compose.ui.test.getBoundsInRoot
import androidx.compose.ui.test.hasClickAction
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.unit.DpRect
import androidx.compose.ui.unit.dp
import com.arduia.expense.feature.reports.DownloadTarget
import com.arduia.expense.feature.reports.DownloadUiState
import com.arduia.expense.feature.reports.ReportFigure
import com.arduia.expense.feature.reports.ReportsUiState
import com.arduia.expense.feature.reports.ui.ReportsFlowContent
import com.arduia.expense.feature.reports.ui.ReportsPageSetup
import com.arduia.expense.feature.reports.ui.download.DownloadHost
import com.arduia.expense.feature.reports.ui.download.DownloadSetup
import com.arduia.expense.feature.reports.ui.preview.ReportSample
import com.arduia.expense.testing.ComposeUiTests
import com.arduia.expense.testing.FAKE_NAVIGATION_BAR_DP
import com.arduia.expense.testing.FAKE_STATUS_BAR_DP
import com.arduia.expense.testing.drawBehindSystemBars
import com.arduia.expense.testing.showFakeSystemBars
import com.arduia.expense.ui.theme.ProExpenseTheme
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.experimental.categories.Category
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

private const val HEIGHT = 860

/** Nothing of Reports sits under the bars of the phone, and no room is kept for them twice (US-REP-1 scenario 7). */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [33], qualifiers = "w360dp-h${HEIGHT}dp")
@Category(ComposeUiTests::class)
class ReportInsetsTest {
    @get:Rule
    val rule = createAndroidComposeRule<ComponentActivity>()

    private val barTop = (HEIGHT - FAKE_NAVIGATION_BAR_DP).dp

    private fun show(
        hasBars: Boolean = true,
        content: @Composable () -> Unit,
    ) {
        rule.runOnUiThread { rule.activity.drawBehindSystemBars() }
        rule.setContent { ProExpenseTheme { content() } }
        rule.waitForIdle()
        if (hasBars) showBars()
    }

    private fun showBars() {
        rule.runOnUiThread { rule.activity.showFakeSystemBars() }
        rule.waitForIdle()
    }

    private fun page(
        state: ReportsUiState,
        isChoosing: Boolean = false,
    ) = show { ReportsFlowContent(state, ReportsPageSetup(), isChoosing, onChosen = {}, onEvent = {}) }

    private fun builder(
        state: DownloadUiState,
        hasBars: Boolean = true,
    ) = show(hasBars) { DownloadHost(state, DownloadSetup(), onEvent = {}) }

    private fun button(text: String): DpRect = rule.onNode(hasText(text) and hasClickAction()).getBoundsInRoot()

    private fun assertBelowStatusBar() {
        val top = rule.onNodeWithContentDescription("Back").getBoundsInRoot().top
        assertTrue("Back starts at $top", top >= FAKE_STATUS_BAR_DP.dp)
        assertTrue("Back starts at $top, room is kept twice", top < (FAKE_STATUS_BAR_DP * 2).dp)
    }

    @Test
    fun page_startsBelowTheStatusBar() {
        page(ReportSample.state())
        assertBelowStatusBar()
    }

    @Test
    fun firstUse_startsBelowTheStatusBar() {
        page(ReportSample.firstUse())
        assertBelowStatusBar()
    }

    @Test
    fun entriesList_startsBelowTheStatusBar() {
        page(ReportSample.state().copy(figure = ReportFigure.Category("food")))
        assertBelowStatusBar()
    }

    @Test
    fun chooseDates_keepsItsButtonAboveTheNavigationBar() {
        page(ReportSample.state(), isChoosing = true)
        val bottom = button("Show May 2026").bottom
        assertTrue("ends at $bottom", bottom <= barTop && bottom > barTop - 48.dp)
    }

    @Test
    fun builder_keepsItsButtonsAboveTheNavigationBar() {
        builder(ReportSample.download())
        val bottom = button("Save to phone").bottom
        assertTrue("ends at $bottom", bottom <= barTop && bottom > barTop - 24.dp)
        assertTrue(rule.onNodeWithText("Download report").getBoundsInRoot().top >= FAKE_STATUS_BAR_DP.dp)
    }

    @Test
    fun failureMessage_isAsFarFromTheButtons_withAndWithoutBars() {
        builder(ReportSample.download().copy(failed = DownloadTarget.Save), hasBars = false)
        val without = gapUnderTheMessage()
        showBars()
        assertEquals(without.value, gapUnderTheMessage().value, 1f)
    }

    private fun gapUnderTheMessage() = button("Save to phone").top - button("Try again").bottom
}
