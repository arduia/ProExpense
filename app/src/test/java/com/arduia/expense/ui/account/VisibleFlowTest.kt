package com.arduia.expense.ui.account

import androidx.activity.ComponentActivity
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.test.assertIsOff
import androidx.compose.ui.test.assertIsOn
import androidx.compose.ui.test.assertTextContains
import androidx.compose.ui.test.hasSetTextAction
import androidx.compose.ui.test.junit4.StateRestorationTester
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performSemanticsAction
import androidx.compose.ui.test.performTextInput
import androidx.compose.ui.test.performTextReplacement
import com.arduia.expense.data.AccountRepository
import com.arduia.expense.testing.ComposeUiTests
import com.arduia.expense.testing.FakeAccounts
import com.arduia.expense.ui.preview.previewAccountSignedIn
import com.arduia.expense.ui.theme.ProExpenseTheme
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Rule
import org.junit.Test
import org.junit.experimental.categories.Category
import org.junit.runner.RunWith
import org.koin.compose.KoinApplication
import org.koin.dsl.module
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/** REQ-PRD-5 R17-R20: what friends see, and the optional account name. */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [33], qualifiers = "w427dp-h952dp")
@Category(ComposeUiTests::class)
class VisibleFlowTest {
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

    private val accounts = FakeAccounts()
    private val restoration = StateRestorationTester(rule)

    private fun show() {
        restoration.setContent {
            KoinApplication(application = { modules(module { single<AccountRepository> { accounts } }) }) {
                ProExpenseTheme {
                    val pages = rememberAccountPages()
                    val account by accounts.observe().collectAsState()
                    YourAccountScreen(
                        state = previewAccountSignedIn.copy(account = account),
                        actions = AccountActions(page = rememberAccountPageActions(account, pages)),
                        page = pages.page,
                    )
                }
            }
        }
        rule.waitForIdle()
    }

    private fun openAccountName() {
        tap("visible-details")
        tap("visible-account-name")
    }

    // R18: the email is hidden until the user shows it.
    @Test
    fun theEmail_isHiddenUntilShown() {
        show()
        rule.onNodeWithTag("visible-email").assertDoesNotExist()
        tapToggle()
        rule.onNodeWithTag("visible-email").assertIsOff()
        rule.onNodeWithText("ken@example.com").assertDoesNotExist()
        tap("visible-email")
        rule.onNodeWithTag("visible-email").assertIsOn()
        rule.onNodeWithText("ken@example.com").assertExists()
    }

    // R17: the eye says whether it is on, and the friends' view outlives the PIN lock.
    @Test
    fun theEye_switchesTheViewOfTheSamePage() {
        show()
        rule.onNodeWithTag(EYE).assertIsOff()
        rule.onNodeWithText("Your account").assertExists()
        tapToggle()
        rule.onNodeWithTag(EYE).assertIsOn()
        rule.onNodeWithText("What friends see").assertExists()
        rule.onNodeWithTag("account-sign-out").assertDoesNotExist()
        restoration.emulateSavedInstanceStateRestore()
        rule.onNodeWithTag(EYE).assertIsOn()
        tapToggle()
        rule.onNodeWithTag("account-sign-out").assertExists()
    }

    private fun tapToggle() = tap(EYE)

    // R19: any name, never needed; emoji are refused as they are typed, with the reason.
    @Test
    fun theAccountName_isOptional_andTakesNoEmoji() {
        show()
        openAccountName()
        rule.onNode(hasSetTextAction()).performTextInput("Ken's wallet 2")
        rule.onNode(hasSetTextAction()).performTextReplacement("Ken \uD83D\uDE00")
        rule.onNodeWithText("Emoji can’t be used here.").assertExists()
        rule.onNode(hasSetTextAction()).assertTextContains("Ken's wallet 2")
        tap("account-name-save")
        assertEquals("Ken's wallet 2", accounts.account.value?.accountName)
        rule.onNodeWithText("Ken's wallet 2").assertExists()
        tap("visible-account-name")
        rule.onNode(hasSetTextAction()).performTextReplacement("")
        tap("account-name-save")
        assertNull(accounts.account.value?.accountName)
    }

    @Test
    fun aNameThatCannotBeKept_staysInTheField() {
        accounts.isFailing = true
        show()
        openAccountName()
        rule.onNode(hasSetTextAction()).performTextInput("Ken")
        tap("account-name-save")
        rule.onNode(hasSetTextAction()).assertTextContains("Ken")
    }

    // Back: from the name to the details, then to the page.
    @Test
    fun back_goesStepByStep_andTheNameOutlivesTheLock() {
        show()
        openAccountName()
        rule.onNode(hasSetTextAction()).performTextInput("Ken")
        restoration.emulateSavedInstanceStateRestore()
        rule.onNode(hasSetTextAction()).assertTextContains("Ken")
        systemBack()
        rule.onNodeWithTag("visible-account-name").assertExists()
        systemBack()
        rule.onNodeWithTag("visible-account-name").assertDoesNotExist()
        rule.onNodeWithTag("account-name-edit").assertExists()
        assertNull(accounts.account.value?.accountName)
    }

    private companion object {
        const val EYE = "account-friends-view"
    }
}
