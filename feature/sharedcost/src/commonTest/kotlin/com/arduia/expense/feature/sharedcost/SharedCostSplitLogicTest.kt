package com.arduia.expense.feature.sharedcost

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class SharedCostSplitLogicTest {
    // Rule: equal mode divides the total in integer cents across participants.
    @Test
    fun equalShareCents_dividesTotal() {
        assertEquals(3000L, SharedCostSplitLogic.equalShareCents("90", 3))
        assertEquals(2500L, SharedCostSplitLogic.equalShareCents("100.02", 4))
    }

    // US-SHC-1 Scenario 4: the first person ("You") takes the whole remainder; shares sum to the total.
    @Test
    fun shareCents_firstPersonTakesTheRemainder() {
        assertEquals(134L, SharedCostSplitLogic.shareCents("4", 3, 0))
        assertEquals(133L, SharedCostSplitLogic.shareCents("4", 3, 1))
        assertEquals(133L, SharedCostSplitLogic.shareCents("4", 3, 2))
        val sum = (0 until 4).sumOf { SharedCostSplitLogic.shareCents("100.02", 4, it) }
        assertEquals(10002L, sum)
    }

    // US-SHC-1 Scenario 4: the summary rows show You with the remainder and the rest rounded down.
    @Test
    fun buildParticipants_equalMode_showsYouWithTheRemainder() {
        val rows =
            SharedCostSplitLogic.buildParticipants("4", 3, SharedSplitMode.Equal, emptyList(), emptyList())
        assertEquals(listOf("$1.34", "$1.33", "$1.33"), rows.map { it.second })
    }

    // Rule: the people stepper's even re-split seeds Custom shares with the same remainder rule.
    @Test
    fun evenShareRaws_firstPersonCarriesTheRemainder() {
        assertEquals(listOf("1.34", "1.33", "1.33"), SharedCostSplitLogic.evenShareRaws(3, "4"))
    }

    // Failure mode: zero or negative people count must not divide by zero.
    @Test
    fun equalShareCents_zeroPeople_returnsZero() {
        assertEquals(0L, SharedCostSplitLogic.equalShareCents("90", 0))
    }

    // Rule: cents render as symbol + whole + 2-digit-padded fraction, but a zero fraction is
    // dropped entirely (no forced ".00").
    @Test
    fun formatCents_padsFractionOrDropsWhenZero() {
        assertEquals("$30", SharedCostSplitLogic.formatCents(3000))
        assertEquals("€7.05", SharedCostSplitLogic.formatCents(705, "€"))
    }

    // Rule: a raw share/total with a partial decimal ("2.4") still renders fully padded ("$2.40"),
    // not echoed as typed — only genuinely live-typing fields echo raw digits.
    @Test
    fun formatShareRaw_padsPartialDecimal() {
        assertEquals("$2.40", SharedCostSplitLogic.formatShareRaw("2.4"))
    }

    // Rule: save is gated on a positive total.
    @Test
    fun canSave_requiresPositiveTotal() {
        assertTrue(SharedCostSplitLogic.canSave("12.50"))
        assertFalse(SharedCostSplitLogic.canSave("0"))
        assertFalse(SharedCostSplitLogic.canSave(""))
    }

    // Rule: the %1$d template substitutes the 1-based participant index (KMP-safe, no String.format).
    @Test
    fun defaultParticipantName_substitutesTemplateIndex() {
        assertEquals("Person 3", SharedCostSplitLogic.defaultParticipantName(3))
        assertEquals("Personne 2", SharedCostSplitLogic.defaultParticipantName(2, "Personne %1\$d"))
    }

    // Rule: syncNames keeps existing entries and fills the tail with defaults on resize.
    @Test
    fun syncNames_preservesExistingAndFillsDefaults() {
        val synced = SharedCostSplitLogic.syncNames(listOf("Aiko", "Ben"), 4)
        assertEquals(listOf("Aiko", "Ben", "Person 3", "Person 4"), synced)
    }

    // Rule (US-SHC-1): blank names fall back to their "Person N" default at save time.
    @Test
    fun resolveNames_blankFallsBackToDefault() {
        val resolved = SharedCostSplitLogic.resolveNames(listOf("Aiko", "  ", "Cara"), 3)
        assertEquals(listOf("Aiko", "Person 2", "Cara"), resolved)
    }

    // Rule: custom-share sync seeds missing entries with the equal share.
    @Test
    fun syncCustomShares_seedsWithEqualShare() {
        val shares = SharedCostSplitLogic.syncCustomShares(emptyList(), 2, "90")
        assertEquals(listOf("45", "45"), shares)
    }

    // Success path: equal mode labels every participant with the same formatted share.
    @Test
    fun buildParticipants_equalMode() {
        val participants =
            SharedCostSplitLogic.buildParticipants(
                rawTotal = "90",
                peopleCount = 3,
                mode = SharedSplitMode.Equal,
                names = listOf("Aiko", "Ben", "Cara"),
                customShareRaws = emptyList(),
            )
        assertEquals(
            listOf("Aiko" to "$30", "Ben" to "$30", "Cara" to "$30"),
            participants,
        )
    }

    // Rule: custom-share sum reports whether the split matches the total (never rebalanced).
    @Test
    fun customShareSumCents_sumsRawShares() {
        assertEquals(9000L, SharedCostSplitLogic.customShareSumCents(listOf("60", "30")))
    }

    // Rule: sums can legitimately diverge from the total since custom shares are never rebalanced.
    @Test
    fun customShareSumCents_reflectsDivergenceFromTotal() {
        assertEquals(8000L, SharedCostSplitLogic.customShareSumCents(listOf("50", "30")))
    }

    // Rule: custom mode formats each raw share as entered.
    @Test
    fun buildParticipants_customMode_usesRawShares() {
        val participants =
            SharedCostSplitLogic.buildParticipants(
                rawTotal = "90",
                peopleCount = 2,
                mode = SharedSplitMode.Custom,
                names = listOf("Aiko", "Ben"),
                customShareRaws = listOf("60", "30"),
            )
        assertEquals(listOf("Aiko" to "$60", "Ben" to "$30"), participants)
    }

    // US-SHC-3 Scenario 3 (REQ-SHC-1 P16): a payer who left the split is replaced by "You".
    @Test
    fun clampPayer_outOfRangeFallsBackToYou() {
        assertEquals(2, SharedCostSplitLogic.clampPayer(2, 3))
        assertEquals(0, SharedCostSplitLogic.clampPayer(3, 3))
    }

    @Test
    fun clampSettled_dropsRemovedPeopleAndThePayer() {
        assertEquals(setOf(1), SharedCostSplitLogic.clampSettled(setOf(1, 2, 3), payerIndex = 2, count = 3))
    }

    // A large total must seed shares a field can read back, not "1.0E7".
    @Test
    fun evenShareRaws_largeTotal_isPlainDigits() {
        assertEquals(listOf("499999999.99", "499999999.99"), SharedCostSplitLogic.evenShareRaws(2, "999999999.98"))
        assertEquals(listOf("10000000", "10000000"), SharedCostSplitLogic.evenShareRaws(2, "20000000"))
    }
}
