package com.arduia.expense.feature.notifications

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNotEquals
import kotlin.test.assertNull
import kotlin.test.assertTrue

/** REQ-NOTIF-2 R1–R8, cases C1–C9. */
class PushNotificationParserTest {
    private val now = 1_000_000L
    private val parser = PushNotificationParser(clock = { now })

    private fun parsed(payload: PushPayload): PushNotification {
        val result = parser.parse(payload, fallbackTitle = "Pro Expense")
        assertTrue(result is ParseResult.Parsed, "expected Parsed, got $result")
        return result.notification
    }

    @Test
    fun `C1 full data payload populates every field`() {
        val n =
            parsed(
                PushPayload(
                    messageId = "m1",
                    data =
                        mapOf(
                            "title" to " Budget ",
                            "body" to "80% used",
                            "category" to "budget",
                            "priority" to "low",
                            "destination" to "journal",
                            "expires_at" to "2000000",
                            "group" to "monthly",
                            "silent" to "TRUE",
                            "campaign" to "dec",
                        ),
                    sentAtMillis = 900_000L,
                    collapseKey = "budget-dec",
                ),
            )
        assertEquals(
            PushNotification(
                id = "m1",
                title = "Budget",
                body = "80% used",
                category = NotificationCategory.Budget,
                priority = NotificationPriority.Low,
                destination = NotificationDestination.Journal,
                sentAtMillis = 900_000L,
                expiresAtMillis = 2_000_000L,
                groupKey = "monthly",
                collapseKey = "budget-dec",
                silent = true,
                extras = mapOf("campaign" to "dec"),
            ),
            n,
        )
    }

    @Test
    fun `C2 notification payload only gets defaults`() {
        val n = parsed(PushPayload(messageId = "m2", notificationTitle = "Hi", notificationBody = "Body"))
        assertEquals("Hi", n.title)
        assertEquals("Body", n.body)
        assertEquals(NotificationCategory.General, n.category)
        assertEquals(NotificationPriority.Default, n.priority)
        assertEquals(NotificationDestination.Home, n.destination)
        assertNull(n.sentAtMillis)
        assertNull(n.groupKey)
        assertFalse(n.silent)
        assertTrue(n.extras.isEmpty())
    }

    @Test
    fun `notification payload wins over data title and body`() {
        val n = parsed(PushPayload(notificationTitle = "A", notificationBody = "B", data = mapOf("title" to "X", "body" to "Y")))
        assertEquals("A" to "B", n.title to n.body)
    }

    @Test
    fun `C3 category is case-insensitive and drives default priority`() {
        val n = parsed(PushPayload(data = mapOf("title" to "t", "category" to "REMINDER")))
        assertEquals(NotificationCategory.Reminder, n.category)
        assertEquals(NotificationPriority.High, n.priority)
    }

    @Test
    fun `update category defaults to low priority`() {
        assertEquals(NotificationPriority.Low, parsed(PushPayload(data = mapOf("title" to "t", "category" to "update"))).priority)
    }

    @Test
    fun `C4 unknown category and non-whitelisted destination fall back`() {
        val n = parsed(PushPayload(data = mapOf("title" to "t", "category" to "promo", "destination" to "https://x.example")))
        assertEquals(NotificationCategory.General, n.category)
        assertEquals(NotificationDestination.Home, n.destination)
    }

    @Test
    fun `unknown priority falls back to the category default`() {
        assertEquals(
            NotificationPriority.High,
            parsed(
                PushPayload(
                    data =
                        mapOf(
                            "title" to "t",
                            "category" to "budget",
                            "priority" to "urgent",
                        ),
                ),
            ).priority,
        )
    }

    @Test
    fun `C5 expired message is rejected`() {
        val result = parser.parse(PushPayload(data = mapOf("title" to "t", "expires_at" to "$now")), "Pro Expense")
        assertEquals(ParseResult.Rejected(RejectReason.Expired), result)
    }

    @Test
    fun `C6 malformed or non-positive expiry is ignored`() {
        assertNull(parsed(PushPayload(data = mapOf("title" to "t", "expires_at" to "abc"))).expiresAtMillis)
        assertNull(parsed(PushPayload(data = mapOf("title" to "t", "expires_at" to "-5"))).expiresAtMillis)
    }

    @Test
    fun `C7 extras are bounded and reserved keys excluded`() {
        val data = (1..12).associate { "k" + it.toString().padStart(2, '0') to "v" } + mapOf("title" to "t", "k01" to "x".repeat(300))
        val extras = parsed(PushPayload(data = data)).extras
        assertEquals(PushNotificationParser.MAX_EXTRAS, extras.size)
        assertEquals(PushNotificationParser.MAX_EXTRA_VALUE_LENGTH, extras.getValue("k01").length)
        assertFalse("title" in extras)
        assertEquals((1..10).map { "k" + it.toString().padStart(2, '0') }, extras.keys.toList())
    }

    @Test
    fun `extras with oversized keys are dropped`() {
        assertTrue(parsed(PushPayload(data = mapOf("title" to "t", "k".repeat(41) to "v"))).extras.isEmpty())
    }

    @Test
    fun `C8 same collapse key gives the same display id`() {
        val a = parsed(PushPayload(messageId = "m1", notificationTitle = "a", collapseKey = "c"))
        val b = parsed(PushPayload(messageId = "m2", notificationTitle = "b", collapseKey = "c"))
        val c = parsed(PushPayload(messageId = "m3", notificationTitle = "c"))
        assertEquals(a.displayId, b.displayId)
        assertNotEquals(a.displayId, c.displayId)
    }

    @Test
    fun `id falls back to collapse key then sent time and title`() {
        assertEquals("c", parsed(PushPayload(notificationTitle = "a", collapseKey = "c")).id)
        assertEquals("5:a", parsed(PushPayload(notificationTitle = "a", sentAtMillis = 5)).id)
    }

    @Test
    fun `C9 blank title and body is rejected`() {
        assertEquals(
            ParseResult.Rejected(RejectReason.Empty),
            parser.parse(PushPayload(notificationTitle = " ", data = mapOf("body" to "")), "x"),
        )
    }

    @Test
    fun `blank title falls back and fields are capped`() {
        val n = parsed(PushPayload(data = mapOf("title" to " ", "body" to "b".repeat(600), "group" to "g".repeat(80))))
        assertEquals("Pro Expense", n.title)
        assertEquals(PushNotificationParser.MAX_BODY_LENGTH, n.body.length)
        assertEquals(PushNotificationParser.MAX_GROUP_LENGTH, n.groupKey?.length)
        assertEquals(PushNotificationParser.MAX_TITLE_LENGTH, parsed(PushPayload(notificationTitle = "t".repeat(150))).title.length)
    }

    @Test
    fun `non-positive sent time is absent`() {
        assertNull(parsed(PushPayload(notificationTitle = "t", sentAtMillis = 0)).sentAtMillis)
    }
}
