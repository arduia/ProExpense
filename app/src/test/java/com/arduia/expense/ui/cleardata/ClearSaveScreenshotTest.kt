package com.arduia.expense.ui.cleardata

import androidx.compose.runtime.Composable
import com.arduia.expense.data.CloudNeed
import com.arduia.expense.data.CloudPlace
import com.arduia.expense.data.CloudSave
import com.arduia.expense.feature.importexport.BackupPlace
import com.arduia.expense.feature.importexport.BackupState
import com.arduia.expense.feature.importexport.ui.ClearSaveScreen
import com.arduia.expense.feature.importexport.ui.FilePassword
import com.arduia.expense.feature.importexport.ui.ProtectFileSheet
import com.arduia.expense.feature.importexport.ui.components.SaveActions
import com.arduia.expense.feature.importexport.ui.preview.previewBackup
import com.arduia.expense.feature.importexport.ui.preview.previewDrive
import com.arduia.expense.feature.importexport.ui.preview.previewFile
import com.arduia.expense.testing.ScreenshotTests
import com.arduia.expense.ui.theme.ProArtboard
import org.junit.Test
import org.junit.experimental.categories.Category
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/** Saving before clearing, and protecting the file (REQ-MORE-5 R4 to R8). */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(
    sdk = [33],
    qualifiers = "w${ProArtboard.PIXEL_9_PRO_WIDTH_DP}dp-h${ProArtboard.PIXEL_9_PRO_HEIGHT_DP}dp",
)
@Category(ScreenshotTests::class)
class ClearSaveScreenshotTest : StateScreenshots() {
    private val inDrive = previewBackup.copy(cloudVersion = "now")

    private fun needing(need: CloudNeed) = previewBackup.copy(cloud = previewDrive.copy(need = need))

    @Composable
    private fun Save(state: BackupState) = ClearSaveScreen(state, SaveActions(), onContinue = {}, onBack = {})

    @Composable
    private fun Protect(password: FilePassword) = ProtectFileSheet(visible = true, onChoosePlace = {}, onClose = {}, initial = password)

    @Test
    fun save_locked() = capture { Save(previewBackup) }

    @Test
    fun save_locked_dark() = capture(dark = true) { Save(previewBackup) }

    @Test
    fun save_signedOut() = capture { Save(previewBackup.copy(cloud = CloudPlace.SignedOut())) }

    @Test
    fun save_signedOut_dark() = capture(dark = true) { Save(previewBackup.copy(cloud = CloudPlace.SignedOut())) }

    @Test
    fun save_recordsOff() = capture { Save(needing(CloudNeed.RECORDS)) }

    @Test
    fun save_recordsOff_dark() = capture(dark = true) { Save(needing(CloudNeed.RECORDS)) }

    @Test
    fun save_access() = capture { Save(needing(CloudNeed.ACCESS)) }

    @Test
    fun save_access_dark() = capture(dark = true) { Save(needing(CloudNeed.ACCESS)) }

    @Test
    fun save_paused() = capture { Save(needing(CloudNeed.ONLINE_MODE)) }

    @Test
    fun save_paused_dark() = capture(dark = true) { Save(needing(CloudNeed.ONLINE_MODE)) }

    @Test
    fun save_offline() = capture { Save(needing(CloudNeed.CONNECTION)) }

    @Test
    fun save_offline_dark() = capture(dark = true) { Save(needing(CloudNeed.CONNECTION)) }

    @Test
    fun save_saving() = capture { Save(previewBackup.copy(saving = BackupPlace.CLOUD)) }

    @Test
    fun save_saving_dark() = capture(dark = true) { Save(previewBackup.copy(saving = BackupPlace.CLOUD)) }

    @Test
    fun save_inDrive() = capture { Save(inDrive) }

    @Test
    fun save_inDrive_dark() = capture(dark = true) { Save(inDrive) }

    @Test
    fun save_both() = capture { Save(inDrive.copy(file = previewFile)) }

    @Test
    fun save_both_dark() = capture(dark = true) { Save(inDrive.copy(file = previewFile)) }

    @Test
    fun save_changed() = capture { Save(previewBackup.copy(cloudVersion = "old", file = previewFile.copy(version = "old"))) }

    @Test
    fun save_changed_dark() =
        capture(dark = true) { Save(previewBackup.copy(cloudVersion = "old", file = previewFile.copy(version = "old"))) }

    @Test
    fun save_driveFailed() = capture { Save(previewBackup.copy(cloudProblem = CloudSave.Failed)) }

    @Test
    fun save_driveFailed_dark() = capture(dark = true) { Save(previewBackup.copy(cloudProblem = CloudSave.Failed)) }

    @Test
    fun save_fileFailed() = capture { Save(previewBackup.copy(hasFileFailed = true)) }

    @Test
    fun save_fileFailed_dark() = capture(dark = true) { Save(previewBackup.copy(hasFileFailed = true)) }

    @Test
    fun save_copyPin() = capture { Save(needing(CloudNeed.COPY_PIN)) }

    @Test
    fun save_copyPin_dark() = capture(dark = true) { Save(needing(CloudNeed.COPY_PIN)) }

    @Test
    fun save_updateApp() = capture { Save(needing(CloudNeed.APP_UPDATE)) }

    @Test
    fun save_updateApp_dark() = capture(dark = true) { Save(needing(CloudNeed.APP_UPDATE)) }

    @Test
    fun password_main() = capture { Protect(FilePassword(first = "12345678", second = "12345678")) }

    @Test
    fun password_main_dark() = capture(dark = true) { Protect(FilePassword(first = "12345678", second = "12345678")) }

    @Test
    fun password_different() = capture { Protect(FilePassword(first = "12345678", second = "12345", isSecondLeft = true)) }

    @Test
    fun password_different_dark() =
        capture(dark = true) { Protect(FilePassword(first = "12345678", second = "12345", isSecondLeft = true)) }

    @Test
    fun password_none() = capture { Protect(FilePassword(isOn = false)) }

    @Test
    fun password_none_dark() = capture(dark = true) { Protect(FilePassword(isOn = false)) }

    @Test
    fun save_noGoogleInThisBuild() = capture { Save(previewBackup.copy(cloud = CloudPlace.Unavailable)) }

    @Test
    @Config(qualifiers = "w360dp-h640dp")
    fun stress_save_compact_font200() = capture(fontScale = 2f) { Save(inDrive.copy(file = previewFile)) }

    @Test
    @Config(qualifiers = "th-w360dp-h640dp")
    fun stress_save_thai_font130() = capture(fontScale = 1.3f) { Save(needing(CloudNeed.CONNECTION)) }

    @Test
    @Config(qualifiers = "w844dp-h390dp")
    fun stress_password_landscape() = capture { Protect(FilePassword()) }
}
