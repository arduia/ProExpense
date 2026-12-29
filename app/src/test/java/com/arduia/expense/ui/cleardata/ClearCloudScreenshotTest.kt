package com.arduia.expense.ui.cleardata

import androidx.compose.runtime.Composable
import com.arduia.expense.data.CloudCheck
import com.arduia.expense.data.CloudNeed
import com.arduia.expense.data.CloudSave
import com.arduia.expense.feature.importexport.BackupPlace
import com.arduia.expense.feature.importexport.BackupState
import com.arduia.expense.feature.importexport.ClearDataState
import com.arduia.expense.feature.importexport.ClearStep
import com.arduia.expense.feature.importexport.CloudChoice
import com.arduia.expense.feature.importexport.CloudResult
import com.arduia.expense.feature.importexport.SavedPlaces
import com.arduia.expense.feature.importexport.ui.ClearConfirmScreen
import com.arduia.expense.feature.importexport.ui.ClearResultScreen
import com.arduia.expense.feature.importexport.ui.ClearReviewScreen
import com.arduia.expense.feature.importexport.ui.ClearSaveScreen
import com.arduia.expense.feature.importexport.ui.FilePassword
import com.arduia.expense.feature.importexport.ui.ProtectFileSheet
import com.arduia.expense.feature.importexport.ui.ProtectTexts
import com.arduia.expense.feature.importexport.ui.components.SaveActions
import com.arduia.expense.feature.importexport.ui.preview.previewClear
import com.arduia.expense.feature.importexport.ui.preview.previewCloudChoice
import com.arduia.expense.feature.importexport.ui.preview.previewCloudFile
import com.arduia.expense.feature.importexport.ui.preview.previewDrive
import com.arduia.expense.feature.importexport.ui.preview.previewFile
import com.arduia.expense.feature.importexport.ui.preview.previewZip
import com.arduia.expense.testing.ScreenshotTests
import com.arduia.expense.ui.theme.ProArtboard
import org.junit.Test
import org.junit.experimental.categories.Category
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/** Google Drive cleared with the phone (REQ-MORE-5 R22 to R28, design-system-spec/screens/37-clear-data.md). */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(
    sdk = [33],
    qualifiers = "w${ProArtboard.PIXEL_9_PRO_WIDTH_DP}dp-h${ProArtboard.PIXEL_9_PRO_HEIGHT_DP}dp",
)
@Category(ScreenshotTests::class)
class ClearCloudScreenshotTest : StateScreenshots() {
    private val onlyInDrive = previewCloudFile.copy(fileName = null)

    private fun stopped(need: CloudNeed) = CloudChoice(problem = CloudCheck.NotPossible(need))

    private fun clear(
        step: ClearStep,
        isStartOver: Boolean = false,
    ) = previewClear(step, isStartOver).copy(cloudChoice = previewCloudChoice)

    @Composable
    private fun Review(
        isStartOver: Boolean,
        choice: CloudChoice = CloudChoice(),
    ) = ClearReviewScreen(
        state = previewClear(ClearStep.REVIEW, isStartOver).copy(cloudChoice = choice),
        isSignedIn = true,
        onContinue = {},
        onKeep = {},
        onBack = {},
    )

    @Composable
    private fun Save(state: BackupState) = ClearSaveScreen(state, SaveActions(), onContinue = {}, onBack = {})

    @Composable
    private fun ProtectBackup() =
        ProtectFileSheet(
            visible = true,
            onChoosePlace = {},
            onClose = {},
            initial = FilePassword(first = "12345678", second = "12345678"),
            texts = ProtectTexts.BackupInDrive,
        )

    @Composable
    private fun Confirm(
        state: ClearDataState,
        places: SavedPlaces = onlyInDrive,
    ) = ClearConfirmScreen(state, places, onClear = {}, onKeep = {}, onBack = {})

    @Composable
    private fun Result(
        step: ClearStep,
        result: CloudResult,
        isStartOver: Boolean = false,
    ) = ClearResultScreen(
        state = clear(step, isStartOver).copy(cloudResult = result, places = onlyInDrive),
        onDone = {},
        onTryAgain = {},
    )

    @Test
    fun review_off() = capture { Review(isStartOver = true) }

    @Test
    fun review_off_dark() = capture(dark = true) { Review(isStartOver = true) }

    @Test
    fun review_checking() = capture { Review(isStartOver = true, CloudChoice(isOn = true, isChecking = true)) }

