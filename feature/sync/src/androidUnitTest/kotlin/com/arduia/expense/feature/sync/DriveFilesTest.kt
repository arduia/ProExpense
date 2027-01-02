package com.arduia.expense.feature.sync

import com.arduia.expense.data.JvmSegmentCipher
import com.arduia.expense.data.SegmentCipher
import java.util.Base64
import javax.crypto.SecretKeyFactory
import javax.crypto.spec.PBEKeySpec
import kotlin.test.Test
import kotlin.test.assertContentEquals
import kotlin.test.assertEquals
import kotlin.test.assertIs
import kotlin.test.assertNotEquals
import kotlin.test.assertNull
import kotlin.test.assertTrue

/** REQ-SYNC-3 R9, R10, R14, R24, R26: what lies in Drive, with the cryptography of the app. */
class DriveFilesTest {
    private val cipher = JvmSegmentCipher()
    private val codec = SegmentCodec(cipher)
    private val key = cipher.random(SegmentCipher.KEY_BYTES)
    private val label = SegmentLabel("0123456789abcdef0123456789abcdef", "2026-12")
    private val rows = listOf("""["record",{"note":"Coffee with Maya"}]""", """["record",{"note":"ค่ารถ"}]""")

    private fun key(
        number: Int = 2,
        pin: String? = null,
        hint: String = "",
    ) = KeyFile.make(cipher, "1001", key, number, pin, hint, rounds = 2_000)

    @Test
    fun rows_comeBackAsTheyWere() {
        val opened = codec.open(codec.seal(rows, label, key), label, key)

        assertEquals(rows, assertIs<OpenedSegment.Rows>(opened).rows)
    }

    // C10
    @Test
    fun nothingIsReadable_andTheSizeSaysLittle() {
        val file = codec.seal(rows, label, key)
        val text = file.decodeToString() + codec.sealLabel(label, key)

        assertTrue(listOf("Coffee", "Maya", "record", "2026", label.owner).none { it in text })
        assertEquals(0, file.size % 1024)
        assertEquals(codec.seal(rows + rows, label, key).size, file.size)
        assertNotEquals(file.toList(), codec.seal(rows, label, key).toList())
    }

    @Test
    fun anyChange_isNoticed() {
        val file = codec.seal(rows, label, key)
        listOf(0, 12, 40, file.lastIndex).forEach { at ->
            val changed = file.copyOf().also { it[at] = (it[at] + 1).toByte() }
            assertEquals(OpenedSegment.Damaged, codec.open(changed, label, key), "byte $at")
        }
        assertEquals(OpenedSegment.Damaged, codec.open(file.copyOf(500), label, key))
        assertEquals(OpenedSegment.Damaged, codec.open(ByteArray(0), label, key))
        assertEquals(OpenedSegment.Damaged, codec.open(file, label.copy(segment = "2026-11"), key), "swapped with another")
    }

    @Test
    fun anotherKey_andANewerFile_areToldApartFromDamage() {
        val file = codec.seal(rows, label, key)

        assertEquals(OpenedSegment.OtherKey, codec.open(file, label, cipher.random(32)))
        assertEquals(OpenedSegment.NewerVersion, codec.open(file.copyOf().also { it[4] = 2 }, label, key))
    }

    // Drive allows 124 bytes for the name and the value together.
    @Test
    fun label_fits_andOnlyTheKeyOpensIt() {
        val longest = label.copy(part = 999)
        val sealed = codec.sealLabel(longest, key)

        assertTrue(sealed.length <= 123, "${sealed.length}")
        assertEquals(longest, codec.openLabel(sealed, key))
        assertNull(codec.openLabel(sealed, cipher.random(32)))
        assertNull(codec.openLabel("no label", key))
    }

    @Test
    fun keyWithoutAPin_opensWithTheAccountAlone() {
        val file = checkNotNull(KeyFile.parse(key().render()))

        assertContentEquals(key, file.open(cipher, "1001"))
        assertNull(file.open(cipher, "2002"))
        assertNull(file.hint(cipher, "1001"))
    }

    // C31, C34
    @Test
    fun keyWithAPin_needsAccountAndPin_andShowsTheHintBefore() {
        val file = checkNotNull(KeyFile.parse(key(pin = "482913", hint = "ตู้เก่า").render()))

        assertContentEquals(key, file.open(cipher, "1001", "482913"))
        assertNull(file.open(cipher, "1001", "482914"))
        assertNull(file.open(cipher, "1001"))
        assertNull(file.open(cipher, "2002", "482913"))
        assertEquals("ตู้เก่า", file.hint(cipher, "1001"))
        assertNull(file.hint(cipher, "2002"))
        assertTrue(file.isFor(cipher, key))
        assertTrue(!file.isFor(cipher, cipher.random(32)))
        assertTrue("482913" !in file.render().decodeToString())
    }

