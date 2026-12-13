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
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.dp
import com.arduia.expense.feature.debt.ui.DebtAddSheetContent
import com.arduia.expense.feature.debt.ui.SamePersonPrompt
import com.arduia.expense.feature.debt.ui.people.SettleProblem
import com.arduia.expense.feature.debt.ui.people.SettleUi
import com.arduia.expense.feature.debt.ui.people.SettleUpSheet
import com.arduia.expense.feature.debt.ui.preview.previewDebtAddLent
import com.arduia.expense.feature.sharedcost.ui.EventPickerSheet
import com.arduia.expense.feature.sharedcost.ui.preview.EventOptionUi
import com.arduia.expense.testing.ScreenshotTests
import com.arduia.expense.testing.captureRoboImageWithTolerance
import com.arduia.expense.ui.design.ProAlertDialog
import com.arduia.expense.ui.design.ProIconGlyph
import com.arduia.expense.ui.home.HomePeopleCard
import com.arduia.expense.ui.more.MoreSettingRow
import com.arduia.expense.ui.preview.HomeLoanNudge
import com.arduia.expense.ui.preview.HomePersonItem
import com.arduia.expense.ui.preview.MoreSettingKind
import com.arduia.expense.ui.preview.MoreSettingRowUi
import com.arduia.expense.ui.theme.ProArtboard
import com.arduia.expense.ui.theme.ProExpenseTheme
import org.junit.Rule
import org.junit.Test
import org.junit.experimental.categories.Category
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/** REQ-PRD-2 states: nudge banner, same-person prompt, Paid on, event picker, blocked reminders, newer backup. */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(
    sdk = [33],
    qualifiers = "w${ProArtboard.PIXEL_9_PRO_WIDTH_DP}dp-h${ProArtboard.PIXEL_9_PRO_HEIGHT_DP}dp",
)
@Category(ScreenshotTests::class)
class FollowUpScreenshotTest {
    @get:Rule
    val composeTestRule = createAndroidComposeRule<ComponentActivity>()

    private fun capture(
        darkTheme: Boolean = false,
        fontScale: Float = 1f,
        content: @Composable () -> Unit,
    ) {
        composeTestRule.setContent {
            val density = LocalDensity.current
            CompositionLocalProvider(LocalDensity provides Density(density.density, fontScale)) {
                ProExpenseTheme(darkTheme = darkTheme) {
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

    @Composable
    private fun Card(nudge: HomeLoanNudge?) =
        HomePeopleCard(people, onPersonClick = {}, onSeeAll = {}, modifier = Modifier.padding(16.dp), nudge = nudge)

    @Test
    fun people_nudge_default() = capture { Card(nudge) }

    @Test
    fun people_nudge_default_dark() = capture(darkTheme = true) { Card(nudge) }

    @Test
    fun people_nudge_more_font200() {
        capture(fontScale = 2f) { Card(nudge.copy(moreLine = "+1 more loan to follow up")) }
    }

    @Test
    fun people_nudge_none() = capture { Card(null) }

    @Test
    fun loan_same_person_prompt() =
        capture {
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
        }

    @Test
    fun loan_same_person_answered_dark() =
        capture(darkTheme = true) {
            SamePersonPrompt("Dewi", answer = true, onAnswer = {}, modifier = Modifier.padding(16.dp))
        }

    @Test
    fun settle_paid_on_past() =
        capture {
            SettleUpSheet(
                visible = true,
                settle =
                    SettleUi(
                        "Aiko",
                        "Open: \$45.00 across 2 items",
                        "20.00",
                        partRemainingLabel = "\$25.00",
                        paidOnLabel = "Dec 10",
                    ),
                onAmountChange = {},
                onRecord = {},
                onClose = {},
            )
        }

    @Test
    fun settle_paid_on_future_refused() =
        capture {
            SettleUpSheet(
                visible = true,
                settle =
                    SettleUi(
                        "Aiko",
                        "Open: \$45.00 across 2 items",
                        "20.00",
                        SettleProblem.InFuture,
                        paidOnLabel = "Dec 30",
                    ),
                onAmountChange = {},
                onRecord = {},
                onClose = {},
            )
        }

    private val events =
        listOf(
            EventOptionUi("bali", "Trip to Bali", "Dec 10 – Dec 17"),
            EventOptionUi("ofc", "Office lunch", "Dec 1"),
        )

    @Test
    fun event_picker_selected() {
        capture { EventPickerSheet(true, events, selectedId = "bali", onSelect = {}, onClose = {}) }
    }

    @Test
    fun event_picker_empty_dark() =
        capture(darkTheme = true) {
            EventPickerSheet(true, emptyList(), selectedId = null, onSelect = {}, onClose = {})
        }

    @Test
    fun reminders_blocked_row() =
        capture {
            MoreSettingRow(
                MoreSettingRowUi(
                    "remindersBlocked",
                    ProIconGlyph.Bell,
                    "Notifications are off for Pro Expense",
                    "Open settings",
                    MoreSettingKind.Nav,
                ),
                onClick = {},
                onToggle = {},
            )
        }

    @Test
    fun import_newer_version_dialog() =
        capture {
            ProAlertDialog(
                visible = true,
                icon = ProIconGlyph.Warning,
                iconTint = ProExpenseTheme.colors.warning,
                iconBackground = ProExpenseTheme.colors.warningTint,
                title = "Can't import this backup",
                body =
                    AnnotatedString(
                        "This backup is from a newer version of Pro Expense. Update the app to import it. " +
                            "Nothing was imported.",
                    ),
                confirmLabel = "Choose another file",
                onConfirm = {},
                dismissLabel = "Close",
                onDismiss = {},
            )
        }
}
