package com.arduia.expense.storage.repository

import com.arduia.expense.data.BackupEntries
import com.arduia.expense.data.FriendDeleteResult
import com.arduia.expense.data.FriendDraft
import com.arduia.expense.domain.Amount
import com.arduia.expense.domain.CurrencyCode
import com.arduia.expense.domain.Loan
import com.arduia.expense.domain.LoanDirection
import com.arduia.expense.domain.LoanId
import com.arduia.expense.domain.Money
import com.arduia.expense.domain.PersonKey
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

/** What a connection with an account changes for a friend, their records and a backup. */
class FriendAccountStorageTest {
    private val kenX = "aaaaaaaa1111"
    private val kenY = "bbbbbbbb2222"

    private fun FullPhone.connect(
        person: String,
        account: String,
        at: Long = 1,
        state: Long = 1,
    ) = database.friendAccountQueries.upsertLink(person, account, "card, \"$account\"", null, state, 1, 0, at, 0)

    private fun FullPhone.friend(
        id: String,
        name: String = "Ken",
    ) = database.writeFriend(id, FriendDraft(name))

    private suspend fun FullPhone.lend(id: String) =
        value(
            storage.loanRepository.upsert(
                Loan(LoanId(id), "Ken", Money(Amount(500), CurrencyCode("USD")), LoanDirection.OWED_TO_ME),
            ),
        )

    private fun FullPhone.links() =
        database.friendAccountQueries
            .selectAll()
            .executeAsList()
            .associate { it.account_id to it.person_key }

    private fun FullPhone.join() = database.transaction { People(database).joinSameNames() }

    private suspend fun FullPhone.export() = value(storage.importExportRepository.exportGrouped())

    private suspend fun FullPhone.restore(files: Map<String, String>) =
        value(storage.importExportRepository.restore(files, withSettings = false))

    // C29: both phones connected "their" Ken, and only then saw each other
    @Test
    fun twoAccountsOfOneNameStayTwoFriends() {
        val phone = FullPhone()
        phone.friend("k2")
        phone.friend("k1")
        phone.friend("k3")
        phone.connect("k2", kenX, at = 1)
        phone.connect("k1", kenY, at = 5)
        phone.join()
        val expected = mapOf(kenX to "ken", kenY to PersonKey.ofAccount("Ken", kenY))
        assertEquals(expected, phone.links())
        phone.join()
        assertEquals(expected, phone.links())
    }

    @Test
    fun theConnectionFollowsWhenTheSameFriendIsJoined() {
        val phone = FullPhone()
        phone.friend("k1")
        phone.friend("k2")
        phone.connect("k2", kenX)
        phone.join()
        assertEquals(
            "k1",
            phone.database.friendAccountQueries
                .selectByAccount(kenX)
                .executeAsOne()
                .id,
        )
        assertEquals(
            1,
            phone.database.friendAccountQueries
                .selectAll()
                .executeAsList()
                .size,
        )
    }

    // R25: one account belongs to one friend
    @Test
    fun anAccountGivenToTwoFriendsStaysWithTheFirst() {
        val phone = FullPhone()
        phone.friend("a", "Ken")
        phone.friend("b", "Kenneth")
        phone.connect("a", kenX, at = 9)
        phone.connect("b", kenX, at = 2)
        phone.join()
        assertEquals(mapOf(kenX to "kenneth"), phone.links())
    }

    // C46
    @Test
    fun aConnectedFriendIsNotDeletedUntilTheConnectionEnded() =
        runTest {
            val phone = FullPhone()
            phone.friend("k1")
            val friends = phone.storage.friendRepository
            listOf(0L, 1L).forEach {
                phone.connect("k1", kenX, state = it)
                assertEquals(FriendDeleteResult.Connected, value(friends.delete("k1")))
            }
            phone.connect("k1", kenX, state = LINK_ENDED)
            assertEquals(FriendDeleteResult.Deleted, value(friends.delete("k1")))
            assertEquals(emptyMap(), phone.links())
        }

    // C42
    @Test
    fun aBackupBringsConnectionsAndBothKensBack() =
        runTest {
            val old = FullPhone()
            old.friend("k1")
            old.friend("k2")
            old.connect("k1", kenX, at = 1)
            old.connect("k2", kenY, at = 2)
            old.join()
            old.lend("loan")
            val new = FullPhone()
            new.restore(old.export())
            assertEquals(old.links(), new.links())
            assertEquals(2, value(new.storage.friendRepository.getAll()).size)
            val card =
                new.database.friendAccountQueries
                    .selectByAccount(kenY)
                    .executeAsOne()
                    .card
            assertEquals("card, \"$kenY\"", card)
            assertEquals(
                old.export()[BackupEntries.FRIEND_ACCOUNTS]?.lines()?.toSet(),
                new.export()[BackupEntries.FRIEND_ACCOUNTS]?.lines()?.toSet(),
            )
        }

    // R25: the phone knows another Ken than the backup
    @Test
    fun aBackupWithAnotherKenDoesNotTouchTheOneHere() =
        runTest {
            val old = FullPhone()
            old.friend("k1")
            old.connect("k1", kenX)
            old.lend("old")
            val phone = FullPhone()
            phone.friend("h1")
            phone.connect("h1", kenY)
            phone.lend("here")
            val files = old.export()
            repeat(2) { phone.restore(files) }
            val other = PersonKey.ofAccount("Ken", kenX)
            assertEquals(mapOf(kenY to "ken", kenX to other), phone.links())
            val loans = value(phone.storage.loanRepository.getAll()).associate { it.id.value to it.personKey }
            assertEquals(mapOf("here" to "ken", "old" to other), loans)
        }

    @Test
    fun withoutConnectionsTheBackupIsAsBefore() =
        runTest {
            assertNull(FullPhone().apply { fill() }.export()[BackupEntries.FRIEND_ACCOUNTS])
        }
}
