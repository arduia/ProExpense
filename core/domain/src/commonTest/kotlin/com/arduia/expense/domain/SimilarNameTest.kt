package com.arduia.expense.domain

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertTrue

// REQ-PRD-1 R19 (same-person check); US-PPL-4.
class SimilarNameTest {
    @Test
    fun `key trims lowercases and collapses spaces`() {
        assertEquals("dewi a.", PersonKey.of("  Dewi   A. "))
    }

    @Test
    fun `a name that extends another is similar`() {
        assertTrue(SimilarName.isSimilar(PersonKey.of("Dewi"), PersonKey.of("Dewi A.")))
    }

    @Test
    fun `one typo apart is similar`() {
        assertTrue(SimilarName.isSimilar(PersonKey.of("Aiko"), PersonKey.of("Aiqo")))
    }

    @Test
    fun `two letters apart counts for longer names but not for short ones`() {
        assertTrue(SimilarName.isSimilar(PersonKey.of("Jonathan"), PersonKey.of("Jonethon")))
        assertFalse(SimilarName.isSimilar(PersonKey.of("Sam"), PersonKey.of("Tom")))
    }

    @Test
    fun `different names are not similar`() {
        assertFalse(SimilarName.isSimilar(PersonKey.of("Aiko"), PersonKey.of("Sam")))
    }

    @Test
    fun `identical keys are not a pair to ask about`() {
        assertFalse(SimilarName.isSimilar(PersonKey.of("Aiko"), PersonKey.of("aiko")))
    }

    @Test
    fun `very short names never match by prefix`() {
        assertFalse(SimilarName.isSimilar(PersonKey.of("Al"), PersonKey.of("Alex")))
    }

    @Test
    fun `unanswered pairs skip answered ones in either order`() {
        val keys = listOf("dewi", "dewi a.", "aiko", "aiqo").map { it }
        val answered = setOf(PersonAlias.pairKey("dewi a.", "dewi"))
        val pairs = SimilarName.unansweredPairs(keys, answered)
        assertEquals(listOf("aiko" to "aiqo"), pairs)
    }

    // REQ-PRD-2 R5, R8 (C7, C8, C11)
    @Test
    fun `closeTo finds the known name a new one looks like`() {
        assertEquals("dewi", SimilarName.closeTo("Dewi A.", listOf("aiko", "dewi"), emptySet()))
    }

    @Test
    fun `closeTo stays quiet when the pair was answered or nothing is close`() {
        assertNull(SimilarName.closeTo("Dewi A.", listOf("dewi"), setOf(PersonAlias.pairKey("dewi a.", "dewi"))))
        assertNull(SimilarName.closeTo("Sam", listOf("tom", "aiko"), emptySet()))
    }
}
