package com.arduia.expense.feature.notifications

/** Display rules for an incoming push message — REQ-NOTIF-1 R7–R9. */
object IncomingMessagePolicy {
    const val MAX_TITLE_LENGTH = 100
    const val MAX_BODY_LENGTH = 500

    fun decide(
        message: IncomingMessage,
        enabled: Boolean,
        permitted: Boolean,
        fallbackTitle: String,
    ): NotificationDecision {
        val title = message.title?.trim().orEmpty()
        val body = message.body?.trim().orEmpty()
        return when {
            !enabled -> NotificationDecision.Drop(DropReason.Disabled)
            !permitted -> NotificationDecision.Drop(DropReason.NotPermitted)
            title.isEmpty() && body.isEmpty() -> NotificationDecision.Drop(DropReason.Empty)
            else ->
                NotificationDecision.Show(
                    title = title.ifEmpty { fallbackTitle }.take(MAX_TITLE_LENGTH),
                    body = body.take(MAX_BODY_LENGTH),
                )
        }
    }
}
