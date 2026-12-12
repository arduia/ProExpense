package com.arduia.expense.ui.capture

import androidx.activity.ComponentActivity
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.unit.Density
import com.arduia.expense.feature.logging.capture.AiModelFile
import com.arduia.expense.feature.logging.capture.AiModelRelease
import com.arduia.expense.feature.logging.capture.AiModelStatus
import com.arduia.expense.feature.logging.capture.CaptureAvailability
import com.arduia.expense.feature.logging.capture.CaptureDraft
import com.arduia.expense.feature.logging.capture.InstalledModel
import com.arduia.expense.feature.logging.capture.ui.CaptureSheetActions
import com.arduia.expense.feature.logging.capture.ui.CaptureSheetContent
import com.arduia.expense.feature.logging.capture.ui.CaptureSheetState
import com.arduia.expense.feature.logging.capture.ui.OnDeviceAiActions
import com.arduia.expense.feature.logging.capture.ui.OnDeviceAiScreen
import com.arduia.expense.feature.logging.capture.ui.captureSheetTitle
import com.arduia.expense.testing.ScreenshotTests
import com.arduia.expense.testing.captureRoboImageWithTolerance
import com.arduia.expense.ui.design.HomeNavTab
import com.arduia.expense.ui.design.ProBottomSheet
import com.arduia.expense.ui.home.HomeCaptureActions
import com.arduia.expense.ui.home.HomeCaptureRow
import com.arduia.expense.ui.home.HomeCaptureRowState
import com.arduia.expense.ui.home.HomeShell
import com.arduia.expense.ui.preview.previewHomeCapture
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
 * REQ-PRD-1 phase B — On-device AI (spec 19), Voice and receipt capture (spec 20),
 * Home capture row (spec 03 ❶).
 */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(
    sdk = [33],
    qualifiers = "w${ProArtboard.PIXEL_9_PRO_WIDTH_DP}dp-h${ProArtboard.PIXEL_9_PRO_HEIGHT_DP}dp",
)
@Category(ScreenshotTests::class)
class CaptureScreenshotTest {
    @get:Rule
    val rule = createAndroidComposeRule<ComponentActivity>()

    private val mb = 1024L * 1024
    private val installed = InstalledModel("1.0", 48 * mb)
    private val update =
        AiModelRelease(
            version = "1.1",
            files = listOf(AiModelFile("eng.traineddata", "https://example.org/e", 12 * mb, "0".repeat(64))),
            whatChanged = "Better at reading receipts",
        )
    private val voiceDraft = CaptureDraft(1_200, "food", 0, "with Sam", "lunch twelve with Sam")

    private fun capture(
        dark: Boolean = false,
        fontScale: Float = 1f,
        content: @Composable () -> Unit,
    ) {
        rule.setContent {
            val density = LocalDensity.current
            CompositionLocalProvider(LocalDensity provides Density(density.density, fontScale)) {
                ProExpenseTheme(darkTheme = dark) {
                    Box(Modifier.fillMaxSize().background(ProExpenseTheme.colors.paper)) { content() }
                }
            }
        }
        rule.onRoot().captureRoboImageWithTolerance()
    }

    @Composable
    private fun Ai(status: AiModelStatus) =
        OnDeviceAiScreen(
            status = status,
            wifiOnly = true,
            actions = OnDeviceAiActions(),
        )

    @Composable
    private fun Sheet(state: CaptureSheetState) {
        Box(
            Modifier.fillMaxSize().background(ProExpenseTheme.colors.scrim),
            contentAlignment = Alignment.BottomCenter,
        ) {
            ProBottomSheet(title = captureSheetTitle(state), onClose = {}) {
                CaptureSheetContent(state = state, actions = CaptureSheetActions())
            }
        }
    }

    @Composable
    private fun Row(availability: CaptureAvailability) =
        Box(Modifier.padding(ProExpenseTheme.dimensions.screenPadding)) {
            HomeCaptureRow(HomeCaptureRowState(availability, 48 * mb), onVoice = {}, onScan = {}, onTurnOn = {})
        }

    @Test fun ai_not_downloaded() = capture { Ai(AiModelStatus.NotDownloaded(48 * mb)) }

    @Test fun ai_not_downloaded_dark() = capture(dark = true) { Ai(AiModelStatus.NotDownloaded(48 * mb)) }

    @Test fun ai_downloading() = capture { Ai(AiModelStatus.Downloading(22 * mb, 48 * mb, null)) }

    @Test fun ai_waiting_wifi() = capture { Ai(AiModelStatus.Waiting(48 * mb, null)) }

    @Test fun ai_ready() = capture { Ai(AiModelStatus.Ready(installed)) }

    @Test fun ai_ready_font200() = capture(fontScale = 2f) { Ai(AiModelStatus.Ready(installed)) }

    @Test fun ai_update_dark() = capture(dark = true) { Ai(AiModelStatus.Ready(installed, update)) }

    @Test fun ai_stopped() = capture { Ai(AiModelStatus.Stopped(22 * mb, 48 * mb, null)) }

    @Test fun ai_unsupported() = capture { Ai(AiModelStatus.Unsupported) }

    @Test
    fun capture_listening() {
        rule.mainClock.autoAdvance = false
        capture { Sheet(CaptureSheetState.Listening) }
    }

    @Test fun capture_voice_draft() = capture { Sheet(CaptureSheetState.Draft(voiceDraft, "Food", "Today", "USD")) }

    @Test
    fun capture_voice_draft_font200() =
        capture(fontScale = 2f) {
            Sheet(
                CaptureSheetState.Draft(
                    voiceDraft,
                    "Food",
                    "Today",
                    "USD",
                ),
            )
        }

    @Test
    fun capture_split_offer_dark() =
        capture(dark = true) {
            Sheet(
                CaptureSheetState.Draft(
                    voiceDraft.copy(
                        amountCents = 6_000,
                        note = "Dinner",
                        heard = "dinner sixty split with four",
                        splitPeople = 4,
                    ),
                    "Food",
                    "Today",
                    "USD",
                ),
            )
        }

    @Test fun capture_not_caught() = capture { Sheet(CaptureSheetState.NotCaught) }

    @Test fun capture_mic_off() = capture { Sheet(CaptureSheetState.MicOff) }

    @Test
    fun capture_receipt_draft() =
        capture {
            Sheet(
                CaptureSheetState.Draft(
                    CaptureDraft(4_280, "food", -1, "Fresh Mart", ""),
                    "Food",
                    "Yesterday",
                    "USD",
                    fromReceipt = true,
                    merchant = "Fresh Mart",
                    keepPhoto = false,
                ),
            )
        }

    @Test fun capture_receipt_unreadable() = capture { Sheet(CaptureSheetState.Unreadable("Dec 11")) }

    @Test fun home_capture_row_ready() = capture { Row(CaptureAvailability.Ready) }

    @Test fun home_capture_row_turn_on_dark() = capture(dark = true) { Row(CaptureAvailability.TurnOn) }

    @Test fun home_capture_row_turn_on_font200() = capture(fontScale = 2f) { Row(CaptureAvailability.TurnOn) }

    @Test fun home_capture_row_ready_font200() = capture(fontScale = 2f) { Row(CaptureAvailability.Ready) }

    @Test
    fun home_with_capture_row() =
        capture {
            HomeShell(
                state = previewHomeCapture,
                selectedTab = HomeNavTab.Home,
                onTabSelected = {},
                onAddClick = {},
                captureActions = HomeCaptureActions(),
                capture = HomeCaptureRowState(CaptureAvailability.Ready, 48 * mb),
            )
        }
}
