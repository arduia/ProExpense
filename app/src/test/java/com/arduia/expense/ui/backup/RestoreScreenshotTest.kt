package com.arduia.expense.ui.backup

import androidx.compose.runtime.Composable
import com.arduia.expense.data.BackupComparison
import com.arduia.expense.data.BackupContents
import com.arduia.expense.data.CloudNeed
import com.arduia.expense.data.CloudPlace
import com.arduia.expense.feature.importexport.BackupSource
import com.arduia.expense.feature.importexport.CloudImportState
import com.arduia.expense.feature.importexport.RestoreState
import com.arduia.expense.feature.importexport.RestoreStep
import com.arduia.expense.feature.importexport.ui.BackupTabsActions
import com.arduia.expense.feature.importexport.ui.BackupTabsScreen
import com.arduia.expense.feature.importexport.ui.DeleteBackupDialog
import com.arduia.expense.feature.importexport.ui.NewerBackupDialog
import com.arduia.expense.feature.importexport.ui.RestoreActions
import com.arduia.expense.feature.importexport.ui.RestoreResultScreen
import com.arduia.expense.feature.importexport.ui.RestoreReviewScreen
import com.arduia.expense.feature.importexport.ui.preview.previewCloudBackups
import com.arduia.expense.feature.importexport.ui.preview.previewRestoreTab
import com.arduia.expense.feature.importexport.ui.preview.previewReview
import com.arduia.expense.feature.importexport.ui.preview.previewSummary
import com.arduia.expense.testing.ScreenshotTests
import com.arduia.expense.ui.cleardata.StateScreenshots
import com.arduia.expense.ui.theme.ProArtboard
import org.junit.Test
import org.junit.experimental.categories.Category
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/** The Restore tab, the review of one backup and how it ended (REQ-IE-2 R12 to R18). */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(
    sdk = [33],
    qualifiers = "w${ProArtboard.PIXEL_9_PRO_WIDTH_DP}dp-h${ProArtboard.PIXEL_9_PRO_HEIGHT_DP}dp",
)
@Category(ScreenshotTests::class)
class RestoreScreenshotTest : StateScreenshots() {
    private val backups = previewCloudBackups
    private val newest = backups.files.orEmpty().first()
    private val older = backups.files.orEmpty().last()
    private val nothing = BackupContents()
    private val everything = BackupContents(412, 5, 4, 6, 11, 9, 3)
    private val file = BackupSource.ChosenFile("proexpense-2026-12-29.zip", "")
    private val onlySettings = BackupContents(hasSettings = true)
    private val nothingNew = previewReview.copy(comparison = BackupComparison(onlySettings, everything, nothing))

    private val password = previewReview.copy(step = RestoreStep.PASSWORD)
    private val emptyPhone =
        RestoreState(
            step = RestoreStep.REVIEW,
            source = previewReview.source,
            comparison = BackupComparison(everything.copy(hasSettings = true), nothing, nothing),
            withSettings = true,
        )
    private val damaged =
        previewReview.copy(
            source = file,
            comparison =
                previewReview.comparison?.let {
                    it.copy(new = it.new.copy(expenses = 378), unreadable = BackupContents(expenses = 2))
                },
        )
    private val restoredWithSettings =
        previewReview.copy(
            step = RestoreStep.RESTORED,
            summary = previewSummary.copy(added = everything, alreadyHere = nothing, withSettings = true),
        )

    @Composable
    private fun Backups(state: CloudImportState) {
        BackupTabsScreen(previewRestoreTab, state, BackupTabsActions())
        DeleteBackupDialog(state.asked, onDelete = {}, onKeep = {})
    }

    @Composable
    private fun Review(state: RestoreState) {
        RestoreReviewScreen(state, RestoreActions())
        NewerBackupDialog(state.step == RestoreStep.NEWER_APP, onChooseAnother = {}, onClose = {})
    }

    @Composable
    private fun Result(state: RestoreState) = RestoreResultScreen(state, RestoreActions())

    @Test
    fun list() = capture { Backups(backups) }

    @Test
    fun list_dark() = capture(dark = true) { Backups(backups) }

    @Test
    fun looking() = capture { Backups(backups.copy(files = null)) }

    @Test
    fun looking_dark() = capture(dark = true) { Backups(backups.copy(files = null)) }

    @Test
    fun none() = capture { Backups(backups.copy(files = emptyList())) }

    @Test
    fun none_dark() = capture(dark = true) { Backups(backups.copy(files = emptyList())) }

    @Test
    fun signedOut() = capture { Backups(backups.copy(place = CloudPlace.SignedOut(), files = null)) }

    @Test
    fun signedOut_dark() = capture(dark = true) { Backups(backups.copy(place = CloudPlace.SignedOut(), files = null)) }

    @Test
    fun offline() = capture { Backups(backups.copy(files = null, need = CloudNeed.CONNECTION)) }

    @Test
    fun offline_dark() = capture(dark = true) { Backups(backups.copy(files = null, need = CloudNeed.CONNECTION)) }

    @Test
    fun onlineOff() = capture { Backups(backups.copy(files = null, need = CloudNeed.ONLINE_MODE)) }

    @Test
    fun onlineOff_dark() = capture(dark = true) { Backups(backups.copy(files = null, need = CloudNeed.ONLINE_MODE)) }

    @Test
    fun access() = capture { Backups(backups.copy(files = null, need = CloudNeed.ACCESS)) }

    @Test
    fun access_dark() = capture(dark = true) { Backups(backups.copy(files = null, need = CloudNeed.ACCESS)) }

    @Test
    fun getting() = capture { Backups(backups.copy(busy = newest)) }

