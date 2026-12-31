package com.arduia.expense

import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.onNodeWithText
import androidx.test.ext.junit.runners.AndroidJUnit4
import org.junit.FixMethodOrder
import org.junit.Test
import org.junit.runner.RunWith
import org.junit.runners.MethodSorters

/** US-ONB-5 Scenario 2: the setup is asked for once. */
@RunsInSteps
@RunWith(AndroidJUnit4::class)
@FixMethodOrder(MethodSorters.NAME_ASCENDING)
class SetupAfterRestartTest : PhoneTest() {
    @Test
    fun step1_aNewPhone_isSetUp() = setUp("Maya")

    @Test
    fun step2_afterARestart_homeOpensWithTheName() {
        waitForHome()
        waitFor(hasText("Maya", substring = true))
        rule.onNodeWithText("Get started").assertDoesNotExist()
    }
}
