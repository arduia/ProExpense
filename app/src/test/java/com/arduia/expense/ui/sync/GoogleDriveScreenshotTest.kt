package com.arduia.expense.ui.sync

import androidx.activity.ComponentActivity
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.unit.Density
import com.arduia.expense.data.GoogleSignInProblem
import com.arduia.expense.feature.sync.CloudStatus
import com.arduia.expense.feature.sync.DriveDeclined
import com.arduia.expense.feature.sync.DriveItem
import com.arduia.expense.feature.sync.DriveLine
import com.arduia.expense.feature.sync.GoogleDriveUiState
import com.arduia.expense.feature.sync.LastSync
import com.arduia.expense.feature.sync.LockInfo
import com.arduia.expense.feature.sync.R
import com.arduia.expense.feature.sync.RestoreProgress
import com.arduia.expense.feature.sync.WaitReason
import com.arduia.expense.feature.sync.settledCloudStatus
import com.arduia.expense.feature.sync.ui.CloudStatusCardsSample
import com.arduia.expense.feature.sync.ui.DriveChoice
import com.arduia.expense.feature.sync.ui.GoogleDriveActions
import com.arduia.expense.feature.sync.ui.GoogleDriveScreen
import com.arduia.expense.feature.sync.ui.RemoveAccountDialog
import com.arduia.expense.feature.sync.ui.cloudSyncRow
import com.arduia.expense.feature.sync.ui.driveDeclinedToast
import com.arduia.expense.testing.ScreenshotTests
import com.arduia.expense.testing.captureRoboImageWithTolerance
import com.arduia.expense.ui.design.ProIconGlyph
import com.arduia.expense.ui.design.ProToastData
import com.arduia.expense.ui.design.ProToastHost
import com.arduia.expense.ui.design.ProToastKind
import com.arduia.expense.ui.more.MoreCloudSyncRow
import com.arduia.expense.ui.more.MoreSettingRow
import com.arduia.expense.ui.preview.MoreSettingGroup
import com.arduia.expense.ui.preview.MoreSettingRowUi
import com.arduia.expense.ui.theme.ProArtboard
import com.arduia.expense.ui.theme.ProExpenseTheme
import org.junit.Rule
import org.junit.Test
import org.junit.experimental.categories.Category
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import java.util.Calendar

/** Every state of the Google Drive screen and the More row (REQ-SYNC-2, design-system-spec/screens/13-more.md). */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(
    sdk = [33],
    qualifiers = "w${ProArtboard.PIXEL_9_PRO_WIDTH_DP}dp-h${ProArtboard.PIXEL_9_PRO_HEIGHT_DP}dp",
)
@Category(ScreenshotTests::class)
class GoogleDriveScreenshotTest {
    @get:Rule
    val rule = createAndroidComposeRule<ComponentActivity>()

    private val synced =
        LastSync(
            atEpochMillis =
                Calendar
                    .getInstance()
                    .apply {
                        set(Calendar.HOUR_OF_DAY, 9)
                        set(Calendar.MINUTE, 41)
                    }.timeInMillis,
            sent = 3,
            received = 2,
            isFirst = false,
        )
    private val off = DriveItem(on = false, line = DriveLine.NONE)
    private val on =
        GoogleDriveUiState.SignedIn(
            email = "maya@example.com",
            profile = item(DriveLine.DONE),
            records = item(DriveLine.DONE),
            lastSync = synced,
            autoEnabled = true,
            lock = LockInfo(hasPin = false, hint = null),
        )
    private val needsPin = on.copy(records = item(DriveLine.PIN_NEEDED), lastSync = null, lock = null, pinNeeded = true)
    private val pinNoConnection =
        item(DriveLine.NO_CONNECTION).let { needsPin.copy(profile = it, records = it) }

