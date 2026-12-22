package com.arduia.expense.ui.events

import androidx.activity.ComponentActivity
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.unit.Density
import com.arduia.expense.feature.plan.ui.detail.PlanDetailScreen
import com.arduia.expense.feature.plan.ui.detail.PlanPageActions
import com.arduia.expense.feature.plan.ui.detail.PlanSummaryUi
import com.arduia.expense.feature.plan.ui.detail.previewEventPage
import com.arduia.expense.feature.plan.ui.events.EventItemFormState
import com.arduia.expense.feature.plan.ui.events.EventItemSheetContent
import com.arduia.expense.feature.plan.ui.events.EventItemUi
import com.arduia.expense.feature.plan.ui.events.EventItemsUi
import com.arduia.expense.feature.plan.ui.events.ItemConfirmActions
import com.arduia.expense.feature.plan.ui.events.ItemConfirmDialog
import com.arduia.expense.feature.plan.ui.events.ItemConfirmUi
import com.arduia.expense.feature.plan.ui.events.previewItemCategories
import com.arduia.expense.feature.plan.ui.events.previewItemConfirm
import com.arduia.expense.feature.plan.ui.events.previewItemConfirmAmount
import com.arduia.expense.testing.ScreenshotTests
import com.arduia.expense.testing.captureRoboImageWithTolerance
import com.arduia.expense.ui.design.EventBudgetTone
import com.arduia.expense.ui.design.ProBottomSheetHost
import com.arduia.expense.ui.theme.ProArtboard
import com.arduia.expense.ui.theme.ProExpenseTheme
import org.junit.Rule
import org.junit.Test
import org.junit.experimental.categories.Category
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

// REQ-PLN-1 E14–E19 — every settled state of the confirm popup and the item form, light and dark, plus stress sizes.
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(
    sdk = [33],
    qualifiers = "w${ProArtboard.PIXEL_9_PRO_WIDTH_DP}dp-h${ProArtboard.PIXEL_9_PRO_HEIGHT_DP}dp",
)
@Category(ScreenshotTests::class)
class ItemConfirmScreenshotTest {
    @get:Rule
    val rule = createAndroidComposeRule<ComponentActivity>()

    private fun capture(
        dark: Boolean = false,
        fontScale: Float = 1f,
        content: @Composable () -> Unit,
    ) {
        rule.setContent {
            val density = LocalDensity.current
            CompositionLocalProvider(LocalDensity provides Density(density.density, fontScale)) {
                ProExpenseTheme(darkTheme = dark) {
                    Box(Modifier.fillMaxSize().background(ProExpenseTheme.colors.paper)) { content() }
                }
            }
        }
        rule.onRoot().captureRoboImageWithTolerance()
    }

    private fun popup(
        state: ItemConfirmUi,
        dark: Boolean = false,
        fontScale: Float = 1f,
    ) = capture(dark, fontScale) {
        PlanDetailScreen(state = previewEventPage, actions = PlanPageActions())
        ItemConfirmDialog(state = state, actions = ItemConfirmActions())
    }

    private fun sheet(
        form: EventItemFormState,
        dark: Boolean = false,
        fontScale: Float = 1f,
    ) = capture(dark, fontScale) {
        PlanDetailScreen(state = previewEventPage, actions = PlanPageActions())
        ProBottomSheetHost(visible = true, title = if (form.itemId == null) "New item" else "Edit item", onClose = {}) {
            EventItemSheetContent(
                form = form,
                onTitleChange = {},
                onCostChange = {},
                onPriorityChange = {},
                onSave = {},
                onDelete = {},
                categories = previewItemCategories,
            )
        }
    }

    private val typed = previewItemConfirmAmount.copy(amountRaw = "180", canConfirm = true)
    private val saving = previewItemConfirm.copy(saving = true, canConfirm = false)
    private val failed = previewItemConfirm.copy(failed = true)
    private val rate = previewItemConfirm.copy(amountLabel = "฿4,500", currencyCode = "THB", needsRate = true)
    private val long =
        previewItemConfirm.copy(
            title = "Decorations for the evening garden party",
            amountLabel = "\$999,999,999.99",
            categoryName = "Celebrations and decorations",
            failed = true,
        )
    private val newItem = EventItemFormState(title = "Cake", costRaw = "150")
    private val editItem =
        EventItemFormState(itemId = "2", title = "Flowers", costRaw = "200", mustHave = false, categoryId = "shopping")

