package com.arduia.expense.feature.notifications

enum class NotificationToggleAction { Enable, Disable, RequestPermission, OpenSystemSettings }

/** The More → Notifications toggle rules (REQ-NOTIF-1 R4, R11, R12). */
object NotificationToggle {
    /** On only when it can actually deliver: a revoked permission shows as off. */
    fun shown(
        stored: Boolean,
        permitted: Boolean,
    ): Boolean = stored && permitted

    fun onToggle(
        on: Boolean,
        needsRuntimeRequest: Boolean,
        needsSystemSettings: Boolean,
    ): NotificationToggleAction =
        when {
            !on -> NotificationToggleAction.Disable
            needsRuntimeRequest -> NotificationToggleAction.RequestPermission
            needsSystemSettings -> NotificationToggleAction.OpenSystemSettings
            else -> NotificationToggleAction.Enable
        }

    /** After a settings detour the user's intent was "on", so it applies once notifications are allowed. */
    fun enableOnReturn(
        pendingEnable: Boolean,
        permitted: Boolean,
    ): Boolean = pendingEnable && permitted
}