    // Months of this year, so the images do not change with the calendar.
    private val year = Calendar.getInstance()[Calendar.YEAR]
    private val restoring =
        on.copy(
            records = item(DriveLine.WORKING),
            lastSync = null,
            restore = RestoreProgress(listOf("$year-12", "$year-11"), total = 12),
        )
    private val updating = on.copy(records = item(DriveLine.WORKING), updatePercent = 60, lock = null)
    private val profileOnly = on.copy(records = off, hasRecordSettings = false)
    private val nothing = DriveChoice(profile = false, records = false)
    private val failed = GoogleDriveUiState.SignedOut(problem = GoogleSignInProblem.FAILED)
    private val working = both(DriveLine.WORKING).copy(lastSync = null, autoEnabled = false)
    private val asking =
        on.copy(records = item(DriveLine.ASKING), hasRecordSettings = false, lastSync = null, autoEnabled = false)

    private fun item(line: DriveLine) = DriveItem(on = true, line = line)

    private fun both(line: DriveLine) = on.copy(profile = item(line), records = item(line))

    private fun capture(
        dark: Boolean,
        fontScale: Float = 1f,
        content: @Composable () -> Unit,
    ) {
        // The rings turn for ever, so the clock is stepped by hand.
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

    private fun show(
        state: GoogleDriveUiState,
        dark: Boolean = false,
        fontScale: Float = 1f,
        choice: DriveChoice = DriveChoice(),
        over: @Composable () -> Unit = {},
    ) = capture(dark, fontScale) {
        GoogleDriveScreen(state, settledCloudStatus(state), choice, GoogleDriveActions())
        over()
    }

    private fun showWaiting(dark: Boolean = false) =
        capture(dark, fontScale = 1f) {
            GoogleDriveScreen(on, CloudStatus.Waiting(WaitReason.NEXT_SYNC), DriveChoice(), GoogleDriveActions())
        }

    private val removal = @Composable { RemoveAccountDialog(visible = true, onConfirm = {}, onDismiss = {}) }

    private val declinedToast =
        @Composable {
            val context = LocalContext.current
            ProToastHost(remember { driveDeclinedToast(context, DriveDeclined.RECORDS) }, onDismiss = {})
        }

    private val withPin = on.copy(lock = LockInfo(hasPin = true, hint = null))
    private val pinIsOnToast =
        @Composable {
            val text = stringResource(R.string.drive_pin_is_on)
            ProToastHost(remember(text) { ProToastData(ProToastKind.Done, text) }, onDismiss = {})
        }

    private fun rows(
        dark: Boolean = false,
        fontScale: Float = 1f,
    ) = capture(dark, fontScale) {
        Column(Modifier.padding(ProExpenseTheme.dimensions.screenPadding)) {
            listOf(
                GoogleDriveUiState.Loading,
                GoogleDriveUiState.SignedOut(),
                on.copy(records = off),
                on,
                working,
                both(DriveLine.ACCESS_NEEDED).copy(accessNeeded = true),
                both(DriveLine.PAUSED).copy(offline = true),
                both(DriveLine.REFUSED),
                on.copy(profile = off, records = off),
                needsPin,
                pinNoConnection.copy(pinNeeded = false),
                on.copy(toCheck = 1),
            ).map { it to settledCloudStatus(it) }
                .plus(on to CloudStatus.Waiting(WaitReason.NEXT_SYNC))
                .forEach { (drive, status) ->
                    val cloud = cloudSyncRow(drive, status) ?: return@forEach
                    val row =
                        MoreSettingRowUi(
                            "sync",
                            ProIconGlyph.Cloud,
                            cloud.label,
                            MoreSettingGroup.YourData,
                            cloud.value,
                        )
                    if (cloud.online == null) {
                        MoreSettingRow(row, onClick = {}, onToggle = {})
                    } else {
                        MoreCloudSyncRow(row.icon, cloud, onClick = {}, onOnlineChange = {}, onEnterPin = {})
                    }
                }
        }
    }

    // REQ-MORE-5 R16; its row is in every image with records on.
    @Test
    fun copyDeleted() = show(profileOnly.copy(isCopyDeleted = true))

    @Test
    fun copyDeleted_dark() = show(profileOnly.copy(isCopyDeleted = true), dark = true)

    @Test
    fun copyHalfDeleted() = show(profileOnly.copy(isDeletionOpen = true))

    @Test
    fun start() = show(GoogleDriveUiState.SignedOut())

    @Test
    fun start_dark() = show(GoogleDriveUiState.SignedOut(), dark = true)

    @Test
    fun startNone() = show(GoogleDriveUiState.SignedOut(), choice = nothing)

    @Test
    fun startNone_dark() = show(GoogleDriveUiState.SignedOut(), dark = true, choice = nothing)

    @Test
    fun opening() = show(GoogleDriveUiState.SignedOut(signingIn = true))

    @Test
    fun opening_dark() = show(GoogleDriveUiState.SignedOut(signingIn = true), dark = true)

    @Test
    fun problem() = show(failed)

    @Test
    fun problem_dark() = show(failed, dark = true)

    @Test
    fun closed() = show(GoogleDriveUiState.SignedOut(problem = GoogleSignInProblem.CLOSED))

    @Test
    fun closed_dark() = show(GoogleDriveUiState.SignedOut(problem = GoogleSignInProblem.CLOSED), dark = true)

    @Test
    fun loading() = show(GoogleDriveUiState.Loading)

    @Test
    fun loading_dark() = show(GoogleDriveUiState.Loading, dark = true)

    @Test
    fun on() = show(on)

    @Test
    fun on_dark() = show(on, dark = true)

    @Test
    fun working() = show(working)

    @Test
    fun working_dark() = show(working, dark = true)

    @Test
    fun merged() = show(on.copy(lastSync = synced.copy(isFirst = true)))

    @Test
    fun merged_dark() = show(on.copy(lastSync = synced.copy(isFirst = true)), dark = true)

    @Test
    fun profileOnly() = show(profileOnly)

    @Test
    fun profileOnly_dark() = show(profileOnly, dark = true)

    @Test
    fun recordsOnly() = show(on.copy(profile = off))

    @Test
    fun recordsOnly_dark() = show(on.copy(profile = off), dark = true)

    @Test
    fun asking() = show(asking)

    @Test
    fun asking_dark() = show(asking, dark = true)

    @Test
    fun declined() = show(profileOnly, over = declinedToast)

    @Test
    fun declined_dark() = show(profileOnly, dark = true, over = declinedToast)

    @Test
    fun none() = show(on.copy(profile = off, records = off, hasRecordSettings = false))

    @Test
    fun none_dark() = show(on.copy(profile = off, records = off, hasRecordSettings = false), dark = true)

    @Test
    fun access() = show(both(DriveLine.ACCESS_NEEDED).copy(accessNeeded = true))

    @Test
    fun access_dark() = show(both(DriveLine.ACCESS_NEEDED).copy(accessNeeded = true), dark = true)

    @Test
    fun offline() = show(both(DriveLine.NO_CONNECTION))

    @Test
    fun offline_dark() = show(both(DriveLine.NO_CONNECTION), dark = true)

    @Test
    fun refused() = show(both(DriveLine.REFUSED))

    @Test
    fun refused_dark() = show(both(DriveLine.REFUSED), dark = true)

    @Test
    fun newer() = show(on.copy(records = item(DriveLine.NEWER_APP)))

    @Test
    fun newer_dark() = show(on.copy(records = item(DriveLine.NEWER_APP)), dark = true)

    @Test
    fun unreadable() = show(on.copy(records = item(DriveLine.UNREADABLE)))

    @Test
    fun unreadable_dark() = show(on.copy(records = item(DriveLine.UNREADABLE)), dark = true)

    @Test
    fun pinOn() = show(withPin)

    @Test
    fun pinOn_dark() = show(withPin, dark = true)

    @Test
    fun pinJustOn() = show(withPin, over = pinIsOnToast)

    @Test
    fun pinJustOn_dark() = show(withPin, dark = true, over = pinIsOnToast)

    @Test
    fun twoThings() = show(withPin.copy(damagedFiles = 1, toCheck = 3))

    @Test
    fun twoThings_dark() = show(withPin.copy(damagedFiles = 1, toCheck = 3), dark = true)

    @Test
    fun pinNeeded() = show(needsPin)

    @Test
    fun pinNeeded_dark() = show(needsPin, dark = true)

    @Test
    fun restoring() = show(restoring)

    @Test
    fun restoring_dark() = show(restoring, dark = true)

    @Test
    fun restoreStart() = show(restoring.copy(restore = RestoreProgress(emptyList(), total = 12)))

    @Test
    fun restoreStart_dark() = show(restoring.copy(restore = RestoreProgress(emptyList(), total = 12)), dark = true)

    @Test
    fun updating() = show(updating)

    @Test
    fun updating_dark() = show(updating, dark = true)

    @Test
    fun damaged() = show(on.copy(damagedFiles = 1))

    @Test
    fun damaged_dark() = show(on.copy(damagedFiles = 1), dark = true)

    @Test
    fun toCheck() = show(on.copy(toCheck = 1))

    @Test
    fun toCheck_dark() = show(on.copy(toCheck = 1), dark = true)

    @Test
    @Config(qualifiers = "w360dp-h640dp")
    fun stress_toCheck_compact_font130() = show(on.copy(toCheck = 12), fontScale = 1.3f)

    // REQ-SYNC-4 R16, R17
    @Test
    fun waiting() = showWaiting()

    @Test
    fun waiting_dark() = showWaiting(dark = true)

    @Test
    @Config(qualifiers = "w427dp-h1500dp")
    fun statusCards() = capture(dark = false) { CloudStatusCardsSample() }

    @Test
    @Config(qualifiers = "w427dp-h1500dp")
    fun statusCards_dark() = capture(dark = true) { CloudStatusCardsSample() }

    @Test
    @Config(qualifiers = "w360dp-h2600dp")
    fun stress_statusCards_font200() = capture(dark = false, fontScale = 2f) { CloudStatusCardsSample() }

    @Test
    @Config(qualifiers = "my-w360dp-h1700dp")
    fun stress_statusCards_burmese() = capture(dark = false) { CloudStatusCardsSample() }

    @Test
    @Config(qualifiers = "th-w360dp-h1500dp")
    fun stress_statusCards_thai() = capture(dark = false) { CloudStatusCardsSample() }

    @Test
    fun paused() = show(both(DriveLine.PAUSED).copy(offline = true))

    @Test
    fun paused_dark() = show(both(DriveLine.PAUSED).copy(offline = true), dark = true)

    @Test
    fun pinNeeded_noConnection() = show(pinNoConnection)

    @Test
    fun pinNeeded_noConnection_dark() = show(pinNoConnection, dark = true)

    @Test
    fun startOffline() = show(GoogleDriveUiState.SignedOut(offline = true))

    @Test
    fun startOffline_dark() = show(GoogleDriveUiState.SignedOut(offline = true), dark = true)

    @Test
    fun remove() = show(on, over = removal)

    @Test
    fun remove_dark() = show(on, dark = true, over = removal)

    @Test
    @Config(qualifiers = "w427dp-h1040dp")
    fun row() = rows()

    @Test
    @Config(qualifiers = "w427dp-h1040dp")
    fun row_dark() = rows(dark = true)

    @Test
    @Config(qualifiers = "w360dp-h1300dp")
    fun stress_row_compact_font130() = rows(fontScale = 1.3f)

    @Test
    @Config(qualifiers = "w427dp-h2600dp")
    fun stress_row_font200() = rows(fontScale = 2f)

    @Test
    @Config(qualifiers = "my-w360dp-h1100dp")
    fun stress_row_burmese() = rows()

    @Test
    @Config(qualifiers = "th-w360dp-h1100dp")
    fun stress_row_thai() = rows()

    @Test
    fun stress_pinNeeded_font200() = show(needsPin, fontScale = 2f)

    @Test
    fun stress_restoring_font200() = show(restoring, fontScale = 2f)

    @Test
    fun stress_problem_font200() = show(failed, fontScale = 2f)

    @Test
    @Config(qualifiers = "w844dp-h390dp")
    fun stress_problem_landscape() = show(failed)

    @Test
    fun stress_access_font200() = show(both(DriveLine.ACCESS_NEEDED).copy(accessNeeded = true), fontScale = 2f)

    @Test
    @Config(qualifiers = "w360dp-h640dp")
    fun stress_access_compact() = show(both(DriveLine.ACCESS_NEEDED).copy(accessNeeded = true))

    private companion object {
        const val SETTLED_MS = 700L
    }
}
