package com.arduia.expense.ui.logging

import com.arduia.expense.data.TaxSettings
import com.arduia.expense.domain.Amount
import com.arduia.expense.domain.IncludedTax
import com.arduia.expense.domain.TaxPercent
import com.arduia.expense.feature.logging.ui.preview.ExpenseEntryState

internal val taxOn = TaxSettings(enabled = true, usualPercent = TaxPercent(800))
internal val eightPercentTax = IncludedTax(Amount(400), TaxPercent(800))
internal val exactTax = IncludedTax(Amount(375))

internal val taxDefaultCategories =
    listOf(
        "food" to "Food",
        "transport" to "Transport",
        "shopping" to "Shopping",
        "bills" to "Bills",
        "health" to "Health",
        "salary" to "Salary",
    )
internal val taxCustomCategories = listOf("coffee" to "Coffee runs")

internal fun shoppingEntry(
    amount: String = "54",
    tax: IncludedTax? = null,
    category: String = "shopping",
    currency: String = "USD",
) = ExpenseEntryState(
    rawAmount = amount,
    selectedCategoryId = category,
    currencyCode = currency,
    homeCurrencyCode = currency,
    recordedAtEpochMillis = 1_779_280_200_000L,
    tax = tax,
)
