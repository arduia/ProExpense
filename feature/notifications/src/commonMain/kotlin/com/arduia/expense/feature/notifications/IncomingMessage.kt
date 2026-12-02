package com.arduia.expense.feature.notifications

/** A push message as received, before any display rule is applied (REQ-NOTIF-1 R7). */
data class IncomingMessage(
    val title: String?,
    val body: String?,
)

sealed interface NotificationDecision {
    data class Show(
        val title: String,
        val body: String,
    ) : NotificationDecision

    data class Drop(
        val reason: DropReason,
    ) : NotificationDecision
}

enum class DropReason { Disabled, NotPermitted, Empty }
