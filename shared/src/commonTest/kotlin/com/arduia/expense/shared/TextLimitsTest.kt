package com.arduia.expense.shared

import kotlin.test.Test
import kotlin.test.assertEquals

// REQ-PLN-6 R2, C5 — a text field takes no more than its limit.
class TextLimitsTest {
    private val balloon = "\uD83C\uDF88"

    @Test
    fun aCutNeverLeavesHalfAnEmoji() {
        assertEquals("ab", "ab$balloon".takeWholeCharacters(3))
        assertEquals("ab$balloon", "ab$balloon".takeWholeCharacters(4))
        assertEquals("", "ab".takeWholeCharacters(-1))
    }

    @Test
    fun aLongPasteIsCutAtTheLimit() {
        assertEquals(TypedText("a".repeat(500), 500), TypedText("a".repeat(600), 600).limitedTo(500))
    }

    @Test
    fun typingInsideAFullTextNeverPushesOutItsEnd() {
        assertEquals(TypedText("abcde", 2), TypedText("abXcde", 3).limitedTo(5))
        assertEquals(TypedText("abXde", 3), TypedText("abXYZde", 5).limitedTo(5))
    }

    @Test
    fun textWithinTheLimitIsUntouched() {
        assertEquals(TypedText("abc", 1), TypedText("abc", 1).limitedTo(3))
    }
}
