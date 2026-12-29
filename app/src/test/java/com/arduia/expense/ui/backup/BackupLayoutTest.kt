package com.arduia.expense.ui.backup

import androidx.activity.ComponentActivity
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.assertIsSelected
import androidx.compose.ui.test.getUnclippedBoundsInRoot
import androidx.compose.ui.test.hasClickAction
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.unit.DpRect
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.height
import com.arduia.expense.data.CloudNeed
import com.arduia.expense.data.CloudPlace
import com.arduia.expense.feature.importexport.BackupPageState
import com.arduia.expense.feature.importexport.BackupPlace
import com.arduia.expense.feature.importexport.CloudImportState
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
import com.arduia.expense.ui.theme.ProArtboard
import com.arduia.expense.ui.theme.ProExpenseTheme
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.experimental.categories.Category
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/** One role has one size and one place on every page of Backup, and the button says and does what is possible. */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(
    sdk = [33],
    qualifiers = "w${ProArtboard.PIXEL_9_PRO_WIDTH_DP}dp-h${ProArtboard.PIXEL_9_PRO_HEIGHT_DP}dp",
)
@Category(ComposeUiTests::class)
class BackupLayoutTest {
    @get:Rule
    val rule = createAndroidComposeRule<ComponentActivity>()

    private var shown by mutableStateOf<@Composable () -> Unit>({})

    private fun start() = rule.setContent { ProExpenseTheme { shown() } }

    private fun boundsOf(
        matcher: SemanticsMatcher,
        page: @Composable () -> Unit,
    ): DpRect {
        shown = page
        rule.waitForIdle()
        return rule.onNode(matcher).getUnclippedBoundsInRoot()
    }

    @Composable
    private fun Tabs(
        state: BackupPageState,
        cloud: CloudImportState = previewCloudBackups,
        actions: BackupTabsActions = BackupTabsActions(),
    ) = BackupTabsScreen(state, cloud, actions)

    @Test
    fun theMainButton_isAtTheSamePlaceOnEveryPage() {
        start()
        val done = hasText("Done") and hasClickAction()
        val bounds =
            listOf(
                boundsOf(hasTestTag("back-up")) { Tabs(previewBackupPage) },
                boundsOf(done) { BackupSavedScreen(previewSavedInDrive, onDone = {}, onShare = {}) },
                boundsOf(hasTestTag("restore-start")) { RestoreReviewScreen(previewReview, RestoreActions()) },
                boundsOf(done) {
                    val restored = previewReview.copy(step = RestoreStep.RESTORED, summary = previewSummary)
                    RestoreResultScreen(restored, RestoreActions())
                },
            )
        assertEquals(bounds.toString(), 1, bounds.distinct().size)
        assertTrue(bounds.first().height >= 48.dp)
    }

    @Test
    fun theTabs_doNotMove() {
        start()
        val restore = hasText("Restore") and hasClickAction()
        val bounds =
            listOf(
                boundsOf(restore) { Tabs(previewBackupPage.copy(tab = null, amounts = null)) },
                boundsOf(restore) { Tabs(previewBackupPage) },
                boundsOf(restore) { Tabs(previewRestoreTab) },
            )
        assertEquals(bounds.toString(), 1, bounds.distinct().size)
    }

    @Test
    fun aKind_hasOneRowHeight_whereverItIsCounted() {
        start()
        val row = hasText("Repeating bills")
        val next = hasText("Plans")
        val steps =
            listOf<@Composable () -> Unit>(
                { Tabs(previewBackupPage) },
                { RestoreReviewScreen(previewReview, RestoreActions()) },
                {
                    val restored = previewReview.copy(step = RestoreStep.RESTORED, summary = previewSummary)
                    RestoreResultScreen(restored, RestoreActions())
                },
            ).map { page -> boundsOf(next, page).top - boundsOf(row, page).top }
        assertTrue(steps.toString(), steps.all { (it - steps.first()).value in -0.5f..0.5f })
    }

    // R5: one of the two places is always chosen, and a screen reader hears it.
    @Test
    fun thePlaces_areOneChoice() {
        start()
        var chosen: BackupPlace? = null
        shown = { Tabs(previewBackupPage, actions = BackupTabsActions(onChoose = { chosen = it })) }
        val radio = SemanticsMatcher.expectValue(SemanticsProperties.Role, Role.RadioButton)
        assertEquals(2, rule.onAllNodes(radio).fetchSemanticsNodes().size)
        rule.onNode(hasTestTag("place-drive")).assertIsSelected()
        rule.onNode(hasTestTag("place-file")).performScrollTo().performClick()
        assertEquals(BackupPlace.FILE, chosen)
    }

    // R6, C5: while Drive cannot be used the button is off, and the file stays a way out.
    @Test
    fun whateverStandsInTheWayOfDrive_turnsTheButtonOff() {
        start()
        val inTheWay =
            CloudNeed.entries.map { previewBackupPage.copy(need = it) } +
                previewBackupPage.copy(cloud = CloudPlace.SignedOut())
        inTheWay.forEach { state ->
            shown = { Tabs(state) }
            rule.waitForIdle()
            rule.onNode(hasTestTag("back-up")).assertIsNotEnabled()
            assertTrue(state.copy(chosen = BackupPlace.FILE).canBackUp)
        }
    }

    // R15: nothing leads away while the records are written, except "Stop".
    @Test
    fun whileRestoring_onlyStopIsOffered() {
        start()
        shown = { RestoreReviewScreen(previewReview.copy(step = RestoreStep.RESTORING), RestoreActions()) }
        rule.waitForIdle()
        val ways = rule.onAllNodes(hasClickAction()).fetchSemanticsNodes()
        assertEquals(1, ways.size)
        rule.onNode(hasText("Stop") and hasClickAction()).assertExists()
    }
}
