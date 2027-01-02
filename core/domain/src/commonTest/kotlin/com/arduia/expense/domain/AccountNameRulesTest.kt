package com.arduia.expense.domain

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

class AccountNameRulesTest {
    @Test
    fun anyNameIsFine() {
        listOf("", "   ", "Ken's wallet", "ကိုကို", "สมชาย", "山田 太郎", "a_b-c.1#", "𠮷野").forEach {
            assertNull(AccountNameRules.check(it), it)
        }
    }

    @Test
    fun emojiAreNot() {
        listOf("Ken 😀", "❤️", "🇲🇲", "👩‍👧", "1️⃣", "⭐").forEach {
            assertEquals(AccountNameError.EMOJI, AccountNameRules.check(it), it)
        }
    }

    @Test
    fun thirtyCharactersAtMost() {
        assertNull(AccountNameRules.check("a".repeat(30) + " "))
        assertEquals(AccountNameError.TOO_LONG, AccountNameRules.check("a".repeat(31)))
    }

    @Test
    fun theCheckCodeIsFourGroupsOfFour() {
        assertEquals("AB12 CD34 EF56 7890", Account("ab12cd34ef567890ffff").checkCode)
    }
}
