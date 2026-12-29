package com.arduia.expense.ui.backup

import androidx.activity.ComponentActivity
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.mutableStateOf
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.hasClickAction
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onLast
import androidx.compose.ui.unit.Density
import com.arduia.expense.data.CloudPlace
import com.arduia.expense.feature.importexport.BackupPlace
import com.arduia.expense.feature.importexport.R
import com.arduia.expense.feature.importexport.RestoreStep
import com.arduia.expense.feature.importexport.ui.BackupSavedScreen
import com.arduia.expense.feature.importexport.ui.BackupTabsActions
import com.arduia.expense.feature.importexport.ui.BackupTabsScreen
import com.arduia.expense.feature.importexport.ui.RestoreActions
import com.arduia.expense.feature.importexport.ui.RestoreResultScreen
import com.arduia.expense.feature.importexport.ui.RestoreReviewScreen
import com.arduia.expense.feature.importexport.ui.preview.previewBackupPage
import com.arduia.expense.feature.importexport.ui.preview.previewCloudBackups
import com.arduia.expense.feature.importexport.ui.preview.previewRestoreTab
import com.arduia.expense.feature.importexport.ui.preview.previewReview
import com.arduia.expense.feature.importexport.ui.preview.previewSavedInDrive
import com.arduia.expense.feature.importexport.ui.preview.previewSummary
import com.arduia.expense.testing.ComposeUiTests
import com.arduia.expense.ui.theme.ProExpenseTheme
import org.junit.Rule
import org.junit.Test
import org.junit.experimental.categories.Category
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/** C23: the main button stays in view with 200% text, in a short window and in the longest languages. */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [33], qualifiers = PHONE)
@Category(ComposeUiTests::class)
class BackupButtonStaysTest {
    @get:Rule
    val rule = createAndroidComposeRule<ComponentActivity>()

    private fun check(
        font: Float = 1f,
        button: String? = null,
        content: @Composable () -> Unit,
    ) {
        rule.setContent {
            val density = LocalDensity.current.density
            CompositionLocalProvider(LocalDensity provides Density(density, font)) {
                ProExpenseTheme { content() }
            }
        }
        rule.waitForIdle()
        if (button != null) rule.onNode(hasTestTag(button)).assertIsDisplayed()
        if (button == null) rule.onAllNodes(hasClickAction()).onLast().assertIsDisplayed()
    }

    private val file = previewBackupPage.copy(chosen = BackupPlace.FILE, failed = BackupPlace.FILE)
    private val restored = previewReview.copy(step = RestoreStep.RESTORED, summary = previewSummary)

    @Composable
    private fun BackUp() = BackupTabsScreen(previewBackupPage, previewCloudBackups, BackupTabsActions())

    @Composable
    private fun Failed() = BackupTabsScreen(file, previewCloudBackups, BackupTabsActions())

    @Composable
    private fun Restore() = BackupTabsScreen(previewRestoreTab, previewCloudBackups, BackupTabsActions())

    @Composable
    private fun Review() = RestoreReviewScreen(previewReview, RestoreActions())

    @Composable
    private fun Saved() = BackupSavedScreen(previewSavedInDrive, onDone = {}, onShare = {})

    @Composable
    private fun Restored() = RestoreResultScreen(restored, RestoreActions())

    @Test
    fun backUp_font200() = check(font = 2f, button = "back-up") { BackUp() }

    @Test
    fun review_font200() = check(font = 2f, button = "restore-start") { Review() }

    @Test
    fun restore_font200() = check(font = 2f, button = "restore-file") { Restore() }

    @Test
    fun saved_font200() = check(font = 2f) { Saved() }

    @Test
    fun restored_font200() = check(font = 2f) { Restored() }

    @Test
    @Config(qualifiers = SHORT)
    fun backUp_short() = check(font = 1.3f, button = "back-up") { BackUp() }

    // "Try again" alone does not say what went wrong.
    @Test
    @Config(qualifiers = SHORT)
    fun whyItWasNotSaved_comesIntoView() {
        val state = mutableStateOf(file.copy(failed = null))
        check { BackupTabsScreen(state.value, previewCloudBackups, BackupTabsActions()) }
        val reason = rule.activity.getString(R.string.backup_file_failed)
        rule.onNode(hasText(reason)).assertDoesNotExist()
        state.value = file
        rule.waitForIdle()
        rule.onNode(hasText(reason)).assertIsDisplayed()
    }

    @Test
    @Config(qualifiers = SHORT)
    fun whyItWasNotSaved_isInView_whenThePageIsOpenedAgain() {
        check { Failed() }
        rule.onNode(hasText(rule.activity.getString(R.string.backup_file_failed))).assertIsDisplayed()
    }

    @Test
    @Config(qualifiers = SHORT)
    fun whyDriveCannotBeUsed_comesIntoView_whenItIsChosen() {
        val signedOut = file.copy(failed = null, cloud = CloudPlace.SignedOut())
        val state = mutableStateOf(signedOut)
        check(font = 1.3f) { BackupTabsScreen(state.value, previewCloudBackups, BackupTabsActions()) }
        state.value = signedOut.copy(chosen = BackupPlace.CLOUD)
        rule.waitForIdle()
        rule.onNode(hasText(rule.activity.getString(R.string.backup_drive_signed_out))).assertIsDisplayed()
    }

    @Test
    @Config(qualifiers = SHORT)
    fun review_short() = check(font = 1.3f, button = "restore-start") { Review() }

    @Test
    @Config(qualifiers = WIDE)
    fun backUp_landscape() = check(button = "back-up") { BackUp() }

    @Test
    @Config(qualifiers = WIDE)
    fun saved_landscape() = check { Saved() }

    @Test
    @Config(qualifiers = "my-$PHONE")
    fun backUp_burmese() = check(button = "back-up") { Failed() }

    @Test
    @Config(qualifiers = "my-$PHONE")
    fun review_burmese() = check(button = "restore-start") { Review() }

    @Test
    @Config(qualifiers = "th-$PHONE")
    fun backUp_thai() = check(button = "back-up") { BackUp() }

    @Test
    @Config(qualifiers = "th-$PHONE")
    fun restore_thai() = check(button = "restore-file") { Restore() }
}

private const val PHONE = "w427dp-h952dp"
private const val SHORT = "w360dp-h640dp"
private const val WIDE = "w844dp-h390dp-land"
