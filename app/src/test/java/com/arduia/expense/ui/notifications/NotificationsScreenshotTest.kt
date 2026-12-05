package com.arduia.expense.ui.notifications

import androidx.activity.ComponentActivity
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.unit.Density
import com.arduia.expense.testing.ScreenshotTests
import com.arduia.expense.testing.captureRoboImageWithTolerance
import com.arduia.expense.ui.preview.PREVIEW_NOTIFICATIONS_NOW
import com.arduia.expense.ui.preview.previewNotifications
import com.arduia.expense.ui.theme.ProArtboard
import com.arduia.expense.ui.theme.ProExpenseTheme
import org.junit.After
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.experimental.categories.Category
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import java.util.TimeZone

/** Spec 16 Notifications — one baseline per designed state (REQ-HOME-1 C3, C4; light + dark). */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(
    sdk = [33],
    qualifiers = "w${ProArtboard.PIXEL_9_PRO_WIDTH_DP}dp-h${ProArtboard.PIXEL_9_PRO_HEIGHT_DP}dp",
)
@Category(ScreenshotTests::class)
class NotificationsScreenshotTest {
    @get:Rule
    val composeTestRule = createAndroidComposeRule<ComponentActivity>()

    private val originalZone: TimeZone = TimeZone.getDefault()

    // Day and time labels follow the device zone; pin it so baselines are stable anywhere.
    @Before
    fun pinZone() = TimeZone.setDefault(TimeZone.getTimeZone("UTC"))

    @After
    fun restoreZone() = TimeZone.setDefault(originalZone)

    private fun capture(
        darkTheme: Boolean = false,
        content: @Composable () -> Unit,
    ) {
        composeTestRule.setContent {
            ProExpenseTheme(darkTheme = darkTheme) {
                content()
            }
        }
        composeTestRule.onRoot().captureRoboImageWithTolerance()
    }

    @Test
    fun notifications_empty_light() =
        capture {
            NotificationsScreen(items = emptyList(), onBack = {}, nowEpochMillis = PREVIEW_NOTIFICATIONS_NOW)
        }

    @Test
    fun notifications_empty_dark() =
        capture(darkTheme = true) {
            NotificationsScreen(items = emptyList(), onBack = {}, nowEpochMillis = PREVIEW_NOTIFICATIONS_NOW)
        }

    @Test
    fun notifications_populated_light() =
        capture {
            NotificationsScreen(items = previewNotifications, onBack = {}, nowEpochMillis = PREVIEW_NOTIFICATIONS_NOW)
        }

    @Test
    fun notifications_populated_dark() =
        capture(darkTheme = true) {
            NotificationsScreen(items = previewNotifications, onBack = {}, nowEpochMillis = PREVIEW_NOTIFICATIONS_NOW)
        }

    // Spec 16 edge case: text scales to 200% without clipping.
    @Test
    fun notifications_populated_font_scale_200() =
        capture {
            val density = LocalDensity.current
            CompositionLocalProvider(LocalDensity provides Density(density.density, fontScale = 2f)) {
                NotificationsScreen(
                    items = previewNotifications,
                    onBack = {},
                    nowEpochMillis = PREVIEW_NOTIFICATIONS_NOW,
                )
            }
        }
}
