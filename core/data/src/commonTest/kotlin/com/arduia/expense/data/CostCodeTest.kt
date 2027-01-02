package com.arduia.expense.data

import kotlin.test.Test
import kotlin.test.assertContentEquals
import kotlin.test.assertEquals
import kotlin.test.assertIs

/** REQ-PRD-6 R4, R5: a shared cost as a code. */
class CostCodeTest {
    private val keys = PublicKeys(ByteArray(33) { it.toByte() }, ByteArray(33) { (it + 100).toByte() })
    private val body = CostCodeFormat.renderCopy(CostSender("Ken", 3, keys), 1_798_900_000_000, byteArrayOf(1, 2, 3))
    private val good = body + ByteArray(ContactCardFormat.SIGNATURE_BYTES) { 7 }

    @Test
    fun aCopyComesBackAsItWas() {
        val copy = assertIs<OpenedCostCode.Copy>(CostCodeFormat.open(good))
        assertEquals("Ken" to 3, copy.sender.name to copy.sender.avatarIndex)
        assertEquals(keys, copy.sender.keys)
        assertEquals(1_798_900_000_000, copy.madeAtEpochMillis)
        assertContentEquals(byteArrayOf(1, 2, 3), copy.content)
        assertContentEquals(body, copy.sealed)
    }

    @Test
    fun aFriendsCodeIsToldApartAndAnUnknownKindIsNewer() {
        val card = ContactCardFormat.render(ContactCard(CardKind.CODE, CardProfile("Ken"), 1, keys)) + ByteArray(64)
        assertEquals(OpenedCostCode.Other, CostCodeFormat.open(card))
        assertEquals(OpenedCard.Newer, ContactCardFormat.open(good))
        assertEquals(OpenedCostCode.Newer, CostCodeFormat.open(good.copyOf().also { it[3] = 9 }))
        assertEquals(OpenedCostCode.Other, CostCodeFormat.open("https://example.com".encodeToByteArray()))
    }

    @Test
    fun aBrokenCodeIsRefused() {
        (5 until good.size).forEach { assertEquals(OpenedCostCode.Unusable, CostCodeFormat.open(good.copyOf(it))) }
        assertEquals(OpenedCostCode.Unusable, CostCodeFormat.open(good + 0))
    }
}
