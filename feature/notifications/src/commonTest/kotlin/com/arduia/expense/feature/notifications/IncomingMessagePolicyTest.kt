package com.arduia.expense.feature.notifications

import kotlin.test.Test
import kotlin.test.assertEquals

/** REQ-NOTIF-1 R7–R9, cases C1–C6. */
class IncomingMessagePolicyTest {
    private fun decide(
        title: String?,
        body: String?,
        enabled: Boolean = true,
        permitted: Boolean = true,
    ) = IncomingMessagePolicy.decide(IncomingMessage(title, body), enabled, permitted, fallbackTitle = "Pro Expense")

    @Test
    fun `C1 enabled and permitted message is shown with its title and body`() {
        assertEquals(NotificationDecision.Show("Hi", "Body"), decide(" Hi ", "Body\n"))
    }

    @Test
    fun `C2 message is dropped while the setting is off`() {
        assertEquals(NotificationDecision.Drop(DropReason.Disabled), decide("Hi", "Body", enabled = false))
    }

    @Test
    fun `C3 message is dropped without notification permission`() {
        assertEquals(NotificationDecision.Drop(DropReason.NotPermitted), decide("Hi", "Body", permitted = false))
    }

    @Test
    fun `C4 blank title falls back to the app name`() {
        assertEquals(NotificationDecision.Show("Pro Expense", "Body"), decide("  ", "Body"))
    }

    @Test
    fun `C5 message with blank title and body is dropped`() {
        assertEquals(NotificationDecision.Drop(DropReason.Empty), decide(null, " "))
    }

    @Test
    fun `C6 title and body are capped`() {
        val shown = decide("t".repeat(150), "b".repeat(600)) as NotificationDecision.Show
        assertEquals(IncomingMessagePolicy.MAX_TITLE_LENGTH, shown.title.length)
        assertEquals(IncomingMessagePolicy.MAX_BODY_LENGTH, shown.body.length)
    }

    @Test
    fun `title only message is shown with an empty body`() {
        assertEquals(NotificationDecision.Show("Hi", ""), decide("Hi", null))
    }
}