    @Test
    fun confirm_on() = popup(previewItemConfirm)

    @Test
    fun confirm_on_dark() = popup(previewItemConfirm, dark = true)

    @Test
    fun confirm_off() = popup(previewItemConfirm.copy(saveExpense = false))

    @Test
    fun confirm_off_dark() = popup(previewItemConfirm.copy(saveExpense = false), dark = true)

    @Test
    fun confirm_amount() = popup(previewItemConfirmAmount)

    @Test
    fun confirm_amount_dark() = popup(previewItemConfirmAmount, dark = true)

    @Test
    fun confirm_amount_entered() = popup(typed)

    @Test
    fun confirm_amount_entered_dark() = popup(typed, dark = true)

    @Test
    fun confirm_saving() = popup(saving)

    @Test
    fun confirm_saving_dark() = popup(saving, dark = true)

    @Test
    fun confirm_failed() = popup(failed)

    @Test
    fun confirm_failed_dark() = popup(failed, dark = true)

    @Test
    fun confirm_rate() = popup(rate)

    @Test
    fun confirm_rate_dark() = popup(rate, dark = true)

    @Test
    fun items_confirmed() = capture { ConfirmedPage() }

    @Test
    fun items_confirmed_dark() = capture(dark = true) { ConfirmedPage() }

    @Test
    fun item_sheet_new() = sheet(newItem)

    @Test
    fun item_sheet_new_dark() = sheet(newItem, dark = true)

    @Test
    fun item_sheet_edit() = sheet(editItem)

    @Test
    fun item_sheet_edit_dark() = sheet(editItem, dark = true)

    @Test
    fun confirm_long() = popup(long)

    @Test
    fun confirm_font130() = popup(failed, fontScale = 1.3f)

    @Test
    fun confirm_font200() = popup(typed.copy(categoryName = "Celebrations"), fontScale = 2f)

    @Test
    @Config(sdk = [33], qualifiers = "w360dp-h640dp")
    fun confirm_compact() = popup(typed)

    @Test
    @Config(sdk = [33], qualifiers = "w844dp-h390dp-land")
    fun confirm_landscape() = popup(failed)

    @Test
    @Config(sdk = [33], qualifiers = "th-w360dp-h640dp")
    fun confirm_thai_compact() = popup(failed)

    @Test
    @Config(sdk = [33], qualifiers = "my-w360dp-h640dp")
    fun confirm_burmese_compact() = popup(failed)

    @Test
    fun item_sheet_font200() = sheet(editItem, fontScale = 2f)

    @Test
    @Config(sdk = [33], qualifiers = "w844dp-h390dp-land")
    fun item_sheet_landscape() = sheet(editItem)

    @Test
    @Config(sdk = [33], qualifiers = "w360dp-h640dp")
    fun item_sheet_compact() = sheet(editItem)

    @Composable
    private fun ConfirmedPage() =
        PlanDetailScreen(
            state =
                previewEventPage.copy(
                    summary =
                        PlanSummaryUi.Ring(
                            "Left to spend",
                            "\$210",
                            90,
                            EventBudgetTone.OnTrack,
                            "\$1,790 spent of \$2,000",
                            "All must-haves bought",
                        ),
                    items =
                        EventItemsUi(
                            mustHave =
                                listOf(
                                    paid("1", "Venue", "\$800", "\$790"),
                                    paid("2", "Catering", "\$850", "\$850"),
                                    paid("3", "Cake", "\$150", "\$150"),
                                ),
                            niceToHave = listOf(EventItemUi("4", "Flowers", "\$200", bought = true, mustHave = false)),
                            mustPlannedLabel = "\$1,790 planned",
                            nicePlannedLabel = "\$200 planned",
                        ),
                ),
            actions = PlanPageActions(),
        )

    private fun paid(
        id: String,
        title: String,
        cost: String,
        paid: String,
    ) = EventItemUi(id, title, cost, bought = true, paidLabel = paid, recordId = "r$id", hasRecordedExpense = true)
}
