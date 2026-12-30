package com.arduia.expense.ui.home

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import com.arduia.expense.domain.RecordType
import com.arduia.expense.feature.logging.LoggedExpenseHandoff
import com.arduia.expense.ui.design.ProToastKind
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

/** REQ-UI-5 R2–R4: what the saved toast names, and the kind of every Home outcome. */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [33])
class HomeToastsTest {
    private val context: Context = ApplicationProvider.getApplicationContext()

    private fun toast(
        raw: String,
        currency: String = "USD",
        type: RecordType = RecordType.EXPENSE,
        category: String = "food",
        isFirst: Boolean = false,
    ) = savedToast(
        context,
        LoggedExpenseHandoff(
            categoryId = category,
            note = "",
            rawAmount = raw,
            timeLabel = "",
            currencyCode = currency,
            type = type,
        ),
        mapOf("food" to "Food", "custom-1" to "Household care"),
        isFirst,
    )

    private fun saved(
        raw: String,
        currency: String = "USD",
        type: RecordType = RecordType.EXPENSE,
        category: String = "food",
    ) = toast(raw, currency, type, category).run { listOf(kind, text, amount, detail) }

    @Test
    fun c1_namesTheAmountAndTheCategory() = assertEquals(SAVED, saved("12.4"))

    @Test
    fun r4_incomeSaysIncome() = assertEquals("Income saved", saved("2400", type = RecordType.INCOME)[1])

    // REQ-HOME-6 C9, C16: the same toast with its own words and the green mark; later ones have neither.
    @Test
    fun theFirstSave_saysSo_andCelebrates() {
        val expense = toast("12.5", isFirst = true)
        assertEquals(
            listOf(ProToastKind.Done, "First expense saved", "$12.50", "Food"),
            expense.run { listOf(kind, text, amount, detail) },
        )
        assertEquals("First income saved", toast("900", type = RecordType.INCOME, isFirst = true).text)
        assertTrue(expense.celebrates)
        assertFalse(toast("12.5").celebrates)
    }

    @Test
    fun c2_theLargestAmount_isWhole() = assertEquals("$999,999,999.99", saved("999999999.99")[2])

    @Test
    fun r4_theAmountIsInItsOwnCurrency_asEntered() {
        assertEquals("€20", saved("20", currency = "EUR")[2])
        assertEquals("¥1,500", saved("1500", currency = "JPY")[2])
        assertEquals("$20", saved("20.")[2])
        assertEquals("$0.05", saved(".05")[2])
    }

    @Test
    fun r4_aCustomCategory_isNamed() = assertEquals("Household care", saved("5", category = "custom-1")[3])

    @Test
    fun c4_everyFailureIsAProblem_andADeletedEntryIsRemoved() {
        val kinds = HomeOutcome.entries.associateWith { it.toToast(context).kind }
        assertEquals(ProToastKind.Removed, kinds.getValue(HomeOutcome.DELETED))
        assertEquals(setOf(ProToastKind.Problem), kinds.filterKeys { it != HomeOutcome.DELETED }.values.toSet())
    }

    private companion object {
        val SAVED = listOf(ProToastKind.Done, "Expense saved", "$12.40", "Food")
    }
}
