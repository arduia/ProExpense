package com.arduia.expense.storage.repository

import com.arduia.expense.data.KeyVault
import com.arduia.expense.data.PublicKeys
import com.arduia.expense.data.Result
import com.arduia.expense.data.SecretKeys
import com.arduia.expense.domain.PhotoVisibility
import kotlinx.coroutines.Dispatchers.Unconfined
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.yield
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertIs
import kotlin.test.assertNotEquals
import kotlin.test.assertNull
import kotlin.test.assertTrue

internal class FakeKeyVault : KeyVault {
    var made = 0
    private var keys: PublicKeys? = null

    override suspend fun publicKeys(): PublicKeys? = keys.also { yield() }

    override suspend fun renew(): PublicKeys {
        made++
        return PublicKeys(ByteArray(33) { made.toByte() }, ByteArray(33) { (made + 100).toByte() }).also { keys = it }
    }

    override suspend fun sign(data: ByteArray): ByteArray? = keys?.let { it.signing + data }

    override fun signWith(
        keys: SecretKeys,
        data: ByteArray,
    ): ByteArray? = publicKeysOf(keys)?.let { it.signing + data }

    override fun isSignedBy(
        signingKey: ByteArray,
        data: ByteArray,
        signature: ByteArray,
    ) = signature.contentEquals(signingKey + data)

    override suspend fun agree(agreementKey: ByteArray): ByteArray? = keys?.let { agreeWith(it.agreement, agreementKey) }

    override fun agreeWith(
        agreementSecret: ByteArray,
        agreementKey: ByteArray,
    ): ByteArray? = ByteArray(agreementKey.size) { (agreementKey[it] + agreementSecret[it]).toByte() }

    override suspend fun secretKeys(): SecretKeys? = keys?.let { SecretKeys(it.signing, it.agreement) }

    override fun publicKeysOf(secret: SecretKeys) =
        PublicKeys(secret.signing, secret.agreement).takeIf { secret.signing.size == PublicKeys.KEY_BYTES }

    override suspend fun replace(keys: SecretKeys): Boolean {
        this.keys = publicKeysOf(keys) ?: return false
        return true
    }

    override suspend fun clear() {
        keys = null
    }
}

class SqlDelightAccountRepositoryTest {
    private val vault = FakeKeyVault()
    private val db = inMemoryDatabase()
    private val accounts = SqlDelightAccountRepository(db, vault, Unconfined) { 42 }

    private fun <T> ok(result: Result<T>): T = (result as Result.Success).data

    @Test
    fun theFirstStartMakesOneAccountAndLaterOnesKeepIt() =
        runTest {
            assertNull(accounts.observe().first())
            val made = List(3) { async { ok(accounts.ensure()) } }.awaitAll()
            assertEquals(1, vault.made)
            assertEquals(1, made.toSet().size)
            val account = made.first()
            assertEquals(account, accounts.observe().first())
            assertEquals(64, account.id.length)
            assertEquals(listOf(true to 42L), account.keys.map { it.isFirst to it.addedAtEpochMillis })
        }

    @Test
    fun aPhotoAndAnEmailAreHiddenUntilTheUserShowsThem() =
        runTest {
            val account = ok(accounts.ensure())
            assertEquals(PhotoVisibility.PRIVATE to false, account.photoVisibility to account.isEmailVisible)
            ok(accounts.setVisible(PhotoVisibility.PUBLIC, isEmailVisible = true))
            val changed = accounts.observe().first()!!
            assertEquals(PhotoVisibility.PUBLIC to true, changed.photoVisibility to changed.isEmailVisible)
        }

    @Test
    fun theAccountNameIsOptional() =
        runTest {
            ok(accounts.ensure())
            ok(accounts.setAccountName(" Ken's wallet "))
            assertEquals("Ken's wallet", accounts.observe().first()?.accountName)
            assertIs<Result.Error>(accounts.setAccountName("Ken 😀"))
            assertEquals("Ken's wallet", accounts.observe().first()?.accountName)
            ok(accounts.setAccountName("  "))
            assertNull(accounts.observe().first()?.accountName)
        }

    @Test
    fun withoutItsSecretKeyItIsAnotherAccount() =
        runTest {
            val before = ok(accounts.ensure())
            vault.clear()
            val after = ok(accounts.ensure())
            assertNotEquals(before.id, after.id)
            assertEquals(1, after.keys.size)
            assertTrue(after.keys.single().isFirst)
        }

    // C19, and a file that was changed or is not complete
    @Test
    fun aSavedAccountMovesToANewPhone() =
        runTest {
            val mine = ok(accounts.ensure())
            ok(accounts.setAccountName("Ken's wallet"))
            val saved = accounts.export()!!
            val newVault = FakeKeyVault().apply { made = 50 }
            val phone = SqlDelightAccountRepository(inMemoryDatabase(), newVault, Unconfined) { 99 }
            val fresh = ok(phone.ensure())
            val wrongId = saved.replace(mine.id, fresh.id)
            listOf("", "{}", saved.dropLast(9), saved.replace("\"version\":1", "\"version\":2"), wrongId).forEach {
                assertFalse(phone.adopt(it), it)
            }
            assertEquals(fresh, ok(phone.ensure()))

            assertTrue(phone.adopt(saved))

            assertEquals(accounts.observe().first(), phone.observe().first())
            assertEquals(mine.id, ok(phone.ensure()).id)
        }

    @Test
    fun aKeyWithoutARowGetsItsAccountBack() =
        runTest {
            val before = ok(accounts.ensure())
            db.accountQueries.wipeKeys()
            db.accountQueries.wipeAccount()
            assertEquals(before.id, ok(accounts.ensure()).id)
            assertEquals(1, vault.made)
        }
}
