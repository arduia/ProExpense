package com.arduia.expense.ui.notifications

import androidx.activity.ComponentActivity
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import com.arduia.expense.testing.ComposeUiTests
import com.arduia.expense.ui.design.HomeNavTab
import com.arduia.expense.ui.home.HomeActions
import com.arduia.expense.ui.home.HomePageActions
import com.arduia.expense.ui.home.HomeShell
import com.arduia.expense.ui.home.previewHomeNoBudget
import com.arduia.expense.ui.preview.PREVIEW_NOTIFICATIONS_NOW
import com.arduia.expense.ui.theme.ProArtboard
import com.arduia.expense.ui.theme.ProExpenseTheme
import org.junit.Rule
import org.junit.Test
import org.junit.experimental.categories.Category
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/**
 * REQ-HOME-1 R1/R2 (C1, C2): the Home bell opens Notifications and back returns to Home. The host
 * mirrors ExpenseApp's overlay flag (`showNotifications`) around the real HomeShell and screen.
 */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(
    sdk = [33],
    qualifiers = "w${ProArtboard.PIXEL_9_PRO_WIDTH_DP}dp-h${ProArtboard.PIXEL_9_PRO_HEIGHT_DP}dp",
)
@Category(ComposeUiTests::class)
class NotificationsNavigationTest {
    @get:Rule
    val rule = createAndroidComposeRule<ComponentActivity>()

    private val emptyStateTitle = "No notifications yet"

    private fun renderHomeWithOverlay() {
        rule.setContent {
            ProExpenseTheme {
                var showNotifications by rememberSaveable { mutableStateOf(false) }
                HomeShell(
                    state = previewHomeNoBudget,
                    selectedTab = HomeNavTab.Home,
                    onTabSelected = {},
                    onAddClick = {},
                    actions =
                        HomeActions(
                            page =
                                object : HomePageActions {
                                    override fun onNotifications() {
                                        showNotifications = true
                                    }
                                },
                        ),
                )
                if (showNotifications) {
                    NotificationsScreen(
                        items = emptyList(),
                        onBack = { showNotifications = false },
                        nowEpochMillis = PREVIEW_NOTIFICATIONS_NOW,
                    )
                }
            }
        }
    }

    private fun tapBell() {
        rule.onNodeWithContentDescription("Notifications").performClick()
        // Let the overlay compose so its BackHandler is registered before back is pressed.
        rule.waitForIdle()
    }

    @Test
    fun c1_tappingBell_opensNotifications() {
        renderHomeWithOverlay()
        rule.onNodeWithText(emptyStateTitle).assertDoesNotExist()

        tapBell()

        rule.onNodeWithText(emptyStateTitle).assertIsDisplayed()
    }

    @Test
    fun c2_backControl_returnsToHome() {
        renderHomeWithOverlay()
        tapBell()

        rule.onNodeWithContentDescription("Back to Home").performClick()

        rule.onNodeWithText(emptyStateTitle).assertDoesNotExist()
        rule.onNodeWithContentDescription("Notifications").assertIsDisplayed()
    }

    @Test
    fun c2_systemBack_returnsToHome() {
        renderHomeWithOverlay()
        tapBell()

        rule.runOnUiThread { rule.activity.onBackPressedDispatcher.onBackPressed() }
        rule.waitForIdle()

        rule.onNodeWithText(emptyStateTitle).assertDoesNotExist()
        rule.onNodeWithContentDescription("Notifications").assertIsDisplayed()
    }

    @Test
    fun c2_doubleTapOnBell_stillReturnsHomeWithOneBack() {
        renderHomeWithOverlay()
        tapBell()
        // A second tap (absorbed by the overlay, or an idempotent flag set) must not stack a copy.
        rule.onNodeWithContentDescription("Notifications").performClick()

        rule.runOnUiThread { rule.activity.onBackPressedDispatcher.onBackPressed() }
        rule.waitForIdle()

        rule.onNodeWithText(emptyStateTitle).assertDoesNotExist()
    }
}