    @Test
    fun aKeyFileEditedToSkipThePin_doesNotOpen() {
        val edited =
            key(pin = "482913")
                .render()
                .decodeToString()
                .replace("\"pin\"", "\"account\"")
        assertNull(checkNotNull(KeyFile.parse(edited.encodeToByteArray())).open(cipher, "1001"))
        assertNull(KeyFile.parse("garbage".encodeToByteArray()))
        assertNull(KeyFile.parse("{\"lock\":\"fingerprint\"}".encodeToByteArray()))
    }

    // The own loop must be the standard function, or no other device could ever open the copy.
    @Test
    fun stretch_isPbkdf2() {
        val salt = "salt-of-the-file".encodeToByteArray()
        val standard =
            SecretKeyFactory
                .getInstance("PBKDF2WithHmacSHA256")
                .generateSecret(PBEKeySpec("482913".toCharArray(), salt, 3_000, 256))
                .encoded

        assertContentEquals(standard, cipher.stretch("482913", salt, 3_000))
    }

    @Test
    fun heldKey_survivesStoring() {
        val back = KeystoreLocalKeyStore.decode(KeystoreLocalKeyStore.encode(HeldKey(key, 12, true, "Old, blue")))

        assertContentEquals(key, back.dataKey)
        assertEquals(Triple(12, true, "Old, blue"), Triple(back.number, back.hasPin, back.hint))
    }

    // A file this version wrote must open in every later one.
    @Test
    fun aStoredFile_staysReadable() {
        val fixed = ByteArray(32) { it.toByte() }
        val file = Base64.getDecoder().decode(STORED)

        assertEquals(listOf("one", "two"), assertIs<OpenedSegment.Rows>(codec.open(file, label, fixed)).rows)
    }

    private companion object {
        /** Written by another program from the description of the format. */
        const val STORED =
            "UEVTRwGTCsPbAAECAwQFBgcICQoLRwLWEg4qif6naFiMsel4bYPWhzTwe198OGflhR1pALIBEK78r8ESmHSkf+2Ihyg47llgjVrWo9o/lyoZGO" +
                "P17vA8xnrT0SZhHFSqbu+PDug4islidmNTaP39nsx48LmNy/hZ5qRByBqeHD6ySHUhf7pnYqvjxSWaTf9XzYLmbg67UgDGtNfLUwjhSKE92kzC" +
                "NvTjNTURk0qMX+h3+tLp7pOXnhXp/8x+p2Pd+t+Ahrudzsoii6tzvGXfwMdxxbfzE0yK+g3d1sk3VtPmukHZhOF++HY9ALrxcZGax0FIj/pDI9" +
                "Sv5iADJVJHuAi1EXxRqJO5dZ0wiaUXa2dzi5xCgRTR8pCd2kg+d99yB7ctOgratMrNgIuBr3EvbVEK9LpLAQPeSLrFzheSPDpaCpWg05jKW15J" +
                "lM8XmDEdFpc9RenJlX8qi2B46aPgeyBd0x1ikxrXhJwUhQhJo3hmjbFI/1kv+dmFVHLLIK+kI5e1YiiE/R957vEAwZ/lNNzcV1kypYPA2YcH09" +
                "yhcP5/PkASh+ILbLufIFLUPRDeRk3mu1YZeldrw9FRcqC43FL/+LClXWtEEhyDIOXnuePthqsfeHp6rt2uV7996xrgV/GU1VFpimtSw5oePEPF" +
                "urAR/4a0Ge8pAZeT385RqgSN6KztgJCs0Zo9ruEgtwKRXcfoUxyhbOr4vzHcV0G74X06EmG4h7I7Om570rSPZUA3t1QesGwPNofsR7ALMNRXps" +
                "pvW+1Gr5c/rcV0ZQrnKsCKIIpRc+3KDjQAN0zQoLaDhJhNhweWnrQVifHvtg+6pSPYK923QJcq2ne0ljWb3IMQZtZVeZNELTS8ud8bEgkS3dan" +
                "KiXRjUC2wxjRF85tJvI/DZRufYmxGimQ7EDav+TQ5ZjNg5VHLRhLfly3Jci7GUEyhG9Bxb13x8r3xeA3K8NwEBFYp95TBmDNOWYDR7jK9iWHeU" +
                "s+VahK2OLK/5COuYDQxq5SPcvsxy3OF86HBvHQHaxDEXBY4QGv97bguYHHZ5qP6+sBXc4A0fechELma16a4ozbUSO9gPWGd/PkU4C9lpiw01sH" +
                "d8Ad3x+hvZqnNiON9gpGqHeagdA2d8SvNk2hoDfyWXi8vsOLwPv/gtYIu6AX03VVRAXyfiog8emlUPiiB3PuW+jEnU6Pp7Rfw35WrNjQvVzict" +
                "uQgZ7mdsTeV7YBxKDPx7cuO386gM5PPYcnatdew3ejxrQY4sotw8NY1672LDhmv5OtU29lJMFFKibm9RiNSC+xsNln+X8NVWCqMhiYGqYF8cks" +
                "0bYdywlXglApMcb7CkdAUrHWI1fDHdMBSar9Mm+oQy2viw=="
    }
}
