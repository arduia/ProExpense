package com.arduia.expense.ui.account

import androidx.activity.ComponentActivity
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performSemanticsAction
import com.arduia.expense.data.AccountCloud
import com.arduia.expense.data.CloudNeed
import com.arduia.expense.data.FriendRepository
import com.arduia.expense.data.SignInQuestion
import com.arduia.expense.feature.importexport.BackupFile
import com.arduia.expense.feature.importexport.BackupPageState
import com.arduia.expense.feature.importexport.BackupPlace
import com.arduia.expense.feature.importexport.SavedBackup
import com.arduia.expense.testing.ComposeUiTests
import com.arduia.expense.testing.FakeAccountCloud
import com.arduia.expense.testing.NoFriendsRepository
import com.arduia.expense.ui.preview.previewQuestion
import com.arduia.expense.ui.theme.ProExpenseTheme
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.experimental.categories.Category
import org.junit.runner.RunWith
import org.koin.compose.KoinApplication
import org.koin.dsl.module
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/** REQ-PRD-5 R7-R10: the question after signing in, up to the answer; records leave only after they were saved. */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [33], qualifiers = "w427dp-h952dp")
@Category(ComposeUiTests::class)
class SignInQuestionFlowTest {
    @get:Rule
    val rule = createAndroidComposeRule<ComponentActivity>()

    private fun tap(tag: String) {
        rule.onNodeWithTag(tag).performSemanticsAction(SemanticsActions.OnClick)
        rule.waitForIdle()
    }

    private fun systemBack() {
        rule.runOnUiThread { rule.activity.onBackPressedDispatcher.onBackPressed() }
        rule.waitForIdle()
    }

    private val cloud = FakeAccountCloud()
    private var backup by mutableStateOf(BackupPageState(version = "1"))

    private fun show() {
        val fakes =
            module {
                single<AccountCloud> { cloud }
                single<FriendRepository> { NoFriendsRepository() }
            }
        rule.setContent {
            KoinApplication(application = { modules(fakes) }) {
                ProExpenseTheme {
                    val holder = rememberSignInQuestionHolder(backup)
                    SignInQuestionHost(
                        holder = holder,
                        email = "ken@example.com",
                        isBackupOpen = backup.isOpen,
                        onBackup = { backup = backup.copy(isOpen = true) },
                    )
                }
            }
        }
        ask(previewQuestion)
    }

    private fun ask(question: SignInQuestion?) {
        cloud.question.value = question
        rule.waitForIdle()
    }

    private fun saved(version: String) =
        SavedBackup(BackupFile("p", "backup.zip", "c", hasPassword = true, version = version), BackupPlace.FILE, 4)

    private fun become(state: BackupPageState) {
        backup = state
        rule.waitForIdle()
    }

    // C4: one answer adds them; while that runs it can go on in the background, and a failure is said again.
    @Test
    fun adding_goesOnInTheBackground_andAFailureIsSaid() {
        show()
        rule.onNodeWithText("Welcome back, Ken").assertExists()
        tap("merge-add")
        assertEquals(listOf("add"), cloud.answers)
        ask(SignInQuestion.Adding)
        rule.onNodeWithText("Adding to your profile").assertExists()
        systemBack()
        rule.onNodeWithText("Adding to your profile").assertDoesNotExist()
        ask(SignInQuestion.NotAdded(CloudNeed.CONNECTION))
        rule.onNodeWithText("Not added yet").assertExists()
        tap("merge-add")
        assertEquals(listOf("add", "add"), cloud.answers)
        ask(null)
        rule.onNodeWithText("Not added yet").assertDoesNotExist()
    }

    // C6 (R8): "This wasn't me" removes nothing before a backup of exactly these records is saved.
    @Test
    fun notMe_savesFirst_andOnlyThenGoesOn() {
        show()
        tap("merge-not-me")
        rule.onNodeWithText("Keep them apart").assertExists()
        tap("merge-backup")
        rule.onNodeWithText("Keep them apart").assertDoesNotExist()
        assertEquals(emptyList<String>(), cloud.answers)
        // Something was added after this file was written.
        become(backup.copy(saved = saved("1"), version = "2"))
        assertEquals(emptyList<String>(), cloud.answers)
        become(backup.copy(saved = saved("2")))
        assertEquals(listOf("without"), cloud.answers)
    }

    @Test
    fun backupClosedWithoutSaving_asksAgain_andALaterBackupRemovesNothing() {
        show()
        tap("merge-not-me")
        tap("merge-backup")
        become(backup.copy(isOpen = false))
        rule.onNodeWithText("Keep them apart").assertExists()
        become(backup.copy(isOpen = true, saved = saved("1")))
        assertEquals(emptyList<String>(), cloud.answers)
    }

    // R10: records that belong to another profile can never be added.
    @Test
    fun anotherProfile_offersNoAdding() {
        show()
        ask(SignInQuestion.OtherProfile("Maya", previewQuestion.amounts))
        rule.onNodeWithTag("merge-add").assertDoesNotExist()
        systemBack()
        assertEquals(listOf("decline"), cloud.answers)
    }

    @Test
    fun aNewQuestion_startsFromTheBeginning() {
        show()
        tap("merge-not-me")
        ask(null)
        ask(previewQuestion)
        rule.onNodeWithTag("merge-add").assertExists()
    }
}
