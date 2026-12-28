package com.arduia.expense.ui.reports

import android.content.Intent
import androidx.compose.ui.test.hasClickAction
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.isEnabled
import androidx.compose.ui.test.isSelected
import androidx.compose.ui.test.onLast
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import com.arduia.expense.domain.Amount
import com.arduia.expense.domain.CategoryId
import com.arduia.expense.domain.CurrencyCode
import com.arduia.expense.domain.FinanceRecord
import com.arduia.expense.domain.Money
import com.arduia.expense.domain.RecordId
import com.arduia.expense.domain.RecordType
import com.arduia.expense.feature.notifications.NotificationDestination
import com.arduia.expense.testing.ComposeUiTests
import com.arduia.expense.testing.WholeAppTest
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Test
import org.junit.experimental.categories.Category
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config

/** From More to Android's save window with the app's real modules (REQ-REP-2 C15, C23). */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [33], qualifiers = "w400dp-h1200dp")
@Category(ComposeUiTests::class)
class WholeAppReportTest : WholeAppTest() {
    private fun tap(text: String) {
        waitFor(text)
        rule.onAllNodes(hasText(text) and hasClickAction()).onLast().performClick()
        rule.waitForIdle()
    }

    private fun openWithLunch() {
        val lunch = Money(Amount(1_200), CurrencyCode("USD"))
        open {
            financeRecordRepository.upsert(
                FinanceRecord(
                    id = RecordId("lunch"),
                    money = lunch,
                    homeCurrencyMoney = lunch,
                    categoryId = CategoryId("food"),
                    type = RecordType.EXPENSE,
                    note = "Lunch",
                    recordedAtEpochMillis = System.currentTimeMillis(),
                ),
            )
        }
    }

    @Test
    fun aSpreadsheet_goesFromMoreToTheSaveWindow() {
        openWithLunch()
        waitForHome()
        tap("More")
        rule.onNodeWithText("Reports").performScrollTo()
        tap("Reports")
        // The loading overlay takes every tap until the month is there.
        rule.waitUntil(WAIT) {
            val ready = rule.onAllNodes(hasText("Download") and isEnabled()).fetchSemanticsNodes()
            val loading = rule.onAllNodes(hasText("Loading your report")).fetchSemanticsNodes()
            ready.isNotEmpty() && loading.isEmpty()
        }
        tap("Download")
        tap("CSV")
        tap("Save to phone")
        var asked: Intent? = null
        rule.waitUntil(WAIT) {
            asked = asked ?: shadowOf(rule.activity).nextStartedActivityForResult?.intent
            asked != null
        }
        assertEquals(Intent.ACTION_CREATE_DOCUMENT, asked?.action)
        assertEquals("text/csv", asked?.type)
    }

    // REQ-SYNC-3 C73: the report on screen follows a home currency from another phone.
    @Test
    fun anOpenReport_followsTheHomeCurrencyOfAnotherPhone() {
        openWithLunch()
        waitForHome()
        tap("More")
        rule.onNodeWithText("Reports").performScrollTo()
        tap("Reports")
        waitFor("This month")
        runBlocking { storage.currencySettingsRepository.setHomeCurrency(CurrencyCode("THB")) }
        rule.waitUntil(WAIT) {
            rule.onAllNodes(hasText("฿", substring = true)).fetchSemanticsNodes().isNotEmpty()
        }
    }

    // R14: over whatever was open, on the month that ended, and back leads home.
    @Test
    fun theMonthReadyReminder_opensLastMonth_evenOverAnOpenReport() {
        openWithLunch()
        waitForHome()
        tap("More")
        rule.onNodeWithText("Reports").performScrollTo()
        tap("Reports")
        waitFor("This month")
        pendingDestination = NotificationDestination.Reports
        rule.waitUntil(WAIT) {
            rule.onAllNodes(hasText("Last month") and isSelected()).fetchSemanticsNodes().isNotEmpty()
        }
        back()
        waitForHome()
    }

    private companion object {
        const val WAIT = 20_000L
    }
}
