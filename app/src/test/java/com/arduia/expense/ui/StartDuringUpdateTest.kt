package com.arduia.expense.ui

import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.onAllNodesWithTag
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.waitUntilAtLeastOneExists
import app.cash.sqldelight.driver.android.AndroidSqliteDriver
import com.arduia.expense.domain.Amount
import com.arduia.expense.domain.CategoryId
import com.arduia.expense.domain.CurrencyCode
import com.arduia.expense.domain.FinanceRecord
import com.arduia.expense.domain.Money
import com.arduia.expense.domain.RecordId
import com.arduia.expense.domain.RecordType
import com.arduia.expense.feature.auth.PinAuthRepositoryImpl
import com.arduia.expense.feature.logging.ui.ExpenseDraftPrefs
import com.arduia.expense.storage.AndroidPlatformKeyValueStore
import com.arduia.expense.storage.BackgroundStorage
import com.arduia.expense.storage.ProExpenseCallback
import com.arduia.expense.storage.ProExpenseStorage
import com.arduia.expense.storage.db.ProExpenseDatabase
import com.arduia.expense.storage.repository.AppMetaSnapshot
import com.arduia.expense.testing.ComposeUiTests
import com.arduia.expense.testing.WAIT_MILLIS
import com.arduia.expense.testing.WholeAppTest
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test
import org.junit.experimental.categories.Category
import org.junit.runner.RunWith
import org.koin.dsl.module
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import java.util.concurrent.CountDownLatch

// REQ-SYNC-3 R35, C49 — the app opens while the database is updated; only the lists say that they are loading.
@OptIn(ExperimentalTestApi::class)
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [33], qualifiers = "w427dp-h952dp")
@Category(ComposeUiTests::class)
class StartDuringUpdateTest : WholeAppTest() {
    private val updated = CountDownLatch(1)

    private fun openDuringUpdate(settings: AppMetaSnapshot) {
        val prefs = context.getSharedPreferences("during_update", 0)
        val background =
            BackgroundStorage(AndroidPlatformKeyValueStore(prefs), {}) { onUpdate ->
                onUpdate(settings)
                updated.await()
                AndroidSqliteDriver(ProExpenseDatabase.Schema, context, name = null, callback = ProExpenseCallback())
                    .also { seed(ProExpenseStorage.create(it, AndroidPlatformKeyValueStore(prefs)), settings) }
            }
        background.opener.start()
        open(overrides = module { single { background.storage } })
    }

    private fun seed(
        storage: ProExpenseStorage,
        settings: AppMetaSnapshot,
    ) = runBlocking {
        val money = Money(checkNotNull(Amount.parseOrNull("4.50")), CurrencyCode("USD"))
        storage.seedDefaultCategories()
        storage.appMetaStore.update { settings }
        storage.financeRecordRepository.upsert(
            FinanceRecord(
                id = RecordId("r1"),
                money = money,
                homeCurrencyMoney = money,
                type = RecordType.EXPENSE,
                categoryId = CategoryId("food"),
                note = "Noodles",
                recordedAtEpochMillis = System.currentTimeMillis(),
            ),
        )
    }

    private fun waitForTag(tag: String) {
        rule.waitUntil(WAIT_MILLIS) { rule.onAllNodesWithTag(tag).fetchSemanticsNodes().isNotEmpty() }
    }

    private fun assertNothingSaysEmpty() {
        listOf("Nothing today", "Log your first expense", "No expenses yet").forEach {
            rule.onAllNodesWithText(it, substring = true).assertCountEquals(0)
        }
    }

    private fun type(pin: String) = pin.forEach { rule.onNodeWithText(it.toString()).performClick() }

    private fun countOfWrongPins(): String {
        val prefs = context.getSharedPreferences("during_update", 0)
        return prefs.getString("lock_during_update", null).orEmpty()
    }

    @After
    fun finish() = updated.countDown()

    @Test
    fun homeAndJournalOpenAndLoad_thenShowTheRecords() {
        openDuringUpdate(AppMetaSnapshot.DEFAULT.copy(onboardingCompleted = true, displayName = "Siti"))
        waitForHome()
        rule.onNodeWithTag("home_section_loading").assertIsDisplayed()
        assertNothingSaysEmpty()
        rule.onNodeWithText("Journal").performClick()
        waitForTag("journal_loading")
        assertNothingSaysEmpty()
        updated.countDown()
        rule.waitUntilAtLeastOneExists(hasText("Noodles"), WAIT_MILLIS)
        rule.onAllNodesWithTag("journal_loading").assertCountEquals(0)
        rule.onNodeWithText("Home").performClick()
        rule.waitUntilAtLeastOneExists(hasText("Noodles"), WAIT_MILLIS)
        rule.onAllNodesWithTag("home_section_loading").assertCountEquals(0)
    }

    @Test
    fun aPinLocksTheAppDuringTheUpdate() {
        runBlocking { PinAuthRepositoryImpl(storage.appMetaStore).setPin("123456") }
        val hash = runBlocking { storage.appMetaStore.read().pinHash }
        openDuringUpdate(AppMetaSnapshot.DEFAULT.copy(onboardingCompleted = true, pinHash = hash))
        rule.waitUntil(WAIT_MILLIS) {
            rule.onAllNodesWithTag("home_list").assertCountEquals(0)
            rule.onAllNodesWithText("4").fetchSemanticsNodes().isNotEmpty()
        }
        type("000000")
        rule.waitUntil(WAIT_MILLIS) { countOfWrongPins().startsWith("1,") }
        // The attempt is stored before the old digits are cleared; typing in between loses digits.
        rule.waitUntilAtLeastOneExists(hasText("Incorrect PIN, try again"), WAIT_MILLIS)
        rule.onAllNodesWithTag("home_list").assertCountEquals(0)
        type("123456")
        waitForHome()
        rule.onNodeWithTag("home_section_loading").assertIsDisplayed()
    }

    @Test
    fun anExpenseSavedDuringTheUpdateShowsThatItIsBeingSaved_andIsThereAfterwards() {
        openDuringUpdate(AppMetaSnapshot.DEFAULT.copy(onboardingCompleted = true))
        waitForHome()
        rule.onNodeWithText("Add").performClick()
        rule.waitUntilAtLeastOneExists(hasText("Save"), WAIT_MILLIS)
        rule.onNodeWithText("7").performClick()
        rule.onNodeWithText("Save").performClick()
        rule.waitUntil(WAIT_MILLIS) { rule.onAllNodesWithText("Save").fetchSemanticsNodes().isEmpty() }
        rule.onNodeWithText("7").assertIsDisplayed()
        assertEquals("7", ExpenseDraftPrefs.load(context)?.rawAmount)
        updated.countDown()
        waitForHome()
        assertNull(ExpenseDraftPrefs.load(context))
        rule.waitUntilAtLeastOneExists(hasText("7", substring = true), WAIT_MILLIS)
        rule.waitUntilAtLeastOneExists(hasText("Noodles"), WAIT_MILLIS)
    }
}
