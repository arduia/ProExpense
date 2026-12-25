package com.arduia.expense.feature.sync.profile

import kotlin.test.Test
import kotlin.test.assertContentEquals
import kotlin.test.assertFalse
import kotlin.test.assertIs

/** REQ-ONB-2 R3: the profile leaves the phone only encrypted, and the same account can open it elsewhere. */
class AesProfileCipherTest {
    private val cipher = AesProfileCipher()
    private val plain = "Maya Chen, USD".encodeToByteArray()

    @Test
    fun sameAccount_opensItOnAnotherPhone() {
        val opened = AesProfileCipher().open(cipher.seal(plain, "1001"), "1001")
        assertContentEquals(plain, assertIs<OpenedCopy.Content>(opened).bytes)
    }

    @Test
    fun sealedBytes_doNotShowTheProfile_andDifferEveryTime() {
        val sealed = cipher.seal(plain, "1001")
        assertFalse(sealed.decodeToString().contains("Maya"))
        assertFalse(sealed.contentEquals(cipher.seal(plain, "1001")))
    }

    @Test
    fun anotherAccount_cannotOpenIt() {
        assertIs<OpenedCopy.Unreadable>(cipher.open(cipher.seal(plain, "1001"), "1002"))
    }

    @Test
    fun changedByte_anywhere_isNoticed() {
        val sealed = cipher.seal(plain, "1001")
        for (at in listOf(0, 5, 21, 33, sealed.size - 1)) {
            val changed = sealed.copyOf().also { it[at] = (it[at] + 1).toByte() }
            assertIs<OpenedCopy.Unreadable>(cipher.open(changed, "1001"), "byte $at")
        }
    }

    @Test
    fun cutOffOrForeignFile_isUnreadable() {
        val sealed = cipher.seal(plain, "1001")
        assertIs<OpenedCopy.Unreadable>(cipher.open(sealed.copyOf(20), "1001"))
        assertIs<OpenedCopy.Unreadable>(cipher.open(ByteArray(0), "1001"))
        assertIs<OpenedCopy.Unreadable>(cipher.open("hello, world".encodeToByteArray(), "1001"))
    }

    @Test
    fun laterVersion_isRecognised() {
        val later = cipher.seal(plain, "1001").also { it[4] = 2 }
        assertIs<OpenedCopy.NewerVersion>(cipher.open(later, "1001"))
    }
}
