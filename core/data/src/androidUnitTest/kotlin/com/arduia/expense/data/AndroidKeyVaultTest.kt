package com.arduia.expense.data

import kotlinx.coroutines.Dispatchers.Unconfined
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNotEquals
import kotlin.test.assertNull
import kotlin.test.assertTrue

class AndroidKeyVaultTest {
    private class Memory : SealedPlace {
        var bytes: ByteArray? = null

        override fun read() = bytes

        override fun write(plain: ByteArray): Boolean {
            bytes = plain
            return true
        }

        override fun clear() {
            bytes = null
        }
    }

    private val place = Memory()
    private val vault = AndroidKeyVault(place, Unconfined)
    private val text = "Ken".encodeToByteArray()

    @Test
    fun aKeyStaysTheSameUntilItIsRenewed() =
        runTest {
            assertNull(vault.publicKeys())
            assertNull(vault.sign(text))
            val first = vault.renew()
            assertEquals(first, AndroidKeyVault(place, Unconfined).publicKeys())
            assertEquals(listOf(33, 33), listOf(first.signing.size, first.agreement.size))
            assertNotEquals(first, vault.renew())
        }

    @Test
    fun onlyTheOwnersSignatureCounts() =
        runTest {
            val mine = vault.renew()
            val other = AndroidKeyVault(Memory(), Unconfined).renew()
            // Often enough for numbers of every length.
            repeat(200) { n ->
                val data = text + n.toByte()
                val signature = vault.sign(data)!!
                assertEquals(64, signature.size)
                assertTrue(vault.isSignedBy(mine.signing, data, signature))
                assertFalse(vault.isSignedBy(other.signing, data, signature))
                assertFalse(vault.isSignedBy(mine.signing, text, signature))
            }
        }

    @Test
    fun brokenInputIsRefusedAndNeverThrows() =
        runTest {
            val mine = vault.renew()
            val signature = vault.sign(text)!!
            listOf(ByteArray(0), ByteArray(33), ByteArray(33) { 2 }, ByteArray(33) { -1 }, mine.signing + 1).forEach {
                assertFalse(vault.isSignedBy(it, text, signature))
            }
            listOf(ByteArray(0), ByteArray(64), ByteArray(64) { -1 }, signature + 1).forEach {
                assertFalse(vault.isSignedBy(mine.signing, text, it))
            }
        }

    @Test
    fun theSecretMovesToAnotherPhoneAndAWrongOneChangesNothing() =
        runTest {
            val mine = vault.renew()
            val secret = vault.secretKeys()!!
            val phone = AndroidKeyVault(Memory(), Unconfined)
            val before = phone.renew()
            val mixed = secret.signing.copyOf(32) + before.signing
            assertFalse(phone.replace(SecretKeys(mixed, secret.agreement)))
            assertFalse(phone.replace(SecretKeys(ByteArray(65), secret.agreement)))
            assertEquals(before, phone.publicKeys())
            assertTrue(phone.replace(secret))
            assertEquals(mine, phone.publicKeys())
        }

    @Test
    fun whatCannotBeReadCountsAsNoKey() =
        runTest {
            vault.renew()
            place.bytes = place.bytes!!.copyOf(40)
            assertNull(vault.publicKeys())
            vault.renew()
            vault.clear()
            assertNull(vault.publicKeys())
        }
}
