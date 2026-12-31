package com.arduia.expense

import android.app.Activity
import android.app.Instrumentation.ActivityResult
import android.content.Intent
import android.net.Uri
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.hasText
import androidx.test.espresso.intent.Intents
import androidx.test.espresso.intent.Intents.intending
import androidx.test.espresso.intent.matcher.IntentMatchers.hasAction
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.arduia.expense.data.FinanceRecordRepository
import com.arduia.expense.data.Result
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Before
import org.junit.FixMethodOrder
import org.junit.Test
import org.junit.runner.RunWith
import org.junit.runners.MethodSorters
import org.koin.core.context.GlobalContext
import java.io.File

/** US-IE-1 Scenario 2 and US-IE-2 Scenario 2: a backup file brings a deleted record back, for good. */
@RunsInSteps
@RunWith(AndroidJUnit4::class)
@FixMethodOrder(MethodSorters.NAME_ASCENDING)
class BackupAfterRestartTest : PhoneTest() {
    private val file by lazy { File(rule.activity.filesDir, "chosen-by-the-user.zip") }

    /** Android's own windows belong to another app, so they answer with [file] at once. */
    @Before
    fun answerForAndroidsWindows() {
        Intents.init()
        val chosen = ActivityResult(Activity.RESULT_OK, Intent().setData(Uri.fromFile(file)))
        intending(hasAction(Intent.ACTION_CREATE_DOCUMENT)).respondWith(chosen)
        intending(hasAction(Intent.ACTION_OPEN_DOCUMENT)).respondWith(chosen)
    }

    @After
    fun releaseAndroidsWindows() = Intents.release()

    @Test
    fun step1_anExpense_isBackedUpToAFile() {
        setUp("Maya")
        saveFirstExpense("12.5")
        openBackup()
        tap(hasTestTag("back-up"))
        tap(hasText("Choose where to save"))
        waitFor(hasText("Your backup is saved"))
    }

    @Test
    fun step2_afterARestart_theFileBringsTheDeletedExpenseBack() {
        waitForHome()
        deleteRecords()
        assertEquals(emptyList<Long>(), amountsInCents())
        openBackup()
        tap(hasText("Restore"))
        tap(hasTestTag("restore-file"))
        tap(hasTestTag("restore-start"))
        waitFor(hasText("1 record is back"))
        assertEquals(listOf(1_250L), amountsInCents())
    }

    @Test
    fun step3_afterAnotherRestart_theExpenseIsStillThere() {
        waitForHome()
        assertEquals(listOf(1_250L), amountsInCents())
    }

    private fun openBackup() {
        tap(hasText("More"))
        tap(hasText("Backup"))
    }

    private val records get() = GlobalContext.get().get<FinanceRecordRepository>()

    private fun all() = runBlocking { (records.getAll() as Result.Success).data }

    private fun amountsInCents() = all().map { it.homeCurrencyMoney.amount.valueInCents }

    private fun deleteRecords() = all().forEach { runBlocking { records.delete(it.id) } }
}
