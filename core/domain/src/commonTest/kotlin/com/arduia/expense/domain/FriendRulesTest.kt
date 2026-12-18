package com.arduia.expense.domain

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull
import kotlin.test.assertTrue

class FriendRulesTest {
    private val aiko = Friend("1", "Aiko")

    private fun v(
        name: String,
        phone: String? = null,
        email: String? = null,
        note: String? = null,
        id: String? = null,
    ) = FriendRules.validate(id, name, phone, email, note, listOf(aiko))

    @Test fun validNameHasNoErrors() = assertTrue(v("Ken").isEmpty())

    @Test fun emptyNameIsRejected() = assertEquals(FriendError.NAME_EMPTY, v("  ")[FriendField.NAME])

    @Test fun nameOver30IsRejected() = assertEquals(FriendError.NAME_TOO_LONG, v("a".repeat(31))[FriendField.NAME])

    @Test fun duplicateIgnoresCaseAndSpaces() = assertEquals(FriendError.NAME_TAKEN, v("  aIKo ")[FriendField.NAME])

    @Test fun editingYourselfIsNotADuplicate() = assertNull(v("aiko", id = "1")[FriendField.NAME])

    @Test fun phoneAllowsDigitsAndSeparators() = assertTrue(v("Ken", phone = "+95 (9) 12-345").isEmpty())

    @Test fun phoneRejectsLettersAndLongValues() {
        assertEquals(FriendError.PHONE_INVALID, v("Ken", phone = "12a")[FriendField.PHONE])
        assertEquals(FriendError.PHONE_INVALID, v("Ken", phone = "1".repeat(21))[FriendField.PHONE])
    }

    @Test fun emailNeedsAtAndDotAfterIt() {
        assertTrue(v("Ken", email = "ken@x.com").isEmpty())
        assertEquals(FriendError.EMAIL_INVALID, v("Ken", email = "ken@x")[FriendField.EMAIL])
        assertEquals(FriendError.EMAIL_INVALID, v("Ken", email = "@x.com")[FriendField.EMAIL])
        assertEquals(FriendError.EMAIL_INVALID, v("Ken", email = "a@b@c.com")[FriendField.EMAIL])
    }

    @Test fun noteOver200IsRejected() = assertEquals(FriendError.NOTE_TOO_LONG, v("Ken", note = "n".repeat(201))[FriendField.NOTE])

    @Test fun deleteOnlyWithoutRecords() {
        assertTrue(FriendRules.canDelete(0))
        assertEquals(false, FriendRules.canDelete(1))
    }
}
