package com.arduia.expense.ui.notifications

import androidx.activity.ComponentActivity
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.click
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTouchInput
import com.arduia.expense.testing.ComposeUiTests
import com.arduia.expense.ui.preview.PREVIEW_NOTIFICATIONS_NOW
import com.arduia.expense.ui.preview.previewNotifications
import com.arduia.expense.ui.theme.ProArtboard
import com.arduia.expense.ui.theme.ProExpenseTheme
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Rule
import org.junit.Test
import org.junit.experimental.categories.Category
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/** REQ-HOME-1 R2–R5 (cases C2, C3, C4, C6) at the screen level. */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(
    sdk = [33],
    qualifiers = "w${ProArtboard.PIXEL_9_PRO_WIDTH_DP}dp-h${ProArtboard.PIXEL_9_PRO_HEIGHT_DP}dp",
)
@Category(ComposeUiTests::class)
class NotificationsScreenTest {
    @get:Rule
    val rule = createAndroidComposeRule<ComponentActivity>()

    private fun render(
        items: List<NotificationItemUi> = emptyList(),
        onBack: () -> Unit = {},
    ) {
        rule.setContent {
            ProExpenseTheme {
                NotificationsScreen(items = items, onBack = onBack, nowEpochMillis = PREVIEW_NOTIFICATIONS_NOW)
            }
        }
    }

    @Test
    fun c3_noItems_showsEmptyState() {
        render()

        rule.onNodeWithText("No notifications yet").assertIsDisplayed()
        rule.onNodeWithText("Anything that needs your attention will show up here.").assertIsDisplayed()
    }

    @Test
    fun c4_items_showRowsAndNoEmptyState() {
        render(items = previewNotifications)

        rule.onNodeWithText("Title with a long body").assertIsDisplayed()
        rule.onNodeWithText("Today").assertIsDisplayed()
        rule.onNodeWithText("No notifications yet").assertDoesNotExist()
    }

    @Test
    fun c6_titleAndLabelledBackControl_arePresent() {
        render()

        rule.onNodeWithText("Notifications").assertIsDisplayed()
        rule.onNodeWithContentDescription("Back to Home").assertIsDisplayed()
    }

    @Test
    fun c2_backControl_invokesOnBack() {
        var backCalls = 0
        render(onBack = { backCalls++ })

        rule.onNodeWithContentDescription("Back to Home").performClick()

        assertEquals(1, backCalls)
    }

    @Test
    fun c2_systemBack_invokesOnBack_insteadOfLeavingTheApp() {
        var backCalls = 0
        render(onBack = { backCalls++ })

        rule.runOnUiThread { rule.activity.onBackPressedDispatcher.onBackPressed() }
        rule.waitForIdle()

        assertEquals(1, backCalls)
    }

    @Test
    fun r2_tapOnEmptySpace_doesNotReachHomeBehindTheOverlay() {
        var behindClicked = false
        rule.setContent {
            ProExpenseTheme {
                Box(Modifier.fillMaxSize()) {
                    Box(
                        modifier =
                            Modifier
                                .fillMaxSize()
                                .background(Color.Red)
                                .clickable { behindClicked = true },
                    )
                    NotificationsScreen(items = emptyList(), onBack = {}, nowEpochMillis = PREVIEW_NOTIFICATIONS_NOW)
                }
            }
        }

        // Bottom-right corner: below the centred empty state, never a control.
        rule.onRoot().performTouchInput { click(Offset(width - 8f, height - 8f)) }

        assertFalse("Tap on empty overlay space reached content behind it", behindClicked)
    }
}
