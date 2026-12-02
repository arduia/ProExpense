package com.arduia.expense.feature.notifications

import kotlin.test.Test
import kotlin.test.assertEquals

/** REQ-NOTIF-2 R11 / REQ-NOTIF-1 R9, case C10. */
class NotificationPolicyTest {
    private val notification = PushNotification(id = "1", title = "t", body = "b")
    private val parsed = ParseResult.Parsed(notification)

    @Test
    fun `parsed notification is shown when enabled and permitted`() {
        assertEquals(NotificationDecision.Show(notification), NotificationPolicy.decide(parsed, enabled = true, permitted = true))
    }

    @Test
    fun `C10 dropped when disabled even if parsed`() {
        assertEquals(NotificationDecision.Drop(DropReason.Disabled), NotificationPolicy.decide(parsed, enabled = false, permitted = true))
    }

    @Test
    fun `C10 dropped without permission`() {
        assertEquals(
            NotificationDecision.Drop(DropReason.NotPermitted),
            NotificationPolicy.decide(parsed, enabled = true, permitted = false),
        )
    }

    @Test
    fun `rejections map to drop reasons`() {
        assertEquals(
            NotificationDecision.Drop(DropReason.Expired),
            NotificationPolicy.decide(ParseResult.Rejected(RejectReason.Expired), enabled = true, permitted = true),
        )
        assertEquals(
            NotificationDecision.Drop(DropReason.Empty),
            NotificationPolicy.decide(ParseResult.Rejected(RejectReason.Empty), enabled = true, permitted = true),
        )
    }
}
