package com.arduia.expense.ui.home

import androidx.activity.ComponentActivity
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.unit.Density
import com.arduia.expense.feature.sync.CloudStatus
import com.arduia.expense.feature.sync.OffReason
import com.arduia.expense.feature.sync.UserNeed
import com.arduia.expense.feature.sync.WaitReason
import com.arduia.expense.feature.sync.ui.cloudTapFailedToast
import com.arduia.expense.testing.ScreenshotTests
import com.arduia.expense.testing.captureRoboImageWithTolerance
import com.arduia.expense.ui.design.HomeNavTab
import com.arduia.expense.ui.design.ProToastHost
import com.arduia.expense.ui.preview.HomeUiState
import com.arduia.expense.ui.theme.ProArtboard
import com.arduia.expense.ui.theme.ProExpenseTheme
import org.junit.Rule
import org.junit.Test
import org.junit.experimental.categories.Category
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/** REQ-SYNC-4 R1 to R7, R14: the cloud on every kind of main card, in every state. */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(
    sdk = [33],
    qualifiers = "w${ProArtboard.PIXEL_9_PRO_WIDTH_DP}dp-h${ProArtboard.PIXEL_9_PRO_HEIGHT_DP}dp",
)
@Category(ScreenshotTests::class)
class HomeCloudSignScreenshotTest {
    @get:Rule
    val rule = createAndroidComposeRule<ComponentActivity>()

    private val pin = CloudStatus.NeedsUser(UserNeed.PIN)

    private fun capture(
        cloud: CloudStatus,
        home: HomeUiState = previewHomeBudget,
        dark: Boolean = false,
        fontScale: Float = 1f,
        failed: WaitReason? = null,
    ) {
        // The arrows turn for ever, so the clock is stepped by hand.
        rule.mainClock.autoAdvance = false
        val toast = failed?.let { cloudTapFailedToast(rule.activity, it) }
        rule.setContent {
            CompositionLocalProvider(LocalDensity provides Density(LocalDensity.current.density, fontScale)) {
                ProExpenseTheme(darkTheme = dark) {
                    Box(Modifier.fillMaxSize().background(ProExpenseTheme.colors.paper)) {
                        HomeShell(home.copy(cloud = cloud), HomeNavTab.Home, {}, {}, HomeActions())
                        ProToastHost(toast = toast, onDismiss = {})
                    }
                }
            }
        }
        rule.mainClock.advanceTimeBy(SETTLED_MILLIS)
        rule.onRoot().captureRoboImageWithTolerance()
    }

    private fun failedTap(
        reason: WaitReason,
        dark: Boolean = false,
    ) = capture(CloudStatus.Waiting(reason), failed = reason, dark = dark)

    @Test
    fun synced() = capture(CloudStatus.Synced)

    @Test
    fun synced_dark() = capture(CloudStatus.Synced, dark = true)

    @Test
    fun waiting() = capture(CloudStatus.Waiting(WaitReason.NEXT_SYNC))

    @Test
    fun waiting_dark() = capture(CloudStatus.Waiting(WaitReason.NEXT_SYNC), dark = true)

    @Test
    fun syncing() = capture(CloudStatus.Syncing)

    @Test
    fun syncing_dark() = capture(CloudStatus.Syncing, dark = true)

    @Test
    fun pin() = capture(pin, previewHomeBudget.copy(showDrivePinCard = true))

    @Test
    fun pin_dark() = capture(pin, previewHomeBudget.copy(showDrivePinCard = true), dark = true)

    @Test
    fun attention() = capture(CloudStatus.NeedsUser(UserNeed.PERMISSION))

    @Test
    fun attention_dark() = capture(CloudStatus.NeedsUser(UserNeed.PERMISSION), dark = true)

    @Test
    fun off() = capture(CloudStatus.Off(OffReason.RECORDS_OFF))

    @Test
    fun off_dark() = capture(CloudStatus.Off(OffReason.RECORDS_OFF), dark = true)

    @Test
    fun noConnection() = failedTap(WaitReason.NO_CONNECTION)

    @Test
    fun noConnection_dark() = failedTap(WaitReason.NO_CONNECTION, dark = true)

    @Test
    fun refused() = failedTap(WaitReason.REFUSED)

    @Test
    fun refused_dark() = failedTap(WaitReason.REFUSED, dark = true)

    @Test
    fun unknown() = capture(CloudStatus.Unknown)

    @Test
    fun unknown_dark() = capture(CloudStatus.Unknown, dark = true)

    @Test
    fun dates() = capture(CloudStatus.Synced, previewHomeBudgetFromDay15)

    @Test
    fun dates_dark() = capture(CloudStatus.Synced, previewHomeBudgetFromDay15, dark = true)

    @Test
    fun noBudget() = capture(CloudStatus.Synced, previewHomeNoBudget)

    @Test
    fun noBudget_dark() = capture(CloudStatus.Synced, previewHomeNoBudget, dark = true)

    @Test
    fun trip() = capture(CloudStatus.Synced, previewHomeTrip)

    @Test
    fun trip_dark() = capture(CloudStatus.Synced, previewHomeTrip, dark = true)

    @Test
    fun cannotRead() = capture(CloudStatus.Synced, previewHomeError)

    @Test
    fun cannotRead_dark() = capture(CloudStatus.Synced, previewHomeError, dark = true)

    @Test
    fun font200() = capture(CloudStatus.Synced, fontScale = 2f)

    @Test
    fun font200_dark() = capture(CloudStatus.Synced, fontScale = 2f, dark = true)

    @Test
    @Config(qualifiers = "w360dp-h640dp")
    fun stress_trip_compact_font130() = capture(CloudStatus.Synced, previewHomeTrip, fontScale = 1.3f)

    @Test
    fun stress_dates_font200() = capture(CloudStatus.Synced, previewHomeBudgetFromDay15, fontScale = 2f)

    @Test
    @Config(qualifiers = "w844dp-h390dp")
    fun stress_synced_landscape() = capture(CloudStatus.Synced)

    private companion object {
        const val SETTLED_MILLIS = 1_000L
    }
}
