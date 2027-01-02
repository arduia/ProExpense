package com.arduia.expense.ui.account

import androidx.activity.ComponentActivity
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.test.assertIsEnabled
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.assertIsOff
import androidx.compose.ui.test.assertIsOn
import androidx.compose.ui.test.junit4.StateRestorationTester
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performSemanticsAction
import com.arduia.expense.data.CloudNeed
import com.arduia.expense.data.SignOutState
import com.arduia.expense.testing.ComposeUiTests
import com.arduia.expense.ui.preview.previewUnsent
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

/** REQ-PRD-5 R12-R15: the choice while signing out; removing is never on before everything is saved. */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [33], qualifiers = "w427dp-h952dp")
@Category(ComposeUiTests::class)
class SignOutFlowTest {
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

    private var state by mutableStateOf<SignOutState>(SignOutState.Closed)
    private val calls = mutableListOf<String>()
    private val seen = mutableListOf<Pair<SignOutState, Boolean>>()
    private val restoration = StateRestorationTester(rule)

    private fun show() {
        restoration.setContent {
            val choice = rememberSignOutChoice(state)
            seen += state to choice.isRemoving
            ProExpenseTheme {
                SignOutSheet(
                    state = state,
                    choice = choice,
                    actions =
                        SignOutActions(
                            onClose = { calls += "close" },
                            onSave = { calls += "save" },
                            onBackup = { calls += "backup" },
                            onSignOut = { remove, anyway -> calls += "remove=$remove anyway=$anyway" },
                        ),
                )
            }
        }
        rule.waitForIdle()
    }

    private fun become(next: SignOutState) {
        state = next
        rule.waitForIdle()
    }

    private fun assertRemovingOnlyWhenSaved() =
        assertTrue("$seen", seen.none { (state, isRemoving) -> isRemoving && state != SignOutState.Saved })

    // C10, C11: nothing can be chosen while checking; with everything saved, removing is on.
    @Test
    fun checked_andSaved_removes() {
        show()
        become(SignOutState.Checking)
        rule.onNodeWithTag("sign-out").assertIsNotEnabled()
        rule.onNodeWithTag("sign-out-remove").assertDoesNotExist()
        become(SignOutState.Saved)
        rule.onNodeWithTag("sign-out-remove").assertIsOn()
        rule.onNodeWithTag("sign-out").assertIsEnabled()
        tap("sign-out")
        assertEquals(listOf("remove=true anyway=false"), calls)
        assertRemovingOnlyWhenSaved()
    }

    @Test
    fun switchedOff_keepsTheRecords() {
        show()
        become(SignOutState.Saved)
        tap("sign-out-remove")
        rule.onNodeWithTag("sign-out-remove").assertIsOff()
        tap("sign-out")
        assertEquals(listOf("remove=false anyway=false"), calls)
    }

    // C12, C13 (R14): off while something is missing, and it does not come on by itself once that is saved.
    @Test
    fun unsaved_staysOff_alsoAfterSaving() {
        show()
        listOf(SignOutState.Checking, SignOutState.Unsaved(previewUnsent)).forEach(::become)
        rule.onNodeWithTag("sign-out-remove").assertIsOff()
        rule.onNodeWithText("2 expenses, 1 loan").assertExists()
        tap("sign-out-save")
        assertEquals(listOf("save"), calls)
        listOf(
            SignOutState.Checking,
            SignOutState.NotSaved(CloudNeed.CONNECTION, previewUnsent),
            SignOutState.Checking,
            SignOutState.Saved,
        ).forEach(::become)
        rule.onNodeWithTag("sign-out-remove").assertIsOff()
        assertRemovingOnlyWhenSaved()
    }

    // R14: turning it on anyway names what would be lost; back only closes that question.
    @Test
    fun removingAnyway_asksOnceMore() {
        show()
        become(SignOutState.Unsaved(previewUnsent))
        tap("sign-out-remove")
        rule.onNodeWithText("Remove 3 unsaved changes?").assertExists()
        rule
            .onNodeWithText("2 expenses and 1 loan are only on this phone. They cannot be brought back.")
            .assertExists()
        systemBack()
        rule.onNodeWithText("Not everything is saved yet").assertExists()
        assertEquals(emptyList<String>(), calls)

        tap("sign-out-remove")
        tap("sign-out-keep")
        tap("sign-out-remove-anyway")
        assertEquals(listOf("remove=false anyway=false", "remove=true anyway=true"), calls)
    }

    // The question belongs to one answer: a new check takes it away.
    @Test
    fun aNewCheck_closesTheQuestion() {
        show()
        become(SignOutState.OnlyCopy)
        tap("sign-out-remove")
        rule.onNodeWithTag("sign-out-remove-anyway").assertExists()
        listOf(SignOutState.Checking, SignOutState.OnlyCopy).forEach(::become)
        rule.onNodeWithTag("sign-out-remove-anyway").assertDoesNotExist()
        rule.onNodeWithTag("sign-out-remove").assertIsOff()
        tap("sign-out-backup")
        assertEquals(listOf("backup"), calls)
    }

    // The next sign-out starts again, with removing on.
    @Test
    fun closed_forgetsTheChoice() {
        show()
        become(SignOutState.Saved)
        tap("sign-out-remove")
        listOf(SignOutState.Closed, SignOutState.Checking, SignOutState.Saved).forEach(::become)
        rule.onNodeWithTag("sign-out-remove").assertIsOn()
    }

    @Test
    fun theChoice_isThereAfterTheScreenWasRemade() {
        show()
        become(SignOutState.Saved)
        tap("sign-out-remove")
        restoration.emulateSavedInstanceStateRestore()
        rule.onNodeWithTag("sign-out-remove").assertIsOff()
    }

    // R11: the account itself is nowhere else, so leaving without it is its own answer.
    @Test
    fun theAccountNotSaved_offersSavingFirst() {
        show()
        become(SignOutState.AccountNotSaved())
        rule.onNodeWithTag("sign-out").assertIsNotEnabled()
        tap("sign-out-save")
        tap("sign-out-backup")
        tap("sign-out-without")
        assertEquals(listOf("save", "backup", "remove=false anyway=true"), calls)
    }

    // While the records leave, back does nothing.
    @Test
    fun whileLeaving_backDoesNothing() {
        show()
        become(SignOutState.Leaving)
        rule.onNodeWithTag("sign-out").assertIsNotEnabled()
    }
}
