package com.arduia.expense.ui.sharedcost

import androidx.activity.ComponentActivity
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.unit.Density
import com.arduia.expense.feature.sharedcost.R
import com.arduia.expense.feature.sharedcost.ui.SharedCostActionsSheetContent
import com.arduia.expense.feature.sharedcost.ui.SharedCostArchivedActionsSheetContent
import com.arduia.expense.feature.sharedcost.ui.SharedCostsArchivedScreen
import com.arduia.expense.feature.sharedcost.ui.SharedCostsDetailsScreen
import com.arduia.expense.feature.sharedcost.ui.SharedCostsFlow
import com.arduia.expense.feature.sharedcost.ui.SharedCostsHistoryScreen
import com.arduia.expense.feature.sharedcost.ui.SplitDetailsActions
import com.arduia.expense.feature.sharedcost.ui.preview.SharedCostHistoryItemUi
import com.arduia.expense.feature.sharedcost.ui.preview.previewArchivedHistoryItems
import com.arduia.expense.feature.sharedcost.ui.preview.previewArchivedSummary
import com.arduia.expense.feature.sharedcost.ui.preview.previewSharedHistoryItems
import com.arduia.expense.testing.ScreenshotTests
import com.arduia.expense.testing.captureRoboImageWithTolerance
import com.arduia.expense.ui.theme.ProArtboard
import com.arduia.expense.ui.theme.ProExpenseTheme
import org.junit.Rule
import org.junit.Test
import org.junit.experimental.categories.Category
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(
    sdk = [33],
    qualifiers = "w${ProArtboard.PIXEL_9_PRO_WIDTH_DP}dp-h${ProArtboard.PIXEL_9_PRO_HEIGHT_DP}dp",
)
@Category(ScreenshotTests::class)
class SharedCostsScreenshotTest {
    @get:Rule
    val composeTestRule = createAndroidComposeRule<ComponentActivity>()

    private fun show(
        darkTheme: Boolean = false,
        fontScale: Float = 1f,
        content: @Composable () -> Unit,
    ) = composeTestRule.setContent {
        CompositionLocalProvider(LocalDensity provides Density(LocalDensity.current.density, fontScale)) {
            ProExpenseTheme(darkTheme = darkTheme) {
                Box(
                    Modifier
                        .fillMaxSize()
                        .background(ProExpenseTheme.colors.paper),
                ) {
                    content()
                }
            }
        }
    }

    private fun capture(
        darkTheme: Boolean = false,
        fontScale: Float = 1f,
        content: @Composable () -> Unit,
    ) {
        show(darkTheme, fontScale, content)
        composeTestRule.onRoot().captureRoboImageWithTolerance()
    }

    @Test
    fun shared_actions_sheet() {
        capture {
            SharedCostActionsSheetContent(
                onEdit = {},
                onArchive = {},
                onDelete = {},
                onCancel = {},
            )
        }
    }

    @Test
    fun shared_archived() {
        capture {
            SharedCostsArchivedScreen(items = previewArchivedHistoryItems, onItemClick = {}, onBack = {})
        }
    }

    @Test
    fun shared_archived_dark() {
        capture(darkTheme = true) {
            SharedCostsArchivedScreen(items = previewArchivedHistoryItems, onItemClick = {}, onBack = {})
        }
    }

    @Test
    fun shared_archived_empty() {
        capture {
            SharedCostsArchivedScreen(items = emptyList(), onItemClick = {}, onBack = {})
        }
    }

    @Test
    fun shared_archived_loading() {
        capture {
            SharedCostsArchivedScreen(items = emptyList(), isLoading = true, onItemClick = {}, onBack = {})
        }
    }

    @Test
    fun shared_archived_summary() {
        capture {
            SharedCostsDetailsScreen(
                state = previewArchivedSummary,
                actions = SplitDetailsActions(),
                readOnly = true,
                backLabel = "Archived",
            )
        }
    }

    @Test
    fun shared_archived_actions_sheet() {
        capture {
            SharedCostArchivedActionsSheetContent(onRestore = {}, onDeleteForever = {}, onCancel = {})
        }
    }

