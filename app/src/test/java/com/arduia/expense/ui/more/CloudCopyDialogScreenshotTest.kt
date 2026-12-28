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
import com.arduia.expense.feature.auth.ui.ResetAppDialog
import com.arduia.expense.feature.importexport.ui.ClearConfirmDialog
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

/** Clear Data and Reset app say what happens to the copy in Drive (REQ-SYNC-3 R18, R19). */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(
    sdk = [33],
    qualifiers = "w${ProArtboard.PIXEL_9_PRO_WIDTH_DP}dp-h${ProArtboard.PIXEL_9_PRO_HEIGHT_DP}dp",
)
@Category(ScreenshotTests::class)
class CloudCopyDialogScreenshotTest {
    @get:Rule
    val rule = createAndroidComposeRule<ComponentActivity>()

    private fun show(
        dark: Boolean = false,
        fontScale: Float = 1f,
        dialog: @Composable () -> Unit,
    ) {
        rule.setContent {
            CompositionLocalProvider(LocalDensity provides Density(LocalDensity.current.density, fontScale)) {
                ProExpenseTheme(darkTheme = dark) {
                    Box(Modifier.fillMaxSize().background(ProExpenseTheme.colors.paper)) { dialog() }
                }
            }
        }
        rule.onRoot().captureRoboImageWithTolerance()
    }

    private val clear =
        @Composable { ClearConfirmDialog(visible = true, isInCloud = true, onConfirm = {}, onDismiss = {}) }
    private val reset =
        @Composable { ResetAppDialog(visible = true, hasCloudAccount = true, onConfirm = {}, onDismiss = {}) }

    @Test
    fun clear() = show(dialog = clear)

    @Test
    fun clear_dark() = show(dark = true, dialog = clear)

    @Test
    fun reset() = show(dialog = reset)

    @Test
    fun reset_dark() = show(dark = true, dialog = reset)

    @Test
    @Config(qualifiers = "w360dp-h640dp")
    fun stress_clear_compact_font130() = show(fontScale = 1.3f, dialog = clear)

    @Test
    @Config(qualifiers = "w360dp-h640dp")
    fun stress_reset_compact_font200() = show(fontScale = 2f, dialog = reset)
}