    @Test
    fun review_checking_dark() =
        capture(dark = true) {
            Review(isStartOver = true, CloudChoice(isOn = true, isChecking = true))
        }

    @Test
    fun review_all() = capture { Review(isStartOver = true, previewCloudChoice) }

    @Test
    fun review_all_dark() = capture(dark = true) { Review(isStartOver = true, previewCloudChoice) }

    @Test
    fun review_some() = capture { Review(isStartOver = false, previewCloudChoice) }

    @Test
    fun review_some_dark() = capture(dark = true) { Review(isStartOver = false, previewCloudChoice) }

    @Test
    fun review_someOff() = capture { Review(isStartOver = false) }

    @Test
    fun review_someOff_dark() = capture(dark = true) { Review(isStartOver = false) }

    @Test
    fun review_offline() = capture { Review(true, stopped(CloudNeed.CONNECTION)) }

    @Test
    fun review_offline_dark() = capture(dark = true) { Review(true, stopped(CloudNeed.CONNECTION)) }

    @Test
    fun review_onlineMode() = capture { Review(true, stopped(CloudNeed.ONLINE_MODE)) }

    @Test
    fun review_onlineMode_dark() = capture(dark = true) { Review(true, stopped(CloudNeed.ONLINE_MODE)) }

    @Test
    fun review_access() = capture { Review(true, stopped(CloudNeed.ACCESS)) }

    @Test
    fun review_access_dark() = capture(dark = true) { Review(true, stopped(CloudNeed.ACCESS)) }

    @Test
    fun review_pin() = capture { Review(true, stopped(CloudNeed.COPY_PIN)) }

    @Test
    fun review_pin_dark() = capture(dark = true) { Review(true, stopped(CloudNeed.COPY_PIN)) }

    @Test
    fun review_update() = capture { Review(true, stopped(CloudNeed.APP_UPDATE)) }

    @Test
    fun review_update_dark() = capture(dark = true) { Review(true, stopped(CloudNeed.APP_UPDATE)) }

    @Test
    fun review_damaged() = capture { Review(true, CloudChoice(problem = CloudCheck.Damaged)) }

    @Test
    fun review_damaged_dark() = capture(dark = true) { Review(true, CloudChoice(problem = CloudCheck.Damaged)) }

    @Test
    fun review_failed() = capture { Review(true, CloudChoice(problem = CloudCheck.Failed)) }

    @Test
    fun review_failed_dark() = capture(dark = true) { Review(true, CloudChoice(problem = CloudCheck.Failed)) }

    @Test
    fun review_recordsOff() = capture { Review(false, stopped(CloudNeed.RECORDS)) }

    @Test
    fun review_recordsOff_dark() = capture(dark = true) { Review(false, stopped(CloudNeed.RECORDS)) }

    @Test
    fun save_before() = capture { Save(previewZip) }

    @Test
    fun save_before_dark() = capture(dark = true) { Save(previewZip) }

    @Test
    fun save_saving() = capture { Save(previewZip.copy(saving = BackupPlace.CLOUD)) }

    @Test
    fun save_saving_dark() = capture(dark = true) { Save(previewZip.copy(saving = BackupPlace.CLOUD)) }

    @Test
    fun save_drive() = capture { Save(previewZip.copy(cloudFile = previewFile)) }

    @Test
    fun save_drive_dark() = capture(dark = true) { Save(previewZip.copy(cloudFile = previewFile)) }

    @Test
    fun save_both() = capture { Save(previewZip.copy(cloudFile = previewFile, file = previewFile)) }

    @Test
    fun save_both_dark() = capture(dark = true) { Save(previewZip.copy(cloudFile = previewFile, file = previewFile)) }

    @Test
    fun save_failed() = capture { Save(previewZip.copy(cloudProblem = CloudSave.Failed)) }

    @Test
    fun save_failed_dark() = capture(dark = true) { Save(previewZip.copy(cloudProblem = CloudSave.Failed)) }

    @Test
    fun save_offline() = capture { Save(previewZip.copy(cloud = previewDrive.copy(need = CloudNeed.CONNECTION))) }

    @Test
    fun save_offline_dark() =
        capture(dark = true) {
            Save(previewZip.copy(cloud = previewDrive.copy(need = CloudNeed.CONNECTION)))
        }

