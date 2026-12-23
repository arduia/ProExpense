package com.arduia.expense.feature.logging

import com.arduia.expense.domain.RecordType

data class LoggedExpenseHandoff(
    val categoryId: String,
    val note: String,
    val rawAmount: String,
    val timeLabel: String,
    val linkedTagLabel: String? = null,
    val currencyCode: String,
    val type: RecordType,
)
