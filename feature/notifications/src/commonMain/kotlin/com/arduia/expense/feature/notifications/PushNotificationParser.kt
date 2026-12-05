package com.arduia.expense.feature.notifications

sealed interface ParseResult {
    data class Parsed(
        val notification: PushNotification,
    ) : ParseResult

    data class Rejected(
        val reason: RejectReason,
    ) : ParseResult
}

enum class RejectReason { Empty, Expired }

/** Turns a raw [PushPayload] into a [PushNotification] — REQ-NOTIF-2 R1–R8. */
class PushNotificationParser(
    private val clock: () -> Long,
) {
    fun parse(
        payload: PushPayload,
        fallbackTitle: String,
    ): ParseResult {
        val data = payload.data
        val rawTitle = (payload.notificationTitle ?: data[KEY_TITLE]).cleaned()
        val body = (payload.notificationBody ?: data[KEY_BODY]).cleaned().take(MAX_BODY_LENGTH)
        val expiresAt = data[KEY_EXPIRES_AT]?.trim()?.toLongOrNull()?.takeIf { it > 0 }
        val rejection =
            when {
                rawTitle.isEmpty() && body.isEmpty() -> RejectReason.Empty
                expiresAt != null && expiresAt <= clock() -> RejectReason.Expired
                else -> null
            }
        return if (rejection != null) {
            ParseResult.Rejected(rejection)
        } else {
            val title = rawTitle.ifEmpty { fallbackTitle }.take(MAX_TITLE_LENGTH)
            ParseResult.Parsed(build(payload, title, body, expiresAt))
        }
    }

    private fun build(
        payload: PushPayload,
        title: String,
        body: String,
        expiresAt: Long?,
    ): PushNotification {
        val data = payload.data
        val sentAt = payload.sentAtMillis?.takeIf { it > 0 }
        val collapseKey = payload.collapseKey.cleaned().ifEmpty { null }
        val category = NotificationCategory.fromWire(data[KEY_CATEGORY])
        return PushNotification(
            id = payload.messageId.cleaned().ifEmpty { null } ?: collapseKey ?: "${sentAt ?: 0}:$title",
            title = title,
            body = body,
            category = category,
            priority = NotificationPriority.fromWire(data[KEY_PRIORITY]) ?: category.defaultPriority,
            destination = NotificationDestination.fromWire(data[KEY_DESTINATION]),
            sentAtMillis = sentAt,
            expiresAtMillis = expiresAt,
            groupKey = data[KEY_GROUP].cleaned().take(MAX_GROUP_LENGTH).ifEmpty { null },
            collapseKey = collapseKey,
            silent = data[KEY_SILENT]?.trim().equals("true", ignoreCase = true),
            extras = extrasFrom(data),
        )
    }

    private fun extrasFrom(data: Map<String, String>): Map<String, String> =
        data
            .filterKeys { it !in RESERVED_KEYS && it.isNotBlank() && it.length <= MAX_EXTRA_KEY_LENGTH }
            .entries
            .sortedBy { it.key }
            .take(MAX_EXTRAS)
            .associate { (key, value) -> key to value.take(MAX_EXTRA_VALUE_LENGTH) }

    private fun String?.cleaned(): String = this?.trim().orEmpty()

    companion object {
        const val MAX_TITLE_LENGTH = 100
        const val MAX_BODY_LENGTH = 500
        const val MAX_GROUP_LENGTH = 64
        const val MAX_EXTRAS = 10
        const val MAX_EXTRA_KEY_LENGTH = 40
        const val MAX_EXTRA_VALUE_LENGTH = 200

        const val KEY_TITLE = "title"
        const val KEY_BODY = "body"
        const val KEY_CATEGORY = "category"
        const val KEY_PRIORITY = "priority"
        const val KEY_DESTINATION = "destination"
        const val KEY_EXPIRES_AT = "expires_at"
        const val KEY_GROUP = "group"
        const val KEY_SILENT = "silent"

        val RESERVED_KEYS =
            setOf(
                KEY_TITLE,
                KEY_BODY,
                KEY_CATEGORY,
                KEY_PRIORITY,
                KEY_DESTINATION,
                KEY_EXPIRES_AT,
                KEY_GROUP,
                KEY_SILENT,
            )
    }
}