    @Test
    fun shared_history() {
        capture {
            SharedCostsHistoryScreen(
                items = previewSharedHistoryItems,
                onNewSplit = {},
                onItemClick = {},
                onBack = {},
            )
        }
    }

    @Test
    fun shared_history_dark() {
        capture(darkTheme = true) {
            SharedCostsHistoryScreen(
                items = previewSharedHistoryItems,
                onNewSplit = {},
                onItemClick = {},
                onBack = {},
            )
        }
    }

    @Composable
    private fun History(items: List<SharedCostHistoryItemUi> = previewSharedHistoryItems) =
        SharedCostsHistoryScreen(items = items, onNewSplit = {}, onItemClick = {}, onBack = {})

    private val longest =
        previewSharedHistoryItems.last().let { lunch ->
            val twenty = List(19) { lunch.faces[it % lunch.faces.size] }
            listOf(
                lunch.copy(title = "A dinner with a name that is far too long", totalLabel = "$999,999,999.99"),
                lunch.copy(
                    id = "l2",
                    title = "Alexandria Montgomery, Bartholomew Featherstone, Mia",
                    more = 16,
                    isNamed = false,
                    peopleCount = 20,
                    faces = twenty,
                    perPersonLabel = "$49,999,999.99",
                    totalLabel = "$999,999,999.99",
                ),
                previewSharedHistoryItems[3],
            )
        }

    @Test
    fun shared_history_empty() = capture { History(emptyList()) }

    @Test
    fun shared_history_loading() =
        capture {
            SharedCostsHistoryScreen(
                items = emptyList(),
                isLoading = true,
                onNewSplit = {},
                onItemClick = {},
                onBack = {},
            )
        }

    @Test
    fun shared_history_longest() = capture { History(longest) }

    @Test
    fun shared_history_font130() = capture(fontScale = 1.3f) { History(longest) }

    @Test
    fun shared_history_font200() = capture(fontScale = 2f) { History(longest) }

    @Test
    @Config(sdk = [33], qualifiers = "w360dp-h640dp")
    fun shared_history_compact() = capture { History(longest) }

    @Test
    @Config(sdk = [33], qualifiers = "w844dp-h390dp")
    fun shared_history_landscape() = capture { History() }

    @Test
    @Config(sdk = [33], qualifiers = "th-" + PHONE)
    fun shared_history_thai() = capture { History(inOtherLanguage()) }

    @Test
    @Config(sdk = [33], qualifiers = "my-" + PHONE)
    fun shared_history_burmese() = capture { History(inOtherLanguage()) }

    @Composable
    private fun inOtherLanguage() =
        previewSharedHistoryItems.map {
            if (it.title.startsWith("You and")) {
                it.copy(title = pluralStringResource(R.plurals.shared_you_and_others, 3, 3))
            } else {
                it
            }
        }

    private fun swiped(dark: Boolean) {
        show(dark) { History() }
        composeTestRule.onNodeWithText("Ben, Dee, Mia").performTouchInput {
            down(centerRight)
            repeat(10) { moveBy(Offset(-width * 0.04f, 0f)) }
        }
        composeTestRule.onRoot().captureRoboImageWithTolerance()
    }

    @Test
    fun shared_history_swipe() = swiped(dark = false)

    @Test
    fun shared_history_swipe_dark() = swiped(dark = true)

    private fun asked(dark: Boolean) {
        show(dark) { SharedCostsFlow(onDismiss = {}, history = previewSharedHistoryItems) }
        composeTestRule.onNodeWithText("Ben, Dee, Mia").performTouchInput {
            down(centerRight)
            repeat(20) { moveBy(Offset(-width * 0.05f, 0f)) }
            up()
        }
        composeTestRule.waitForIdle()
        composeTestRule.onRoot().captureRoboImageWithTolerance()
    }

    @Test
    fun shared_history_swipe_asks() = asked(dark = false)

    @Test
    fun shared_history_swipe_asks_dark() = asked(dark = true)

    private companion object {
        const val PHONE = "w${ProArtboard.PIXEL_9_PRO_WIDTH_DP}dp-h${ProArtboard.PIXEL_9_PRO_HEIGHT_DP}dp"
    }
}
