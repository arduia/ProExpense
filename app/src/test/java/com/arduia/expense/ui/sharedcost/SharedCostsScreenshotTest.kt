package com.arduia.expense.ui.sharedcost

import androidx.activity.ComponentActivity
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.ui.Modifier
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onRoot
import com.arduia.expense.feature.sharedcost.ui.SharedCostActionsSheetContent
import com.arduia.expense.feature.sharedcost.ui.SharedCostArchivedActionsSheetContent
import com.arduia.expense.feature.sharedcost.ui.SharedCostsArchivedScreen
import com.arduia.expense.feature.sharedcost.ui.SharedCostsDetailsScreen
import com.arduia.expense.feature.sharedcost.ui.SharedCostsHistoryScreen
import com.arduia.expense.feature.sharedcost.ui.SplitDetailsActions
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

    private fun capture(
        darkTheme: Boolean = false,
        content: @androidx.compose.runtime.Composable () -> Unit,
    ) {
        composeTestRule.setContent {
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
}
