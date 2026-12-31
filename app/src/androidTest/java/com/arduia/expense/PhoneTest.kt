package com.arduia.expense

import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.hasClickAction
import androidx.compose.ui.test.hasContentDescription
import androidx.compose.ui.test.hasSetTextAction
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.performSemanticsAction
import androidx.compose.ui.test.performTextReplacement
import com.arduia.expense.ui.MainActivity
import org.junit.Rule

/** The test methods are steps in the order of their names, each in a new process: scripts/run-phone-tests.sh. */
@Retention(AnnotationRetention.RUNTIME)
@Target(AnnotationTarget.CLASS)
annotation class RunsInSteps

/** The real app with its encrypted database and the Android Keystore; nothing is replaced. */
@OptIn(ExperimentalTestApi::class)
abstract class PhoneTest {
    @get:Rule
    val rule = createAndroidComposeRule<MainActivity>()

    protected fun setUp(name: String) {
        tap(hasText("Get started"))
        waitFor(hasText("Start tracking"))
        rule.onNode(hasSetTextAction()).performTextReplacement(name)
        tap(hasText("Start tracking"))
        waitFor(hasText(FIRST_EXPENSE_INVITATION))
    }

    protected fun closeInvitation() {
        tap(hasContentDescription("Close"))
        rule.waitUntilDoesNotExist(hasText(FIRST_EXPENSE_INVITATION), WAIT_MILLIS)
    }

    protected fun saveFirstExpense(amount: String) {
        tap(hasText("Try last expense"))
        waitFor(hasText("Next >"))
        type(amount)
        tap(hasText("Save"))
        waitFor(hasText("First expense saved", substring = true))
    }

    protected fun waitForHome() = waitFor(hasTestTag("home_list"))

    protected fun type(keys: String) = keys.forEach { tap(hasText("$it")) }

    protected fun tap(matcher: SemanticsMatcher) {
        val target = matcher and hasClickAction()
        waitFor(target)
        rule.onAllNodes(target)[0].performSemanticsAction(SemanticsActions.OnClick)
    }

    protected fun waitFor(matcher: SemanticsMatcher) = rule.waitUntilAtLeastOneExists(matcher, WAIT_MILLIS)

    private companion object {
        const val WAIT_MILLIS = 20_000L
        const val FIRST_EXPENSE_INVITATION = "Your notebook is ready"
    }
}
