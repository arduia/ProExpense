package com.arduia.expense.ui.backup

import androidx.compose.runtime.Composable
import com.arduia.expense.data.CloudNeed
import com.arduia.expense.data.CloudPlace
import com.arduia.expense.data.LastBackup
import com.arduia.expense.data.LastBackupPlace
import com.arduia.expense.feature.importexport.BackupPageState
import com.arduia.expense.feature.importexport.BackupPlace
import com.arduia.expense.feature.importexport.BackupTab
import com.arduia.expense.feature.importexport.ui.BackupSavedScreen
import com.arduia.expense.feature.importexport.ui.BackupTabsActions
import com.arduia.expense.feature.importexport.ui.BackupTabsScreen
import com.arduia.expense.feature.importexport.ui.FilePassword
import com.arduia.expense.feature.importexport.ui.ProtectFileSheet
import com.arduia.expense.feature.importexport.ui.ProtectTexts
import com.arduia.expense.feature.importexport.ui.preview.previewBackupPage
import com.arduia.expense.feature.importexport.ui.preview.previewCloudBackups
import com.arduia.expense.feature.importexport.ui.preview.previewRestoreTab
import com.arduia.expense.feature.importexport.ui.preview.previewSavedInDrive
import com.arduia.expense.testing.ScreenshotTests
import com.arduia.expense.ui.cleardata.StateScreenshots
import com.arduia.expense.ui.theme.ProArtboard
import org.junit.Test
import org.junit.experimental.categories.Category
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/** The Back up tab, the password question and the result (REQ-IE-2 R2 to R11). */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(
    sdk = [33],
    qualifiers = "w${ProArtboard.PIXEL_9_PRO_WIDTH_DP}dp-h${ProArtboard.PIXEL_9_PRO_HEIGHT_DP}dp",
)
@Category(ScreenshotTests::class)
class BackupScreenshotTest : StateScreenshots() {
    private val page = previewBackupPage
    private val ofFile = page.copy(chosen = BackupPlace.FILE)
    private val unchanged = page.copy(last = page.last?.copy(records = 450, version = "now"))
    private val first = page.copy(last = null)

    @Composable
    private fun Page(state: BackupPageState) = BackupTabsScreen(state, previewCloudBackups, BackupTabsActions())

    @Composable
    private fun Protect(
        password: FilePassword,
        texts: ProtectTexts = ProtectTexts.LockedInDrive,
    ) {
        Page(if (texts == ProtectTexts.LockedFile) ofFile else page)
        ProtectFileSheet(
            visible = true,
            onChoosePlace = {},
            onClose = {},
            initial = password,
            texts = texts,
        )
    }

    private val off = FilePassword(isOn = false)
    private val mismatch = FilePassword(first = "12345678", second = "1234", isSecondLeft = true)
    private val ready = FilePassword(first = "12345678", second = "12345678", isSecondLeft = true)
    private val savedAsFile =
        previewSavedInDrive.copy(
            file = previewSavedInDrive.file.copy(hasPassword = true),
            place = BackupPlace.FILE,
            email = null,
        )

    @Test
    fun opening() = capture { Page(page.copy(tab = null, amounts = null)) }

    @Test
    fun opening_dark() = capture(dark = true) { Page(page.copy(tab = null, amounts = null)) }

    @Test
    fun readyDrive() = capture { Page(page) }

    @Test
    fun readyDrive_dark() = capture(dark = true) { Page(page) }

    @Test
    fun firstFile() = capture { Page(first) }

    @Test
    fun firstFile_dark() = capture(dark = true) { Page(first) }

    @Test
    fun unchanged() = capture { Page(unchanged) }

    @Test
    fun unchanged_dark() = capture(dark = true) { Page(unchanged) }

    @Test
    fun empty() = capture { Page(previewRestoreTab.copy(tab = BackupTab.BACK_UP)) }

    @Test
    fun empty_dark() = capture(dark = true) { Page(previewRestoreTab.copy(tab = BackupTab.BACK_UP)) }

    @Test
    fun signedOut() = capture { Page(first.copy(chosen = BackupPlace.CLOUD, cloud = CloudPlace.SignedOut())) }

    @Test
    fun signedOut_dark() =
        capture(dark = true) {
            Page(first.copy(chosen = BackupPlace.CLOUD, cloud = CloudPlace.SignedOut()))
        }

    @Test
    fun offline() = capture { Page(page.copy(need = CloudNeed.CONNECTION)) }

