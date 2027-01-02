package com.arduia.expense.storage.repository

import com.arduia.expense.data.AccountFile
import com.arduia.expense.data.AccountUpload
import com.arduia.expense.data.Result
import com.arduia.expense.domain.Account
import kotlinx.coroutines.Dispatchers.Unconfined
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNotEquals
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue

class AccountCopiesTest {
    private val cloud = mutableListOf<AccountFile>()
    private var clock = 100L

    private inner class Phone(
        seed: Int,
    ) {
        val vault = FakeKeyVault().apply { made = seed }
        val accounts = SqlDelightAccountRepository(inMemoryDatabase(), vault, Unconfined) { clock++ }

        suspend fun account(): Account = (accounts.ensure() as Result.Success).data

        suspend fun exchange(summary: String? = null) {
            accounts.missing(cloud, summary)?.let(::put)
            assertTrue(accounts.take(cloud))
        }
    }

    private fun put(upload: AccountUpload) {
        val at = cloud.indexOfFirst { it.id == upload.replaces }
        if (at < 0) cloud += AccountFile("file${cloud.size}", upload.text) else cloud[at] = cloud[at].copy(text = upload.text)
    }

    private val first = Phone(0)
    private val second = Phone(50)

    // C3: signing in turns the anonymous account into the profile
    @Test
    fun theFirstPhoneKeepsItsAccount() =
        runTest {
            val before = first.account()
            assertNull(before.savedAtEpochMillis)
            first.exchange()
            val after = first.account()
            assertEquals(before.id, after.id)
            assertNotNull(after.savedAtEpochMillis)
            assertNull(first.accounts.missing(cloud))
            assertEquals(before.id, first.accounts.accountIn(cloud))
        }

    // C4, R11: the second phone joins, and both know what was added
    @Test
    fun aKeyJoinsWithAProofOfBoth() =
        runTest {
            first.exchange()
            val own = second.account()
            second.exchange("EXPENSES=3")
            val joined = second.account()
            assertEquals(first.account().id, joined.id)
            assertEquals(listOf(null, "EXPENSES=3"), joined.keys.map { it.addedSummary })
            assertEquals(own.keys.single().publicKey, joined.keys.last().publicKey)
            assertEquals(first.vault.publicKeys(), second.vault.publicKeys())
            first.exchange()
            assertEquals(joined.keys, first.account().keys)
            assertEquals(2, cloud.size)
        }

    // C6, R8: a stop after every step; repeating has no effect
    @Test
    fun stoppedAfterTheUpload_itGoesOnWithTheSameFile() =
        runTest {
            first.exchange()
            second.accounts.missing(cloud, "EXPENSES=3")?.let(::put)
            val files = cloud.toList()
            assertNull(second.accounts.missing(cloud))
            second.exchange()
            second.exchange()
            assertEquals(files, cloud)
            assertEquals(
                "EXPENSES=3",
                second
                    .account()
                    .keys
                    .last()
                    .addedSummary,
            )
        }

    @Test
    fun stoppedBeforeTheKeyIsReplaced_itStaysTheSameAccount() =
        runTest {
            first.exchange()
            val own = second.vault.also { second.account() }.secretKeys()!!
            second.exchange()
            second.vault.replace(own)
            assertEquals(first.account().id, second.account().id)
            second.exchange()
            assertEquals(first.vault.publicKeys(), second.vault.publicKeys())
            assertEquals(2, cloud.size)
        }

    // C9: both began an account; the one the cloud saved first stays
    @Test
    fun twoPhonesAtTheSameTimeBecomeOneAccount() =
        runTest {
            val uploads = listOf(first, second).map { it.accounts.missing(emptyList())!! }
            uploads.forEach(::put)
            listOf(second, first, second).forEach { it.exchange() }
            assertEquals(first.account().id, second.account().id)
            assertEquals(2, first.account().keys.size)
            assertEquals(first.account().keys, second.account().keys)
        }

    @Test
    fun aChangedSettingReachesTheOtherPhone_andTheNewestWins() =
        runTest {
            first.exchange()
            second.exchange()
            second.accounts.setAccountName("Trips")
            assertFalse(second.account().isSaved)
            second.exchange()
            first.exchange()
            assertEquals("Trips", first.account().accountName)
            first.accounts.setAccountName("")
            first.exchange()
            second.exchange()
            assertNull(second.account().accountName)
        }

    // R9: the records were somebody else's, so their key does not join
    @Test
    fun withoutJoining_onlyTheSavedAccountIsTaken() =
        runTest {
            first.exchange()
            second.account()
            assertTrue(second.accounts.take(cloud))
            assertEquals(1, second.account().keys.size)
            assertEquals(first.account().id, second.account().id)
        }

    @Test
    fun damagedFilesAndAKeyWithoutAProofTakeNoPart() =
        runTest {
            assertFalse(first.accounts.take(listOf(AccountFile("x", "{}"))))
            first.exchange()
            second.exchange()
            cloud[1] = cloud[1].copy(text = cloud[1].text.replace(Regex("\"proof\":\"[^\"]+\""), "\"proof\":\"AAAA.AAAA\""))
            val third = Phone(90)
            assertTrue(third.accounts.take(cloud + AccountFile("x", "no account")))
            assertEquals(1, third.account().keys.size)
            second.exchange()
            assertEquals(2, second.account().keys.size)
        }

    @Test
    fun whenTheCloudLostIt_theFirstPhoneSavesItAgain() =
        runTest {
            first.exchange()
            second.exchange()
            val id = first.account().id
            cloud.clear()
            first.accounts.markUnsaved()
            second.exchange()
            assertEquals(id, second.account().id)
            assertEquals(2, second.account().keys.size)
        }

    @Test
    fun whenTheCloudLostItBeforeTheKeyWasTaken_thePhoneGoesOnAsItsOwn() =
        runTest {
            first.exchange()
            val own = second.account().id
            val key = second.vault.secretKeys()!!
            second.exchange()
            second.vault.replace(key)
            cloud.clear()
            second.exchange()
            assertEquals(own, second.account().id)
            assertNotEquals(first.account().id, second.account().id)
        }

    @Test
    fun observingShowsTheJoinedAccount() =
        runTest {
            first.exchange()
            second.exchange()
            assertEquals(second.account(), second.accounts.observe().first())
        }
}
