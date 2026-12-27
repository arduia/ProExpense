package com.arduia.expense.ui.sync

import androidx.activity.ComponentActivity
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsEnabled
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performSemanticsAction
import com.arduia.expense.feature.sync.DriveItem
import com.arduia.expense.feature.sync.DriveLine
import com.arduia.expense.feature.sync.GoogleDriveUiState
import com.arduia.expense.feature.sync.LockInfo
import com.arduia.expense.feature.sync.ui.GoogleDriveFlow
import com.arduia.expense.testing.ComposeUiTests
import com.arduia.expense.testing.FakeDrivePin
import com.arduia.expense.testing.FakeDuplicates
import com.arduia.expense.testing.fakeGoogleDrive
import com.arduia.expense.ui.theme.ProArtboard
import com.arduia.expense.ui.theme.ProExpenseTheme
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.flow.MutableStateFlow
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.experimental.categories.Category
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/** "Same expense?" from the Google Drive screen, with every frame between a tap and its answer (REQ-SYNC-3 R17). */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(
    sdk = [33],
    qualifiers = "w${ProArtboard.PIXEL_9_PRO_WIDTH_DP}dp-h${ProArtboard.PIXEL_9_PRO_HEIGHT_DP}dp",
)
@Category(ComposeUiTests::class)
class DuplicateFlowTest {
    @get:Rule
    val rule = createAndroidComposeRule<ComponentActivity>()

    private val duplicates = FakeDuplicates(FakeDuplicates.pair("a"), FakeDuplicates.pair("b", note = "Bus"))
    private val item = DriveItem(on = true, line = DriveLine.DONE)
    private val drive = GoogleDriveUiState.SignedIn("maya@example.com", item, item, lock = LockInfo(false, null))
    private val shown = MutableStateFlow<GoogleDriveUiState>(drive.copy(toCheck = 2))
    private var backs = 0

    private fun open() {
        rule.setContent {
            ProExpenseTheme {
                GoogleDriveFlow(
                    onBack = { backs++ },
                    controller = fakeGoogleDrive(shown),
                    pin = FakeDrivePin().controller,
                    duplicates = duplicates.controller,
                )
            }
        }
    }

    private fun tap(tag: String) = rule.onNodeWithTag(tag).performSemanticsAction(SemanticsActions.OnClick)

    private fun isShown(text: String) = rule.onAllNodesWithText(text).fetchSemanticsNodes().isNotEmpty()

    /** What the page says in each frame until it stays still. */
    private fun frames(
        count: Int = 40,
        vararg texts: String,
    ): List<List<String>> = List(count) { texts.filter(::isShown).also { rule.mainClock.advanceTimeByFrame() } }

    @Test
    fun openingWaitsForThePairs_andNeverSaysNothingToCheck() {
        duplicates.readGate = CompletableDeferred()
        open()
        rule.mainClock.autoAdvance = false
        tap("drive-check")
        val waiting = frames(texts = arrayOf(NOTHING, FIRST))
        assertTrue(waiting.all { it.isEmpty() })
        rule.onNodeWithContentDescription("Looking for expenses that are in twice").assertIsDisplayed()
        duplicates.readGate?.complete(Unit)
        val settled = frames(texts = arrayOf(NOTHING, FIRST))
        assertFalse(settled.any { NOTHING in it })
        assertEquals(listOf(FIRST), settled.last())
    }

    @Test
    fun keepOne_holdsThePair_showsTheNext_andUndoBringsItBack() {
        open()
        tap("drive-check")
        rule.waitForIdle()
        rule.onNodeWithText("1 of 2").assertIsDisplayed()
        rule.onNodeWithText("Added on Pixel 9 · this phone", substring = true).assertIsDisplayed()
        rule.onNodeWithText("Added on Galaxy A54", substring = true).assertIsDisplayed()

        duplicates.answerGate = CompletableDeferred()
        rule.mainClock.autoAdvance = false
        tap("same-one")
        assertTrue(frames(texts = arrayOf(NOTHING, FIRST, "Bus")).all { it == listOf(FIRST) })
        rule.onNodeWithTag("same-one").assertIsNotEnabled()
        rule.onNodeWithTag("same-both").assertIsNotEnabled()

        duplicates.answerGate?.complete(Unit)
        assertFalse(frames(texts = arrayOf(NOTHING)).any { it.isNotEmpty() })
        rule.onNodeWithText("Bus").assertIsDisplayed()
        rule.onNodeWithText("Later entry removed").assertIsDisplayed()
        rule.onNodeWithTag("same-one").assertIsEnabled()

        rule.onNode(hasText("Undo")).performSemanticsAction(SemanticsActions.OnClick)
        assertFalse(frames(texts = arrayOf(NOTHING)).any { it.isNotEmpty() })
        rule.onNodeWithText(FIRST).assertIsDisplayed()
        assertFalse(isShown("Later entry removed"))
    }

    private fun hasText(text: String) =
        SemanticsMatcher("has text $text and a click") { node ->
            node.config.contains(SemanticsActions.OnClick) &&
                node.config.getOrElse(SemanticsProperties.Text) { emptyList() }.any { it.text == text }
        }

    @Test
    fun keepBoth_ofTheLast_endsWithNothingToCheck() {
        duplicates.pairs.value = duplicates.pairs.value.take(1)
        open()
        tap("drive-check")
        rule.waitForIdle()
        tap("same-both")
        rule.waitForIdle()
        rule.onNodeWithText(NOTHING).assertIsDisplayed()
        assertFalse(isShown("Later entry removed"))
    }

    @Test
    fun aFailedAnswer_saysThatNothingChanged_andKeepsThePair() {
        duplicates.fails = true
        open()
        tap("drive-check")
        rule.waitForIdle()
        rule.mainClock.autoAdvance = false
        tap("same-one")
        frames()
        rule.onNodeWithText("Nothing was changed. Try again.").assertIsDisplayed()
        rule.onNodeWithText(FIRST).assertIsDisplayed()
        rule.onNodeWithTag("same-one").assertIsEnabled()
    }

    // The header's back and the phone's back lead to the same place.
    @Test
    fun back_leadsToGoogleDrive_eitherWay() {
        open()
        listOf<() -> Unit>(
            { rule.onNodeWithContentDescription("Back").performSemanticsAction(SemanticsActions.OnClick) },
            { rule.runOnUiThread { rule.activity.onBackPressedDispatcher.onBackPressed() } },
        ).forEach { back ->
            tap("drive-check")
            rule.waitForIdle()
            rule.onNodeWithText("Same expense?").assertIsDisplayed()
            back()
            rule.waitForIdle()
            assertFalse(isShown("Same expense?"))
            rule.onNodeWithTag("drive-to-check").assertExists()
        }
        assertEquals(0, backs)
    }

    @Test
    fun theCardIsThere_onlyWhileSomethingWaits() {
        open()
        rule.onNodeWithText("2 expenses may be in twice").assertExists()
        shown.value = drive.copy(toCheck = 1)
        rule.waitForIdle()
        rule.onNodeWithText("1 expense may be in twice").assertExists()
        shown.value = drive
        rule.waitForIdle()
        rule.onNodeWithTag("drive-to-check").assertDoesNotExist()
        assertFalse(isShown("TO CHECK") || isShown("To check"))
    }

    private companion object {
        const val NOTHING = "Nothing to check"
        const val FIRST = "Taxi home"
    }
}
