package com.arduia.expense.ui.sync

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
import com.arduia.expense.feature.sync.DriveItem
import com.arduia.expense.feature.sync.DriveLine
import com.arduia.expense.feature.sync.DrivePin
import com.arduia.expense.feature.sync.DrivePinEntryState
import com.arduia.expense.feature.sync.DrivePinSetupState
import com.arduia.expense.feature.sync.GoogleDriveUiState
import com.arduia.expense.feature.sync.LockInfo
import com.arduia.expense.feature.sync.PinEntryPhase
import com.arduia.expense.feature.sync.PinSaving
import com.arduia.expense.feature.sync.PinSetupStep
import com.arduia.expense.feature.sync.settledCloudStatus
import com.arduia.expense.feature.sync.ui.DriveChoice
import com.arduia.expense.feature.sync.ui.DrivePinEntryActions
import com.arduia.expense.feature.sync.ui.DrivePinEntryScreen
import com.arduia.expense.feature.sync.ui.DrivePinOffDialog
import com.arduia.expense.feature.sync.ui.DrivePinSetupActions
import com.arduia.expense.feature.sync.ui.DrivePinSetupScreen
import com.arduia.expense.feature.sync.ui.DrivePinSheetContent
import com.arduia.expense.feature.sync.ui.ForgotDrivePinDialog
import com.arduia.expense.feature.sync.ui.GoogleDriveActions
import com.arduia.expense.feature.sync.ui.GoogleDriveScreen
import com.arduia.expense.testing.ScreenshotTests
import com.arduia.expense.testing.captureRoboImageWithTolerance
import com.arduia.expense.ui.design.ProBottomSheetHost
import com.arduia.expense.ui.theme.ProArtboard
import com.arduia.expense.ui.theme.ProExpenseTheme
import org.junit.Rule
import org.junit.Test
import org.junit.experimental.categories.Category
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/** Every state of the Drive PIN pages, their sheet and their questions (design-system-spec/screens/34-drive-pin.md). */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(
    sdk = [33],
    qualifiers = "w${ProArtboard.PIXEL_9_PRO_WIDTH_DP}dp-h${ProArtboard.PIXEL_9_PRO_HEIGHT_DP}dp",
)
@Category(ScreenshotTests::class)
class DrivePinScreenshotTest {
    @get:Rule
    val rule = createAndroidComposeRule<ComponentActivity>()

    private val hint = DrivePinSetupState(PinSetupStep.HINT, hint = "Old school locker")
    private val refused = hint.copy(hint = "My PIN is 482913", isHintRefused = true)
    private val wrong = entry(PinEntryPhase.WRONG, isHintShown = true)
    private val waiting = entry(PinEntryPhase.WAITING, isHintShown = true).copy(waitSeconds = 30)
    private val checking = entry(PinEntryPhase.CHECKING).copy(digits = DrivePin.PIN_LENGTH)
    private val item = DriveItem(on = true, line = DriveLine.DONE)
    private val drive =
        GoogleDriveUiState.SignedIn("maya@example.com", item, item, lock = LockInfo(hasPin = true, hint = hint.hint))
    private val driveNeedsPin = drive.copy(records = item.copy(line = DriveLine.PIN_NEEDED), lock = null)

    private fun entry(
        phase: PinEntryPhase = PinEntryPhase.TYPING,
        isHintShown: Boolean = false,
    ) = DrivePinEntryState(phase = phase, hint = hint.hint, isHintShown = isHintShown)

    private fun capture(
        dark: Boolean,
        fontScale: Float = 1f,
        content: @Composable () -> Unit,
    ) {
        // The ring turns for ever, so the clock is stepped by hand.
        rule.mainClock.autoAdvance = false
        rule.setContent {
            CompositionLocalProvider(LocalDensity provides Density(LocalDensity.current.density, fontScale)) {
                ProExpenseTheme(darkTheme = dark) {
                    Box(Modifier.fillMaxSize().background(ProExpenseTheme.colors.paper)) { content() }
                }
            }
        }
        rule.mainClock.advanceTimeBy(SETTLED_MS)
        rule.onRoot().captureRoboImageWithTolerance()
    }

    private fun setup(
        state: DrivePinSetupState,
        dark: Boolean = false,
        fontScale: Float = 1f,
    ) = capture(dark, fontScale) { DrivePinSetupScreen(state, DrivePinSetupActions()) }

    private fun entering(
        state: DrivePinEntryState,
        dark: Boolean = false,
        fontScale: Float = 1f,
        over: @Composable () -> Unit = {},
    ) = capture(dark, fontScale) {
        DrivePinEntryScreen(state, DrivePinEntryActions())
        over()
    }

    private fun overDrive(
        dark: Boolean = false,
        over: @Composable () -> Unit,
    ) = capture(dark) {
        GoogleDriveScreen(drive, settledCloudStatus(drive), DriveChoice(), GoogleDriveActions())
        over()
    }