    @Test
    fun getting_dark() = capture(dark = true) { Backups(backups.copy(busy = newest)) }

    @Test
    fun notReceived() = capture { Backups(backups.copy(notOpened = newest)) }

    @Test
    fun notReceived_dark() = capture(dark = true) { Backups(backups.copy(notOpened = newest)) }

    @Test
    fun delete() = capture { Backups(backups.copy(asked = newest)) }

    @Test
    fun delete_dark() = capture(dark = true) { Backups(backups.copy(asked = newest)) }

    @Test
    fun password() = capture { Review(password) }

    @Test
    fun password_dark() = capture(dark = true) { Review(password) }

    @Test
    fun wrongPassword() = capture { Review(password.copy(password = "12345678", isPasswordWrong = true)) }

    @Test
    fun wrongPassword_dark() =
        capture(dark = true) {
            Review(password.copy(password = "12345678", isPasswordWrong = true))
        }

    @Test
    fun reading() = capture { Review(previewReview.copy(step = RestoreStep.READING)) }

    @Test
    fun reading_dark() = capture(dark = true) { Review(previewReview.copy(step = RestoreStep.READING)) }

    @Test
    fun unreadable() = capture { Review(previewReview.copy(step = RestoreStep.UNREADABLE, source = file)) }

    @Test
    fun unreadable_dark() =
        capture(dark = true) {
            Review(previewReview.copy(step = RestoreStep.UNREADABLE, source = file))
        }

    @Test
    fun newerApp() = capture { Review(previewReview.copy(step = RestoreStep.NEWER_APP, source = file)) }

    @Test
    fun newerApp_dark() =
        capture(dark = true) {
            Review(previewReview.copy(step = RestoreStep.NEWER_APP, source = file))
        }

    @Test
    fun new() = capture { Review(previewReview) }

    @Test
    fun new_dark() = capture(dark = true) { Review(previewReview) }

    @Test
    fun emptyPhone() = capture { Review(emptyPhone) }

    @Test
    fun emptyPhone_dark() = capture(dark = true) { Review(emptyPhone) }

    @Test
    fun someUnreadable() = capture { Review(damaged) }

    @Test
    fun someUnreadable_dark() = capture(dark = true) { Review(damaged) }

    @Test
    fun nothingNew() = capture { Review(nothingNew) }

    @Test
    fun nothingNew_dark() = capture(dark = true) { Review(nothingNew) }

    @Test
    fun settingsOnly() = capture { Review(nothingNew.copy(withSettings = true)) }

    @Test
    fun settingsOnly_dark() = capture(dark = true) { Review(nothingNew.copy(withSettings = true)) }

    @Test
    fun restoring() = capture { Review(previewReview.copy(step = RestoreStep.RESTORING)) }

    @Test
    fun restoring_dark() = capture(dark = true) { Review(previewReview.copy(step = RestoreStep.RESTORING)) }

    @Test
    fun restored() = capture { Result(previewReview.copy(step = RestoreStep.RESTORED, summary = previewSummary)) }

    @Test
    fun restored_dark() =
        capture(dark = true) {
            Result(previewReview.copy(step = RestoreStep.RESTORED, summary = previewSummary))
        }

    @Test
    fun restoredSettings() = capture { Result(restoredWithSettings) }

    @Test
    fun restoredSettings_dark() = capture(dark = true) { Result(restoredWithSettings) }

    @Test
    fun failed() = capture { Result(previewReview.copy(step = RestoreStep.FAILED)) }

    @Test
    fun failed_dark() = capture(dark = true) { Result(previewReview.copy(step = RestoreStep.FAILED)) }

    @Test
    fun stopped() = capture { Result(previewReview.copy(step = RestoreStep.STOPPED)) }

    @Test
    fun stopped_dark() = capture(dark = true) { Result(previewReview.copy(step = RestoreStep.STOPPED)) }

    @Test
    fun driveDidNotAnswer() = capture { Backups(backups.copy(files = null, hasFailed = true)) }

    @Test
    fun notDeleted() = capture { Backups(backups.copy(notDeleted = older)) }

    @Test
    fun restoringSettings() = capture { Review(nothingNew.copy(step = RestoreStep.RESTORING, withSettings = true)) }

    @Test
    fun restoredOnlySettings() =
        capture {
            val summary = previewSummary.copy(added = nothing, alreadyHere = everything, withSettings = true)
            Result(previewReview.copy(step = RestoreStep.RESTORED, summary = summary))
        }

    @Test
    @Config(qualifiers = "w360dp-h640dp")
    fun stress_list_compact_font200() = capture(fontScale = 2f) { Backups(backups) }

    @Test
    @Config(qualifiers = "my-w360dp-h640dp")
    fun stress_delete_burmese_font130() = capture(fontScale = 1.3f) { Backups(backups.copy(asked = older)) }

    @Test
    @Config(qualifiers = "my-w360dp-h640dp")
    fun stress_review_burmese_font130() = capture(fontScale = 1.3f) { Review(previewReview) }

    @Test
    @Config(qualifiers = "w844dp-h390dp")
    fun stress_password_landscape() = capture { Review(password) }

    @Test
    @Config(qualifiers = "w360dp-h640dp")
    fun stress_restored_compact_font200() =
        capture(fontScale = 2f) { Result(previewReview.copy(step = RestoreStep.RESTORED, summary = previewSummary)) }

    @Test
    @Config(qualifiers = "th-w360dp-h640dp")
    fun stress_newer_thai_font130() =
        capture(fontScale = 1.3f) {
            Review(previewReview.copy(step = RestoreStep.NEWER_APP, source = file))
        }
}
