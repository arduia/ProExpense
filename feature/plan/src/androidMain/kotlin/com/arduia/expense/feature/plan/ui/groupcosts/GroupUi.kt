package com.arduia.expense.feature.plan.ui.groupcosts

data class GroupPersonUi(
    val key: String,
    val name: String,
    val isMe: Boolean = false,
    val holdsFund: Boolean = false,
    val inUse: Boolean = false,
    val putInLabel: String? = null,
)

/** The people of a Group cost and what its plan page's sheets and dialogs need to know. */
data class GroupDetailUi(
    val people: List<GroupPersonUi>,
    val paidFromFundIds: Set<String> = emptySet(),
    val fundLeftCents: Long = 0L,
    val closeWarning: Boolean = false,
)
