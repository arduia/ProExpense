package com.arduia.expense.feature.notifications

/** Raw push as delivered by the transport (FCM on Android), before validation — REQ-NOTIF-2. */
data class PushPayload(
    val messageId: String? = null,
    val notificationTitle: String? = null,
    val notificationBody: String? = null,
    val data: Map<String, String> = emptyMap(),
    val sentAtMillis: Long? = null,
    val collapseKey: String? = null,
)

/** A validated notification; every field has a deterministic default (REQ-NOTIF-2 R1–R8). */
data class PushNotification(
    val id: String,
    val title: String,
    val body: String,
    val category: NotificationCategory = NotificationCategory.General,
    val priority: NotificationPriority = category.defaultPriority,
    val destination: NotificationDestination = NotificationDestination.Home,
    val sentAtMillis: Long? = null,
    val expiresAtMillis: Long? = null,
    val groupKey: String? = null,
    val collapseKey: String? = null,
    val silent: Boolean = false,
    val extras: Map<String, String> = emptyMap(),
) {
    /** Same collapse key → same id, so a newer message replaces the older one (R2). */
    val displayId: Int get() = (collapseKey ?: id).hashCode()
}

enum class NotificationPriority(
    val wire: String,
) {
    Low("low"),
    Default("default"),
    High("high"),
    ;

    companion object {
        fun fromWire(value: String?): NotificationPriority? {
            val key = value?.trim()
            return entries.firstOrNull { it.wire.equals(key, ignoreCase = true) }
        }
    }
}

enum class NotificationCategory(
    val wire: String,
    val channelId: String,
    val defaultPriority: NotificationPriority,
) {
    General("general", "general", NotificationPriority.Default),
    Reminder("reminder", "reminders", NotificationPriority.High),
    Budget("budget", "budget", NotificationPriority.High),
    Update("update", "updates", NotificationPriority.Low),
    ;

    companion object {
        fun fromWire(value: String?): NotificationCategory {
            val key = value?.trim()
            return entries.firstOrNull { it.wire.equals(key, ignoreCase = true) } ?: General
        }
    }
}

/** Whitelisted in-app targets; a push can never open an arbitrary URL (R5). */
enum class NotificationDestination(
    val wire: String,
) {
    Home("home"),
    Journal("journal"),
    Budget("budget"),
    More("more"),
    Notifications("notifications"),
    Reports("reports"),
    ;

    companion object {
        fun fromWireOrNull(value: String?): NotificationDestination? {
            val key = value?.trim()
            return entries.firstOrNull { it.wire.equals(key, ignoreCase = true) }
        }

        fun fromWire(value: String?): NotificationDestination = fromWireOrNull(value) ?: Home
    }
}
