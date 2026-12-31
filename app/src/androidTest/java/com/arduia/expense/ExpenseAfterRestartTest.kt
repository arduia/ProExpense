package com.arduia.expense

import androidx.compose.ui.test.hasText
import androidx.test.ext.junit.runners.AndroidJUnit4
import org.junit.FixMethodOrder
import org.junit.Test
import org.junit.runner.RunWith
import org.junit.runners.MethodSorters

/** US-LOG-1 Scenario 3: a saved entry outlives the app. */
@RunsInSteps
@RunWith(AndroidJUnit4::class)
@FixMethodOrder(MethodSorters.NAME_ASCENDING)
class ExpenseAfterRestartTest : PhoneTest() {
    @Test
    fun step1_anExpense_isSaved() {
        setUp("Maya")
        saveFirstExpense("12.5")
    }

    @Test
    fun step2_afterARestart_theJournalHasIt() {
        waitForHome()
        tap(hasText("Journal"))
        waitFor(hasText("Food"))
        waitFor(hasText("12.50", substring = true))
    }
}
