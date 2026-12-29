package com.arduia.expense.ui.more

import androidx.activity.ComponentActivity
import androidx.compose.foundation.ScrollState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.isHeading
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performScrollTo
import com.arduia.expense.testing.ComposeUiTests
import com.arduia.expense.ui.design.HomeNavTab
import com.arduia.expense.ui.preview.previewMoreHub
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

/** US-MORE-1 Scenarios 4 and 5 (REQ-MORE-1 R14, R17, R18; C14, C17). */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(
    sdk = [33],
    qualifiers = "w${ProArtboard.PIXEL_9_PRO_WIDTH_DP}dp-h${ProArtboard.PIXEL_9_PRO_HEIGHT_DP}dp",
)
@Category(ComposeUiTests::class)
class MoreHubHeadingsTest {
    @get:Rule
    val rule = createAndroidComposeRule<ComponentActivity>()

    private var state by mutableStateOf(previewMoreHub)
    private lateinit var scroll: ScrollState

    private fun show() =
        rule.setContent {
            ProExpenseTheme {
                scroll = rememberScrollState()
                MoreHubScreen(
                    state = state,
                    onFeatureClick = {},
                    onSettingClick = {},
                    onSettingToggle = { _, _ -> },
                    selectedTab = HomeNavTab.More,
                    onTabSelected = {},
                    onAddClick = {},
                    scrollState = scroll,
                )
            }
        }

    @Test
    fun groupNames_areReadAsHeadings() {
        show()
        listOf("MONEY", "GENERAL", "ALERTS", "SECURITY", "YOUR DATA", "ABOUT").forEach {
            rule.onNode(hasText(it) and isHeading()).assertExists()
        }
    }

    @Test
    fun settingAPin_addsItsRows_andKeepsThePlaceOnThePage() {
        show()
        rule.onNodeWithText("PIN authentication").performScrollTo()
        rule.waitForIdle()
        val before = scroll.value
        assertTrue(before > 0)
        state = moreHubPinOn
        rule.waitForIdle()
        rule.onNodeWithText("Lock now").assertExists()
        assertEquals(before, scroll.value)
    }
}
