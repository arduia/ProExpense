package com.arduia.expense.ui.cleardata

import androidx.compose.runtime.Composable
import com.arduia.expense.data.CloudNeed
import com.arduia.expense.feature.importexport.BackupState
import com.arduia.expense.feature.importexport.DriveCopyState
import com.arduia.expense.feature.importexport.DriveCopyStep
import com.arduia.expense.feature.importexport.ui.DriveCopyActions
import com.arduia.expense.feature.importexport.ui.DriveCopyScreen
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

/** Delete the Drive copy (REQ-MORE-5 R15). */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(
    sdk = [33],
    qualifiers = "w${ProArtboard.PIXEL_9_PRO_WIDTH_DP}dp-h${ProArtboard.PIXEL_9_PRO_HEIGHT_DP}dp",
)
@Category(ScreenshotTests::class)
class DriveCopyScreenshotTest : StateScreenshots() {
    private val saved = previewBackup.copy(file = previewFile.copy(hasPassword = false))
    private val offline = previewBackup.copy(cloud = previewDrive.copy(need = CloudNeed.CONNECTION))

    @Composable
    private fun Copy(
        step: DriveCopyStep = DriveCopyStep.READY,
        backup: BackupState = saved,
        otherPhones: List<String> = listOf("Pixel 7"),
    ) = DriveCopyScreen(DriveCopyState(isOpen = true, step = step, otherPhones = otherPhones), backup, DriveCopyActions())

    @Test
    fun locked() = capture { Copy(backup = previewBackup) }

    @Test
    fun locked_dark() = capture(dark = true) { Copy(backup = previewBackup) }

    @Test
    fun offline() = capture { Copy(backup = offline) }

    @Test
    fun offline_dark() = capture(dark = true) { Copy(backup = offline) }

    @Test
    fun ready() = capture { Copy() }

    @Test
    fun ready_dark() = capture(dark = true) { Copy() }

    @Test
    fun question() = capture { Copy(DriveCopyStep.CONFIRM) }

    @Test
    fun question_dark() = capture(dark = true) { Copy(DriveCopyStep.CONFIRM) }

    @Test
    fun working() = capture { Copy(DriveCopyStep.WORKING) }

    @Test
    fun working_dark() = capture(dark = true) { Copy(DriveCopyStep.WORKING) }

    @Test
    fun done() = capture { Copy(DriveCopyStep.DONE) }

    @Test
    fun done_dark() = capture(dark = true) { Copy(DriveCopyStep.DONE) }

    @Test
    fun notFinished() = capture { Copy(DriveCopyStep.NOT_FINISHED) }

    @Test
    fun notFinished_dark() = capture(dark = true) { Copy(DriveCopyStep.NOT_FINISHED) }

    @Test
    @Config(qualifiers = "w360dp-h640dp")
    fun stress_ready_compact_font200() =
        capture(fontScale = 2f) { Copy(otherPhones = listOf("Pixel 7", "Galaxy S24 Ultra of the family", "Redmi Note 13")) }
}
