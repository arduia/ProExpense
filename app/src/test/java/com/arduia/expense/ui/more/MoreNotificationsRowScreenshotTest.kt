package com.arduia.expense.ui.more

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
import com.arduia.expense.testing.ScreenshotTests
import com.arduia.expense.testing.captureRoboImageWithTolerance
import com.arduia.expense.ui.design.HomeNavTab
import com.arduia.expense.ui.preview.MoreHubUiState
import com.arduia.expense.ui.preview.previewMoreHub
import com.arduia.expense.ui.theme.ProExpenseTheme
import org.junit.Rule
import org.junit.Test
import org.junit.experimental.categories.Category
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/**
 * The More hub's Notifications row (REQ-NOTIF-1) sits below the fold on a phone artboard, so these
 * tall artboards show the whole settings list: off/on, dark, 200% text and a compact phone width.
 */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [33], qualifiers = "w427dp-h1500dp")
@Category(ScreenshotTests::class)
class MoreNotificationsRowScreenshotTest {
    @get:Rule
    val composeTestRule = createAndroidComposeRule<ComponentActivity>()

    private fun capture(
        state: MoreHubUiState = previewMoreHub,
        darkTheme: Boolean = false,
        fontScale: Float = 1f,
    ) {
        composeTestRule.setContent {
            val density = LocalDensity.current
            CompositionLocalProvider(LocalDensity provides Density(density.density, fontScale)) {
                ProExpenseTheme(darkTheme = darkTheme) {
                    Box(
                        Modifier
                            .fillMaxSize()
                            .background(ProExpenseTheme.colors.paper),
                    ) {
                        Hub(state)
                    }
                }
            }
        }
        composeTestRule.onRoot().captureRoboImageWithTolerance()
    }

    @Composable
    private fun Hub(state: MoreHubUiState) {
        MoreHubScreen(
            state = state,
            onFeatureClick = {},
            onSettingClick = {},
            onSettingToggle = { _, _ -> },
            selectedTab = HomeNavTab.More,
            onTabSelected = {},
            onAddClick = {},
        )
    }

    private val notificationsOn =
        previewMoreHub.copy(
            settings =
                previewMoreHub.settings.map {
                    if (it.id == "notifications") it.copy(toggleOn = true) else it
                },
        )

    @Test
    fun more_hub_notifications_off() = capture()

    @Test
    fun more_hub_notifications_on() = capture(state = notificationsOn)

    @Test
    fun more_hub_notifications_on_dark() = capture(state = notificationsOn, darkTheme = true)

    @Test
    fun more_hub_notifications_font200() = capture(state = notificationsOn, fontScale = 2f)

    @Test
    @Config(qualifiers = "w360dp-h1500dp")
    fun more_hub_notifications_compact() = capture(state = notificationsOn)
}
