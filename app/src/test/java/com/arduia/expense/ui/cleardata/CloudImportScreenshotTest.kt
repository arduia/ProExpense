package com.arduia.expense.ui.cleardata

import androidx.compose.runtime.Composable
import com.arduia.expense.data.CloudNeed
import com.arduia.expense.data.CloudPlace
import com.arduia.expense.feature.importexport.CloudImportState
import com.arduia.expense.feature.importexport.ui.DeleteBackupDialog
import com.arduia.expense.feature.importexport.ui.ImportActions
import com.arduia.expense.feature.importexport.ui.MoreImportScreen
import com.arduia.expense.feature.importexport.ui.preview.previewCloudBackups
import com.arduia.expense.feature.importexport.ui.preview.previewMoreImportEmpty
import com.arduia.expense.testing.ScreenshotTests
import com.arduia.expense.ui.theme.ProArtboard
import org.junit.Test
import org.junit.experimental.categories.Category
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/** The backups in Google Drive on Data Import (REQ-MORE-5 R29, R30). */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(
    sdk = [33],
    qualifiers = "w${ProArtboard.PIXEL_9_PRO_WIDTH_DP}dp-h${ProArtboard.PIXEL_9_PRO_HEIGHT_DP}dp",
)
@Category(ScreenshotTests::class)
class CloudImportScreenshotTest : StateScreenshots() {
    private val newest = previewCloudBackups.files.orEmpty().first()
    private val older = previewCloudBackups.files.orEmpty().last()

    @Composable
    private fun Import(state: CloudImportState) {
        MoreImportScreen(previewMoreImportEmpty, ImportActions(), cloud = state)
        DeleteBackupDialog(state.asked, onDelete = {}, onKeep = {})
    }

    @Test
    fun list() = capture { Import(previewCloudBackups) }

    @Test
    fun list_dark() = capture(dark = true) { Import(previewCloudBackups) }

    @Test
    fun loading() = capture { Import(previewCloudBackups.copy(files = null)) }

    @Test
    fun loading_dark() = capture(dark = true) { Import(previewCloudBackups.copy(files = null)) }

    @Test
    fun none() = capture { Import(previewCloudBackups.copy(files = emptyList())) }

    @Test
    fun none_dark() = capture(dark = true) { Import(previewCloudBackups.copy(files = emptyList())) }

    @Test
    fun signedOut() = capture { Import(previewCloudBackups.copy(place = CloudPlace.SignedOut(), files = null)) }

    @Test
    fun signedOut_dark() =
        capture(dark = true) {
            Import(previewCloudBackups.copy(place = CloudPlace.SignedOut(), files = null))
        }

    @Test
    fun offline() = capture { Import(previewCloudBackups.copy(files = null, need = CloudNeed.CONNECTION)) }

    @Test
    fun offline_dark() =
        capture(dark = true) {
            Import(previewCloudBackups.copy(files = null, need = CloudNeed.CONNECTION))
        }

    @Test
    fun opening() = capture { Import(previewCloudBackups.copy(busy = newest)) }

    @Test
    fun opening_dark() = capture(dark = true) { Import(previewCloudBackups.copy(busy = newest)) }

    @Test
    fun failed() = capture { Import(previewCloudBackups.copy(notOpened = newest)) }

    @Test
    fun failed_dark() = capture(dark = true) { Import(previewCloudBackups.copy(notOpened = newest)) }

    @Test
    fun delete() = capture { Import(previewCloudBackups.copy(asked = older)) }

    @Test
    fun delete_dark() = capture(dark = true) { Import(previewCloudBackups.copy(asked = older)) }

    @Test
    fun refused() = capture { Import(previewCloudBackups.copy(files = null, hasFailed = true)) }

    @Test
    fun paused() = capture { Import(previewCloudBackups.copy(files = null, need = CloudNeed.ONLINE_MODE)) }

    @Test
    fun notDeleted() = capture { Import(previewCloudBackups.copy(notDeleted = older)) }

    @Test
    @Config(qualifiers = "w360dp-h640dp")
    fun stress_list_compact_font200() = capture(fontScale = 2f) { Import(previewCloudBackups) }

    @Test
    @Config(qualifiers = "my-w360dp-h640dp")
    fun stress_delete_burmese_font130() = capture(fontScale = 1.3f) { Import(previewCloudBackups.copy(asked = older)) }
}