    @Test
    fun offline_dark() = capture(dark = true) { Page(page.copy(need = CloudNeed.CONNECTION)) }

    @Test
    fun onlineOff() = capture { Page(page.copy(need = CloudNeed.ONLINE_MODE)) }

    @Test
    fun onlineOff_dark() = capture(dark = true) { Page(page.copy(need = CloudNeed.ONLINE_MODE)) }

    @Test
    fun access() = capture { Page(page.copy(need = CloudNeed.ACCESS)) }

    @Test
    fun access_dark() = capture(dark = true) { Page(page.copy(need = CloudNeed.ACCESS)) }

    @Test
    fun saving() = capture { Page(page.copy(saving = BackupPlace.CLOUD)) }

    @Test
    fun saving_dark() = capture(dark = true) { Page(page.copy(saving = BackupPlace.CLOUD)) }

    @Test
    fun failedDrive() = capture { Page(page.copy(failed = BackupPlace.CLOUD)) }

    @Test
    fun failedDrive_dark() = capture(dark = true) { Page(page.copy(failed = BackupPlace.CLOUD)) }

    @Test
    fun failedFile() = capture { Page(ofFile.copy(failed = BackupPlace.FILE)) }

    @Test
    fun failedFile_dark() = capture(dark = true) { Page(ofFile.copy(failed = BackupPlace.FILE)) }

    @Test
    fun protectOff() = capture { Protect(off) }

    @Test
    fun protectOff_dark() = capture(dark = true) { Protect(off) }

    @Test
    fun protectOpen() = capture { Protect(FilePassword()) }

    @Test
    fun protectOpen_dark() = capture(dark = true) { Protect(FilePassword()) }

    @Test
    fun protectMismatch() = capture { Protect(mismatch) }

    @Test
    fun protectMismatch_dark() = capture(dark = true) { Protect(mismatch) }

    @Test
    fun protectReady() = capture { Protect(ready, ProtectTexts.LockedFile) }

    @Test
    fun protectReady_dark() = capture(dark = true) { Protect(ready, ProtectTexts.LockedFile) }

    @Test
    fun savedDrive() = capture { BackupSavedScreen(previewSavedInDrive, onDone = {}, onShare = {}) }

    @Test
    fun savedDrive_dark() = capture(dark = true) { BackupSavedScreen(previewSavedInDrive, onDone = {}, onShare = {}) }

    @Test
    fun savedFile() = capture { BackupSavedScreen(savedAsFile, onDone = {}, onShare = {}) }

    @Test
    fun savedFile_dark() = capture(dark = true) { BackupSavedScreen(savedAsFile, onDone = {}, onShare = {}) }

    @Test
    fun lastBackupAsAFile() =
        capture {
            Page(ofFile.copy(last = LastBackup(1_798_540_920_000, 447, LastBackupPlace.FILE, "before")))
        }

    @Test
    fun withoutGoogleDrive() = capture { Page(ofFile.copy(cloud = CloudPlace.Unavailable)) }

    @Test
    fun signInFailed() =
        capture {
            Page(first.copy(chosen = BackupPlace.CLOUD, cloud = CloudPlace.SignedOut(hasFailed = true)))
        }

    @Test
    fun savingAFile() = capture { Page(ofFile.copy(saving = BackupPlace.FILE)) }

    @Test
    fun savedInDriveWithPassword() =
        capture { BackupSavedScreen(previewSavedInDrive.copy(file = savedAsFile.file), onDone = {}, onShare = {}) }

    @Test
    @Config(qualifiers = "w360dp-h640dp")
    fun stress_backUp_compact_font200() = capture(fontScale = 2f) { Page(page) }

    @Test
    @Config(qualifiers = "my-w360dp-h640dp")
    fun stress_backUp_burmese_font130() = capture(fontScale = 1.3f) { Page(page.copy(need = CloudNeed.ONLINE_MODE)) }

    @Test
    @Config(qualifiers = "w844dp-h390dp")
    fun stress_backUp_landscape() = capture { Page(page) }

    @Test
    @Config(qualifiers = "th-w360dp-h640dp")
    fun stress_protect_thai_font130() = capture(fontScale = 1.3f) { Protect(mismatch) }

    @Test
    @Config(qualifiers = "my-w360dp-h640dp")
    fun stress_saved_burmese_font200() =
        capture(fontScale = 2f) {
            BackupSavedScreen(savedAsFile, onDone = {}, onShare = {})
        }
}
