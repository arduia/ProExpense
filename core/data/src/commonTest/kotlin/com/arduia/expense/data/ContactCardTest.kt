package com.arduia.expense.data

import kotlin.test.Test
import kotlin.test.assertContentEquals
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertIs
import kotlin.test.assertNull
import kotlin.test.assertTrue

// Nothing that is not exactly a card may come through: it is read from strangers' phones (R23, R34).
class ContactCardTest {
    private val keys = PublicKeys(ByteArray(33) { it.toByte() }, ByteArray(33) { (it + 100).toByte() })
    private val signature = ByteArray(ContactCardFormat.SIGNATURE_BYTES) { 7 }

    private fun card(
        name: String = "Ken",
        kind: CardKind = CardKind.CODE,
    ) = ContactCard(
        kind = kind,
        profile = CardProfile(name, avatarIndex = 3, isSignedIn = true, email = "ken@example.com"),
        madeAtEpochMillis = 1_796_500_000_123L,
        keys = keys,
        knows = ByteArray(8) { 9 },
        formerKeys = listOf(FormerKey(ByteArray(66) { 1 }, ByteArray(64) { 2 })),
    )

    private fun bytesOf(card: ContactCard) = ContactCardFormat.render(card) + signature

    private fun opened(card: ContactCard) = assertIs<OpenedCard.Card>(ContactCardFormat.open(bytesOf(card)))

    @Test
    fun aCardComesBackAsItWas() {
        val sent = card()
        val read = opened(sent)
        assertEquals(sent.profile, read.card.profile)
        assertEquals(sent.kind, read.card.kind)
        assertEquals(sent.madeAtEpochMillis, read.card.madeAtEpochMillis)
        assertEquals(keys, read.card.keys)
        assertContentEquals(sent.knows, read.card.knows)
        assertContentEquals(
            ByteArray(64) { 2 },
            read.card.formerKeys
                .single()
                .proof,
        )
        assertContentEquals(ContactCardFormat.render(sent), read.sealed)
        assertContentEquals(signature, read.signature)
    }

    @Test
    fun aCardWithOnlyANameIsFine() {
        val read = opened(ContactCard(CardKind.FILE, CardProfile("မေ"), 1, keys))
        assertEquals(CardProfile("မေ"), read.card.profile)
        assertNull(read.card.knows)
    }

    @Test
    fun anythingElseIsRefused() {
        val good = bytesOf(card())
        val broken =
            listOf(
                ByteArray(0),
                "https://example.com".encodeToByteArray(),
                good + 0,
                good.copyOf(good.size - 1),
                good.copyOf().also { it[4] = 64 },
                good.copyOf().also { it[5] = 99 },
                ByteArray(ContactCardFormat.MAX_BYTES + 1),
            )
        broken.forEach { assertEquals(OpenedCard.Unusable, ContactCardFormat.open(it)) }
        (3 until good.size).forEach { ContactCardFormat.open(good.copyOf(it)) }
    }

    @Test
    fun aNewerVersionIsToldApart() {
        assertEquals(OpenedCard.Newer, ContactCardFormat.open(bytesOf(card()).also { it[2] = 2 }))
        assertEquals(OpenedCard.Newer, ContactCardFormat.open(bytesOf(card()).also { it[3] = 5 }))
        assertEquals(OpenedCard.Unusable, ContactCardFormat.open(bytesOf(card()).also { it[2] = 0 }))
    }

    @Test
    fun namesThatHideSomethingAreRefused() {
        listOf("Ken\u202Enimda", "Ken\n", "Ken\u0000", "K\u200Ben", " Ken", "", "K".repeat(31)).forEach {
            assertFalse(CardNames.isUsable(it), it)
        }
        listOf("Ken", "K".repeat(30), "ကျော်စွာ", "สมชาย", "👨\u200D👩\u200D👧").forEach { assertTrue(CardNames.isUsable(it), it) }
        assertEquals("Ken", opened(card(" Ken\u202E\n")).card.profile.name)
    }

    @Test
    fun theTextOfACodeIsReadBackExactly() {
        (0..40).forEach { size ->
            val bytes = ByteArray(size) { (it * 37).toByte() }
            assertContentEquals(bytes, CardText.decode(CardText.encode(bytes)))
        }
        listOf("https://example.com", "abc", "A", "AB=").forEach { assertNull(CardText.decode(it), it) }
    }
}
