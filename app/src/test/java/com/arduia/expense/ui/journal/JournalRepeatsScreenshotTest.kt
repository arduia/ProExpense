package com.arduia.expense.ui.journal

import androidx.activity.ComponentActivity
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.unit.Density
import com.arduia.expense.domain.RepeatFrequency
import com.arduia.expense.feature.history.ui.JournalFlow
import com.arduia.expense.feature.history.ui.JournalFlowActions
import com.arduia.expense.feature.history.ui.JournalFlowUi
import com.arduia.expense.feature.history.ui.JournalRepeatControl
import com.arduia.expense.feature.history.ui.JournalRepeatUi
import com.arduia.expense.feature.history.ui.preview.previewJournalWeek
import com.arduia.expense.testing.ScreenshotTests
import com.arduia.expense.testing.captureRoboImageWithTolerance
import com.arduia.expense.ui.design.HomeNavTab
import com.arduia.expense.ui.theme.ProArtboard
import com.arduia.expense.ui.theme.ProExpenseTheme
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flowOf
import org.junit.Rule
import org.junit.Test
import org.junit.experimental.categories.Category
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

private class StaticRepeatControl(
    private val repeat: JournalRepeatUi,
) : JournalRepeatControl {
    override fun observe(recordId: String): Flow<JournalRepeatUi> = flowOf(repeat)

    override suspend fun set(
        recordId: String,
        frequency: RepeatFrequency?,
    ) = Unit
}

/** REQ-PRD-1 R4 — Repeats in an entry's menu, and its sheet (spec 06 ❽ ❾). */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(
    sdk = [33],
    qualifiers = "w${ProArtboard.PIXEL_9_PRO_WIDTH_DP}dp-h${ProArtboard.PIXEL_9_PRO_HEIGHT_DP}dp",
)
@Category(ScreenshotTests::class)
class JournalRepeatsScreenshotTest {
    @get:Rule
    val rule = createAndroidComposeRule<ComponentActivity>()

    private fun render(
        repeat: JournalRepeatUi,
        darkTheme: Boolean = false,
        openSheet: Boolean = false,
        fontScale: Float = 1f,
    ) {
        rule.setContent {
            val density = LocalDensity.current
            CompositionLocalProvider(LocalDensity provides Density(density.density, fontScale)) {
                ProExpenseTheme(darkTheme = darkTheme) {
                    JournalFlow(
                        ui = JournalFlowUi(list = previewJournalWeek),
                        actions = JournalFlowActions(),
                        selectedTab = HomeNavTab.Journal,
                        onTabSelected = {},
                        onAddClick = {},
                        initialSelectedRowId = "t1",
                        repeatControl = StaticRepeatControl(repeat),
                    )
                }
            }
        }
        rule.onNodeWithContentDescription("More").performClick()
        if (openSheet) rule.onNodeWithTag("journal_repeats_row").performClick()
        rule.waitForIdle()
        rule.onRoot().captureRoboImageWithTolerance()
    }

    @Test
    fun menu_repeats_monthly() = render(JournalRepeatUi(RepeatFrequency.MONTHLY, "Jun 25"))

    @Test
    fun menu_repeats_monthly_dark() = render(JournalRepeatUi(RepeatFrequency.MONTHLY, "Jun 25"), darkTheme = true)

    @Test
    fun menu_repeats_off() = render(JournalRepeatUi(null))

    // At 200% text the menu scrolls, so Cancel stays reachable.
    @Test
    fun menu_repeats_monthly_font200() {
        render(JournalRepeatUi(RepeatFrequency.MONTHLY, "Jun 25"), fontScale = 2f)
        rule.onNodeWithText("Cancel").performScrollTo().assertIsDisplayed()
    }

    @Test
    @Config(qualifiers = "w844dp-h390dp")
    fun menu_repeats_landscape() {
        render(JournalRepeatUi(RepeatFrequency.MONTHLY, "Jun 25"))
        rule.onNodeWithText("Cancel").performScrollTo().assertIsDisplayed()
    }

    @Test
    fun repeats_sheet_monthly() = render(JournalRepeatUi(RepeatFrequency.MONTHLY, "Jun 25"), openSheet = true)

    @Test
    fun repeats_sheet_monthly_dark() =
        render(
            JournalRepeatUi(RepeatFrequency.MONTHLY, "Jun 25"),
            darkTheme = true,
            openSheet = true,
        )

    // Audit fix: at 200% text the sheet scrolls, so Stop repeating stays reachable.
    @Test
    fun repeats_sheet_monthly_font200() {
        render(JournalRepeatUi(RepeatFrequency.MONTHLY, "Jun 25"), openSheet = true, fontScale = 2f)
        rule.onNodeWithText("Stop repeating").performScrollTo().assertIsDisplayed()
    }
}