    @Test
    fun save_changed() = capture { Save(previewZip.copy(cloudFile = previewFile.copy(version = "old"))) }

    @Test
    fun save_changed_dark() =
        capture(dark = true) {
            Save(previewZip.copy(cloudFile = previewFile.copy(version = "old")))
        }

    @Test
    fun save_password() = capture { ProtectBackup() }

    @Test
    fun save_password_dark() = capture(dark = true) { ProtectBackup() }

    @Test
    fun confirm_all() = capture { Confirm(clear(ClearStep.CONFIRM, isStartOver = true), previewCloudFile) }

    @Test
    fun confirm_all_dark() =
        capture(dark = true) {
            Confirm(clear(ClearStep.CONFIRM, isStartOver = true), previewCloudFile)
        }

    @Test
    fun confirm_some() = capture { Confirm(clear(ClearStep.CONFIRM)) }

    @Test
    fun confirm_some_dark() = capture(dark = true) { Confirm(clear(ClearStep.CONFIRM)) }

    @Test
    fun confirm_workingDrive() =
        capture {
            Confirm(clear(ClearStep.WORKING, isStartOver = true).copy(isClearingCloud = true))
        }

    @Test
    fun confirm_workingDrive_dark() =
        capture(dark = true) {
            Confirm(clear(ClearStep.WORKING, isStartOver = true).copy(isClearingCloud = true))
        }

    @Test
    fun confirm_workingPhone() = capture { Confirm(clear(ClearStep.WORKING, isStartOver = true)) }

    @Test
    fun confirm_workingPhone_dark() = capture(dark = true) { Confirm(clear(ClearStep.WORKING, isStartOver = true)) }

    @Test
    fun result_all() = capture { Result(ClearStep.DONE, CloudResult.CLEARED, isStartOver = true) }

    @Test
    fun result_all_dark() = capture(dark = true) { Result(ClearStep.DONE, CloudResult.CLEARED, isStartOver = true) }

    @Test
    fun result_some() = capture { Result(ClearStep.DONE, CloudResult.CLEARED) }

    @Test
    fun result_some_dark() = capture(dark = true) { Result(ClearStep.DONE, CloudResult.CLEARED) }

    @Test
    fun result_someLater() = capture { Result(ClearStep.DONE, CloudResult.LATER) }

    @Test
    fun result_someLater_dark() = capture(dark = true) { Result(ClearStep.DONE, CloudResult.LATER) }

    @Test
    fun result_driveFailed() = capture { Result(ClearStep.FAILED, CloudResult.FAILED, isStartOver = true) }

    @Test
    fun result_driveFailed_dark() =
        capture(dark = true) {
            Result(ClearStep.FAILED, CloudResult.FAILED, isStartOver = true)
        }

    @Test
    fun result_drivePartly() = capture { Result(ClearStep.FAILED, CloudResult.PARTLY, isStartOver = true) }

    @Test
    fun result_drivePartly_dark() =
        capture(dark = true) {
            Result(ClearStep.FAILED, CloudResult.PARTLY, isStartOver = true)
        }

    @Test
    fun result_phoneFailed() = capture { Result(ClearStep.FAILED, CloudResult.CLEARED, isStartOver = true) }

    @Test
    fun result_phoneFailed_dark() =
        capture(dark = true) {
            Result(ClearStep.FAILED, CloudResult.CLEARED, isStartOver = true)
        }

    @Test
    fun review_threePhones() =
        capture {
            Review(false, CloudChoice(isOn = true, otherPhones = listOf("Pixel 7", "Galaxy A54", "Redmi Note 12")))
        }

    @Test
    @Config(qualifiers = "w360dp-h640dp")
    fun stress_review_compact_font200() = capture(fontScale = 2f) { Review(true, stopped(CloudNeed.ACCESS)) }

    @Test
    @Config(qualifiers = "w844dp-h390dp")
    fun stress_save_landscape() = capture { Save(previewZip.copy(cloudFile = previewFile)) }

    @Test
    @Config(qualifiers = "my-w360dp-h640dp")
    fun stress_confirm_burmese_font130() = capture(fontScale = 1.3f) { Confirm(clear(ClearStep.CONFIRM)) }

    @Test
    @Config(qualifiers = "th-w360dp-h640dp")
    fun stress_result_thai_font130() = capture(fontScale = 1.3f) { Result(ClearStep.DONE, CloudResult.CLEARED) }
}
