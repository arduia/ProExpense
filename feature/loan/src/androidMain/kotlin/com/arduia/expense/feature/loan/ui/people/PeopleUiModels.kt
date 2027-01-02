package com.arduia.expense.feature.loan.ui.people

import androidx.compose.runtime.Immutable
import com.arduia.expense.feature.loan.FriendFilter

/** Neutral: nothing to pay either way, so not in the colour of money owed. */
enum class PersonTone { OwesYou, YouOwe, Neutral }

@Immutable
data class PersonRowUi(
    val key: String,
    val currencyCode: String,
    val name: String,
    val subtitle: String,
    val subtitleWarn: Boolean,
    val amountText: String,
    val tone: PersonTone,
    val friendId: String? = null,
    val initial: String = "",
    val avatarIndex: Int? = null,
    val hasPhoto: Boolean = false,
    val lateBadge: String? = null,
)

/** Somebody who is only on one bill, in the group under the friends and on the From splits page. */
@Immutable
data class FromSplitRowUi(
    val shareId: String,
    val splitId: String,
    val name: String,
    val initial: String,
    val billTitle: String,
    val amountText: String,
    /** "owes you $30" on the page, where the amount has no colour of its own. */
    val owesText: String,
    val tone: PersonTone,
    val isFriend: Boolean = false,
)

@Immutable
data class FromSplitBillUi(
    val splitId: String,
    /** "Dinner at Nobu · Dec 30" */
    val label: String,
    val rows: List<FromSplitRowUi>,
)

@Immutable
data class PeopleUiState(
    val isLoading: Boolean = false,
    val filter: FriendFilter = FriendFilter.ALL,
    /** Whether there is a friend or an open share from a split, under any filter. */
    val hasFriends: Boolean = false,
    val showTotals: Boolean = false,
    val owedToYouLabel: String = "",
    val youOweLabel: String = "",
    val rows: List<PersonRowUi> = emptyList(),
    /** At most three; the page behind "See all" has the rest. */
    val fromSplits: List<FromSplitRowUi> = emptyList(),
    /** How many people the search found, and how many the filter holds, in both lists. */
    val found: Int = rows.size + fromSplits.size,
    val totalInFilter: Int = 0,
    val query: String = "",
    val showSearch: Boolean = false,
    val pendingPair: Pair<String, String>? = null,
    val highlightKey: String? = null,
    /** False while one is being added, so a second tap cannot add another. */
    val canAdd: Boolean = true,
) {
    val isEmpty: Boolean get() = rows.isEmpty() && fromSplits.isEmpty()
}

@Immutable
data class PeopleActions(
    val onFilter: (FriendFilter) -> Unit = {},
    val onQueryChange: (String) -> Unit = {},
    val onPersonClick: (PersonRowUi) -> Unit = {},
    val onSplitBill: () -> Unit = {},
    val onRecordLoan: () -> Unit = {},
    val onReviewPair: () -> Unit = {},
    val onBack: () -> Unit = {},
    val onAddFriend: () -> Unit = {},
    val onCode: () -> Unit = {},
    val onOpenBill: (splitId: String) -> Unit = {},
    val onAddFromSplit: (FromSplitRowUi) -> Unit = {},
    val onSeeAllFromSplits: () -> Unit = {},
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
