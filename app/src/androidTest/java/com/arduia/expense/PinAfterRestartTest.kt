package com.arduia.expense

import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.test.assertIsEnabled
import androidx.compose.ui.test.hasAnyChild
import androidx.compose.ui.test.hasClickAction
import androidx.compose.ui.test.hasContentDescription
import androidx.compose.ui.test.hasSetTextAction
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.performSemanticsAction
import androidx.compose.ui.test.performTextReplacement
import androidx.test.ext.junit.runners.AndroidJUnit4
import org.junit.FixMethodOrder
import org.junit.Test
import org.junit.runner.RunWith
import org.junit.runners.MethodSorters

/** US-AUTH-4 Scenarios 2, 3 and 5: a new process asks for the PIN before it shows anything. */
@RunsInSteps
@RunWith(AndroidJUnit4::class)
@FixMethodOrder(MethodSorters.NAME_ASCENDING)
class PinAfterRestartTest : PhoneTest() {
    @Test
    fun step1_aPin_isSet() {
        setUp("Maya")
        closeInvitation()
        tap(hasText("More"))
        tap(hasText("PIN authentication"))
        enterPinInto(field = 0, heading = "Choose a 6-digit PIN")
        enterPinInto(field = 1, heading = "Confirm your PIN")
        tap(hasText("Security question"))
        waitFor(hasSetTextAction())
        rule.onNode(hasSetTextAction()).performTextReplacement("Milo")
        tap(hasText("Enable PIN"))
        waitFor(hasText("Save PIN"))
        rule.onNode(hasText("Save PIN")).assertIsEnabled()
        tap(hasText("Save PIN"))
        waitFor(hasText("PIN is now active", substring = true))
    }

    @Test
    fun step2_afterARestart_onlyThePinOpensTheApp() {
        waitFor(hasText(LOCKED))
        rule.onNode(hasTestTag("home_list")).assertDoesNotExist()
        type("000000")
        waitFor(hasText("Incorrect PIN, try again"))
        rule.onNode(hasTestTag("home_list")).assertDoesNotExist()
        type(PIN)
        waitForHome()
        rule.onNode(hasText(LOCKED)).assertDoesNotExist()
    }

    private fun enterPinInto(
        field: Int,
        heading: String,
    ) {
        val fields = hasAnyChild(hasContentDescription("Show PIN")) and hasClickAction()
        waitFor(fields)
        rule.onAllNodes(fields)[field].performSemanticsAction(SemanticsActions.OnClick)
        waitFor(hasText(heading))
        type(PIN)
        waitFor(fields)
    }

    private companion object {
        const val PIN = "135790"
        const val LOCKED = "Enter your PIN"
    }
}
