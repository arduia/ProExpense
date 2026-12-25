package com.arduia.expense.feature.loan.ui.people

import androidx.compose.runtime.Immutable

@Immutable
data class PersonRowUi(
    val key: String,
    val currencyCode: String,
    val name: String,
    val subtitle: String,
    val subtitleWarn: Boolean,
    val amountText: String,
    val owedToYou: Boolean,
    val friendId: String? = null,
    val initial: String = "",
    val avatarIndex: Int? = null,
    val hasPhoto: Boolean = false,
    val noRecords: Boolean = false,
)

@Immutable
data class PeopleUiState(
    val isLoading: Boolean = false,
    val openTab: Boolean = true,
    val owedToYouLabel: String = "",
    val youOweLabel: String = "",
    val rows: List<PersonRowUi> = emptyList(),
    val totalInTab: Int = 0,
    val query: String = "",
    val showSearch: Boolean = false,
    val pendingPair: Pair<String, String>? = null,
    val highlightKey: String? = null,
    val lateLoan: LateLoanUi? = null,
)

@Immutable
data class PersonItemUi(
    val title: String,
    val meta: String,
    val amountText: String,
    val owedToYou: Boolean,
    val isLoan: Boolean,
)

@Immutable
data class PersonDetailUi(
    val name: String,
    val friendId: String? = null,
    val initial: String = "",
    val avatarIndex: Int? = null,
    val hasPhoto: Boolean = false,
    val phone: String? = null,
    val email: String? = null,
    val note: String? = null,
    val netLabel: String,
    val netCaption: String,
    val owedToYou: Boolean,
    val isEven: Boolean,
    val openItems: List<PersonItemUi>,
    val settledItems: List<PersonItemUi>,
)

enum class SettleProblem { None, TooMuch, NotPositive, InFuture }

@Immutable
data class SettleUi(
    val personName: String,
    val openLabel: String,
    val amountRaw: String,
    val problem: SettleProblem = SettleProblem.None,
    val maxLabel: String = "",
    val partRemainingLabel: String? = null,
    val paidOnLabel: String = "",
) {
    val canRecord: Boolean get() = amountRaw.isNotBlank() && problem == SettleProblem.None
}

/** One plan on a friend's page. */
data class PersonPlanUi(
    val planId: String,
    val name: String,
    val glyph: com.arduia.expense.ui.design.ProIconGlyph,
    val caption: String,
    // Not listed, but still a reason the info stays.
    val archived: Boolean = false,
)
