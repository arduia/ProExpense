package com.arduia.expense.ui.sharedcost

import androidx.activity.ComponentActivity
import androidx.compose.ui.test.getUnclippedBoundsInRoot
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.unit.height
import androidx.compose.ui.unit.width
import com.arduia.expense.feature.sharedcost.ui.SharedCostsHistoryScreen
import com.arduia.expense.feature.sharedcost.ui.preview.previewSharedHistoryItems
import com.arduia.expense.testing.ComposeUiTests
import com.arduia.expense.ui.theme.ProArtboard
import com.arduia.expense.ui.theme.ProExpenseTheme
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.experimental.categories.Category
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/** The Archived icon is a borderless secondary action but keeps the back tile's 44dp target and row (REQ-SHC-2 R4). */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(
    sdk = [33],
    qualifiers = "w${ProArtboard.PIXEL_9_PRO_WIDTH_DP}dp-h${ProArtboard.PIXEL_9_PRO_HEIGHT_DP}dp",
)
@Category(ComposeUiTests::class)
class SharedCostsHeaderTilesTest {
    @get:Rule
    val rule = createAndroidComposeRule<ComponentActivity>()

    @Test
    fun archiveTile_hasTheBackTileSizeAndRow() {
        rule.setContent {
            ProExpenseTheme {
                SharedCostsHistoryScreen(
                    items = previewSharedHistoryItems,
                    onNewSplit = {},
                    onItemClick = {},
                    onBack = {},
                )
            }
        }
        val back = rule.onNodeWithContentDescription("More").getUnclippedBoundsInRoot()
        val archive = rule.onNodeWithContentDescription("Archived splits").getUnclippedBoundsInRoot()
        assertEquals(back.width, archive.width)
        assertEquals(back.height, archive.height)
        assertEquals(back.top, archive.top)
    }
}
