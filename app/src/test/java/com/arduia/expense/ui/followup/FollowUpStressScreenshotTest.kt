package com.arduia.expense.ui.followup

import androidx.activity.ComponentActivity
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.dp
import com.arduia.expense.feature.debt.ui.DebtAddSheetContent
import com.arduia.expense.feature.debt.ui.people.SettleUi
import com.arduia.expense.feature.debt.ui.people.SettleUpSheet
import com.arduia.expense.feature.debt.ui.preview.previewDebtAddLent
import com.arduia.expense.feature.sharedcost.ui.EventPickerSheet
import com.arduia.expense.feature.sharedcost.ui.preview.EventOptionUi
import com.arduia.expense.testing.ScreenshotTests
import com.arduia.expense.testing.captureRoboImageWithTolerance
import com.arduia.expense.ui.home.HomePeopleCard
import com.arduia.expense.ui.preview.HomeLoanNudge
import com.arduia.expense.ui.preview.HomePersonItem
import com.arduia.expense.ui.theme.ProArtboard
import com.arduia.expense.ui.theme.ProExpenseTheme
import org.junit.Rule
import org.junit.Test
import org.junit.experimental.categories.Category
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/** REQ-PRD-2 stress variants: compact 360x640, landscape 844x390, 130% and 200% font on the new surfaces. */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [33])
@Category(ScreenshotTests::class)
class FollowUpStressScreenshotTest {
    @get:Rule
    val composeTestRule = createAndroidComposeRule<ComponentActivity>()

    private fun capture(
        fontScale: Float = 1f,
        content: @Composable () -> Unit,
    ) {
        composeTestRule.setContent {
            val density = LocalDensity.current
            CompositionLocalProvider(LocalDensity provides Density(density.density, fontScale)) {
                ProExpenseTheme {
                    Box(Modifier.fillMaxSize().background(ProExpenseTheme.colors.paper)) { content() }
                }
            }
        }
        composeTestRule.onRoot().captureRoboImageWithTolerance()
    }

    private val people =
        listOf(
            HomePersonItem("aiko", "USD", "Aiko", "owes you \$45.00", true),
            HomePersonItem("sam", "USD", "Sam", "you owe \$12.50", false),
        )
    private val nudge =
        HomeLoanNudge("aiko", "USD", "Aiko hasn't paid back \$45.00 in 34 days", "Remind", "Remind Aiko about \$45.00")
    private val events =
        listOf(
            EventOptionUi("bali", "Trip to Bali", "Dec 10 – Dec 17"),
            EventOptionUi("ofc", "Office lunch", "Dec 1"),
        )
    private val settle =
        SettleUi(
            "Aiko",
            "Open: \$45.00 across 2 items",
            "20.00",
            partRemainingLabel = "\$25.00",
            paidOnLabel = "Dec 10",
        )

    @Composable
    private fun Nudge() = HomePeopleCard(people, {}, {}, Modifier.padding(16.dp), nudge = nudge)

    @Composable
    private fun Prompt() =
        DebtAddSheetContent(
            form = previewDebtAddLent.copy(person = "Dewi A."),
            similarPerson = "Dewi",
            samePersonAnswer = null,
            onSideSelected = {},
            onPersonChange = {},
            onAmountChange = {},
            onPickDate = {},
            onPickDue = {},
            onNoteChange = {},
            onRecordAsTransactionChange = {},
            onSave = {},
            modifier = Modifier.padding(16.dp),
        )

    @Composable
    private fun Settle() = SettleUpSheet(true, settle, onAmountChange = {}, onRecord = {}, onClose = {})

    @Composable
    private fun Picker() = EventPickerSheet(true, events, selectedId = "bali", onSelect = {}, onClose = {})

    @Test
    @Config(qualifiers = "w360dp-h640dp")
    fun nudge_compact() {
        capture(fontScale = 1f) { Nudge() }
    }

    @Test
    @Config(qualifiers = "w360dp-h640dp")
    fun loan_prompt_compact() {
        capture(fontScale = 1f) { Prompt() }
    }

    @Test
    @Config(qualifiers = "w360dp-h640dp")
    fun settle_paid_on_compact() {
        capture(fontScale = 1f) { Settle() }
    }

    @Test
    @Config(qualifiers = "w360dp-h640dp")
    fun event_picker_compact() {
        capture(fontScale = 1f) { Picker() }
    }

    @Test
    @Config(qualifiers = "w844dp-h390dp")
    fun nudge_landscape() {
        capture(fontScale = 1f) { Nudge() }
    }

    @Test
    @Config(qualifiers = "w844dp-h390dp")
    fun loan_prompt_landscape() {
        capture(fontScale = 1f) { Prompt() }
    }

    @Test
    @Config(qualifiers = "w844dp-h390dp")
    fun settle_paid_on_landscape() {
        capture(fontScale = 1f) { Settle() }
    }

    @Test
    @Config(qualifiers = "w844dp-h390dp")
    fun event_picker_landscape() {
        capture(fontScale = 1f) { Picker() }
    }

    @Test
    @Config(qualifiers = "w${ProArtboard.PIXEL_9_PRO_WIDTH_DP}dp-h${ProArtboard.PIXEL_9_PRO_HEIGHT_DP}dp")
    fun nudge_font130() {
        capture(fontScale = 1.3f) { Nudge() }
    }

    @Test
    @Config(qualifiers = "w${ProArtboard.PIXEL_9_PRO_WIDTH_DP}dp-h${ProArtboard.PIXEL_9_PRO_HEIGHT_DP}dp")
    fun loan_prompt_font130() {
        capture(fontScale = 1.3f) { Prompt() }
    }

    @Test
    @Config(qualifiers = "w${ProArtboard.PIXEL_9_PRO_WIDTH_DP}dp-h${ProArtboard.PIXEL_9_PRO_HEIGHT_DP}dp")
    fun settle_paid_on_font130() {
        capture(fontScale = 1.3f) { Settle() }
    }

    @Test
    @Config(qualifiers = "w${ProArtboard.PIXEL_9_PRO_WIDTH_DP}dp-h${ProArtboard.PIXEL_9_PRO_HEIGHT_DP}dp")
    fun event_picker_font130() {
        capture(fontScale = 1.3f) { Picker() }
    }

    @Test
    @Config(qualifiers = "w${ProArtboard.PIXEL_9_PRO_WIDTH_DP}dp-h${ProArtboard.PIXEL_9_PRO_HEIGHT_DP}dp")
    fun nudge_font200() {
        capture(fontScale = 2f) { Nudge() }
    }

    @Test
    @Config(qualifiers = "w${ProArtboard.PIXEL_9_PRO_WIDTH_DP}dp-h${ProArtboard.PIXEL_9_PRO_HEIGHT_DP}dp")
    fun loan_prompt_font200() {
        capture(fontScale = 2f) { Prompt() }
    }

    @Test
    @Config(qualifiers = "w${ProArtboard.PIXEL_9_PRO_WIDTH_DP}dp-h${ProArtboard.PIXEL_9_PRO_HEIGHT_DP}dp")
    fun settle_paid_on_font200() {
        capture(fontScale = 2f) { Settle() }
    }

    @Test
    @Config(qualifiers = "w${ProArtboard.PIXEL_9_PRO_WIDTH_DP}dp-h${ProArtboard.PIXEL_9_PRO_HEIGHT_DP}dp")
    fun event_picker_font200() {
        capture(fontScale = 2f) { Picker() }
    }
}