    private val sheet =
        @Composable {
            ProBottomSheetHost(visible = true, title = "Drive PIN", onClose = {}) {
                DrivePinSheetContent(hint.hint, {}, {}, {})
            }
        }
    private val off = @Composable { DrivePinOffDialog(true, PinSaving.NONE, {}, {}) }
    private val forgot = @Composable { ForgotDrivePinDialog(true, PinSaving.NONE, {}, {}) }

    @Test
    fun choose() = setup(DrivePinSetupState(digits = "4829"))

    @Test
    fun choose_dark() = setup(DrivePinSetupState(digits = "4829"), dark = true)

    @Test
    fun repeat() = setup(DrivePinSetupState(PinSetupStep.REPEAT, digits = "48"))

    @Test
    fun repeat_dark() = setup(DrivePinSetupState(PinSetupStep.REPEAT, digits = "48"), dark = true)

    @Test
    fun differs() = setup(DrivePinSetupState(PinSetupStep.REPEAT, isDifferent = true))

    @Test
    fun differs_dark() = setup(DrivePinSetupState(PinSetupStep.REPEAT, isDifferent = true), dark = true)

    @Test
    fun hint() = setup(hint)

    @Test
    fun hint_dark() = setup(hint, dark = true)

    @Test
    fun hintRefused() = setup(refused)

    @Test
    fun hintRefused_dark() = setup(refused, dark = true)

    @Test
    fun saving() = setup(hint.copy(saving = PinSaving.SAVING))

    @Test
    fun saving_dark() = setup(hint.copy(saving = PinSaving.SAVING), dark = true)

    @Test
    fun saveOffline() = setup(hint.copy(saving = PinSaving.OFFLINE))

    @Test
    fun saveOffline_dark() = setup(hint.copy(saving = PinSaving.OFFLINE), dark = true)

    @Test
    fun saveFailed() = setup(hint.copy(saving = PinSaving.FAILED))

    @Test
    fun saveFailed_dark() = setup(hint.copy(saving = PinSaving.FAILED), dark = true)

    @Test
    fun hintOnly() = setup(hint.copy(isHintOnly = true))

    @Test
    fun hintOnly_dark() = setup(hint.copy(isHintOnly = true), dark = true)

    @Test
    fun manage() = overDrive(over = sheet)

    @Test
    fun manage_dark() = overDrive(dark = true, over = sheet)

    @Test
    fun turnOff() = overDrive(over = off)

    @Test
    fun turnOff_dark() = overDrive(dark = true, over = off)

    @Test
    fun enter() = entering(entry())

    @Test
    fun enter_dark() = entering(entry(), dark = true)

    @Test
    fun enterHint() = entering(entry(isHintShown = true).copy(digits = 2))

    @Test
    fun enterHint_dark() = entering(entry(isHintShown = true).copy(digits = 2), dark = true)

    @Test
    fun checking() = entering(checking)

    @Test
    fun checking_dark() = entering(checking, dark = true)

    @Test
    fun wrong() = entering(wrong)

    @Test
    fun wrong_dark() = entering(wrong, dark = true)

    @Test
    fun waiting() = entering(waiting)

    @Test
    fun waiting_dark() = entering(waiting, dark = true)

    @Test
    fun enterOffline() = entering(entry(PinEntryPhase.OFFLINE))

    @Test
    fun enterOffline_dark() = entering(entry(PinEntryPhase.OFFLINE), dark = true)

    @Test
    fun enterFailed() = entering(entry(PinEntryPhase.FAILED))

    @Test
    fun enterFailed_dark() = entering(entry(PinEntryPhase.FAILED), dark = true)

    @Test
    fun forgot() = entering(entry(), over = forgot)

    @Test
    fun forgot_dark() = entering(entry(), dark = true, over = forgot)

    @Test
    fun stress_waiting_font200() = entering(waiting, fontScale = 2f)

    @Test
    @Config(qualifiers = "w360dp-h640dp")
    fun stress_waiting_compact() = entering(waiting)

    @Test
    @Config(qualifiers = "w844dp-h390dp")
    fun stress_waiting_landscape() = entering(waiting)

    @Test
    fun stress_choose_font130() = setup(DrivePinSetupState(digits = "4829"), fontScale = 1.3f)

    @Test
    fun stress_offline_font200() = setup(hint.copy(saving = PinSaving.OFFLINE), fontScale = 2f)

    @Test
    @Config(qualifiers = "w360dp-h640dp")
    fun stress_refused_compact() = setup(refused.copy(hint = "W".repeat(DrivePin.HINT_LENGTH)))

    @Test
    @Config(qualifiers = "w360dp-h640dp")
    fun stress_driveNeedsPin_compact() =
        capture(dark = false) {
            GoogleDriveScreen(driveNeedsPin, settledCloudStatus(driveNeedsPin), DriveChoice(), GoogleDriveActions())
        }

    @Test
    @Config(qualifiers = "w360dp-h640dp")
    fun stress_forgot_compact_font130() = entering(entry(), fontScale = 1.3f, over = forgot)

    private companion object {
        const val SETTLED_MS = 700L
    }
}
