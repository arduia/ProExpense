package com.arduia.expense.feature.notifications

sealed interface NotificationDecision {
    data class Show(
        val notification: PushNotification,
    ) : NotificationDecision

    data class Drop(
        val reason: DropReason,
    ) : NotificationDecision
}

enum class DropReason { Disabled, NotPermitted, Empty, Expired }

/** Whether a parsed push may be shown — opt-in and permission first (REQ-NOTIF-1, REQ-NOTIF-2 R11). */
object NotificationPolicy {
    fun decide(
        result: ParseResult,
        enabled: Boolean,
        permitted: Boolean,
    ): NotificationDecision =
        when {
            !enabled -> NotificationDecision.Drop(DropReason.Disabled)
            !permitted -> NotificationDecision.Drop(DropReason.NotPermitted)
            result is ParseResult.Parsed -> NotificationDecision.Show(result.notification)
            result is ParseResult.Rejected && result.reason == RejectReason.Expired ->
                NotificationDecision.Drop(DropReason.Expired)
            else -> NotificationDecision.Drop(DropReason.Empty)
        }
}
