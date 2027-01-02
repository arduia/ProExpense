package com.arduia.expense.storage.repository

import com.arduia.expense.data.FriendDraft
import com.arduia.expense.data.FriendSaveResult
import com.arduia.expense.data.Result
import com.arduia.expense.domain.Amount
import com.arduia.expense.domain.CurrencyCode
import com.arduia.expense.domain.Loan
import com.arduia.expense.domain.LoanDirection
import com.arduia.expense.domain.LoanId
import com.arduia.expense.domain.Money
import com.arduia.expense.domain.Participant
import com.arduia.expense.domain.ParticipantId
import com.arduia.expense.domain.PersonAlias
import com.arduia.expense.domain.PersonLedger
import com.arduia.expense.domain.Settlement
import com.arduia.expense.domain.SettlementDirection
import com.arduia.expense.domain.SharedCost
import com.arduia.expense.domain.SharedCostId
import com.arduia.expense.domain.SplitStrategy
import kotlinx.coroutines.Dispatchers.Unconfined
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertIs
import kotlin.test.assertNotEquals
import kotlin.test.assertTrue

/** REQ-SHC-3: people of a split against the real schema. */
class SplitPeopleTest {
    private val db = inMemoryDatabase()
    private var seq = 0
    private val friends = SqlDelightFriendRepository(db, Unconfined) { "f${seq++}" }
    private val records = SqlDelightFinanceRecordRepository(db, Unconfined)
    private val splits = SqlDelightSharedCostRepository(db, records, Unconfined)
    private val loans = SqlDelightLoanRepository(db, records, Unconfined)
    private val settlements = SqlDelightSettlementRepository(db, Unconfined)
    private val answers = SqlDelightPersonAliasRepository(db, Unconfined)
    private val people = SqlDelightSplitPeopleRepository(db, Unconfined) { "n${seq++}" }
    private val usd = CurrencyCode("USD")

    private fun <T> ok(r: Result<T>): T = (r as Result.Success).data

    private fun usd(cents: Long) = Money(Amount(cents), usd)

    private fun person(
        name: String,
        isFriend: Boolean = false,
    ) = Participant(ParticipantId("new-$name-${seq++}"), name, isFriend = isFriend)

    private suspend fun save(
        id: String,
        vararg others: Participant,
        cents: Long = 6_000,
        at: Long = 1_000,
    ): SharedCost {
        val all = listOf(person("You")) + others
        ok(splits.update(SharedCost(SharedCostId(id), id, usd(cents), all, SplitStrategy.EqualSplit, at)))
        return split(id)
    }

    private suspend fun split(id: String) = ok(splits.getById(SharedCostId(id)))!!

    private suspend fun friendNames() = ok(friends.getAll()).map { it.name }

    private suspend fun friend(name: String) = (ok(friends.create(FriendDraft(name))) as FriendSaveResult.Saved).friend

    private suspend fun ledger() =
        PersonLedger.build(
            ok(splits.getAll()),
            ok(loans.getAll()),
            ok(settlements.getAll()),
            PersonAlias.canonicalMap(ok(answers.getAll())),
        )

    private suspend fun loan(
        id: String,
        name: String,
        cents: Long = 500,
    ) = ok(loans.upsert(Loan(LoanId(id), name, usd(cents), LoanDirection.OWED_TO_ME, recordedAtEpochMillis = 1)))

    // R1, C1
    @Test
    fun savingASplitAddsNobodyToFriends() =
        runTest {
            val saved = save("dinner", person("Lena"), person("Person 2"))
            ok(friends.linkAll())
            assertEquals(emptyList(), friendNames())
            assertEquals(listOf("Lena", "Person 2"), saved.participants.drop(1).map { it.name })
            assertTrue(saved.participants.none { it.isFriend })
        }

    // R5, C5
    @Test
    fun aTypedFriendNameIsThatFriend() =
        runTest {
            val aiko = friend("Aiko")
            val typed = save("dinner", person("aiko ")).participants[1]
            assertEquals(aiko.id to true, typed.personId to typed.isFriend)
            assertEquals("Aiko", typed.name)
        }

    // R7, C6
    @Test
    fun oneNameOnTwoSplitsIsTwoPeople() =
        runTest {
            val a = save("dinner", person("Mira")).participants[1]
            val b = save("taxi", person("Mira")).participants[1]
            assertNotEquals(a.personId, b.personId)
            assertEquals(2, ledger().people().size)
        }

    // R7, C8: saving a split again keeps the other Mira away from the friend of that name.
    @Test
    fun somebodyWithAFriendsNameStaysThemselvesWhenTheSplitIsSavedAgain() =
        runTest {
            val saved = save("taxi", person("Mira"))
            val friend = friend("Mira")
            ok(splits.update(saved.copy(title = "Taxi home")))
            val again = split("taxi").participants[1]
            assertEquals(saved.participants[1], again)
            assertNotEquals(friend.id, again.personId)
        }

    @Test
    fun renamingAFriendLeavesAnotherOfThatNameAlone() =
        runTest {
            save("taxi", person("Mira"))
            val friend = friend("Mira")
            save("dinner", person("Mira", isFriend = true))
            ok(friends.update(friend.id, FriendDraft("Mirabel")))
            assertEquals("Mira", split("taxi").participants[1].name)
            assertEquals("Mirabel", split("dinner").participants[1].name)
        }

    // R7: a loan to "Mira" is not with somebody who is only on a split.
    @Test
    fun aLoanDoesNotMeetSomebodyWhoIsOnlyOnASplit() =
        runTest {
            save("taxi", person("Mira"), cents = 2_000)
            loan("l", "Mira")
            ok(friends.linkAll())
            assertEquals(listOf("Mira"), friendNames())
            assertFalse(split("taxi").participants[1].isFriend)
            assertEquals(2, ledger().people().size)
        }

    // R3, R6, C2: nothing on the split changes but who the person is.
    @Test
    fun addingAFriendKeepsSharesAndAmounts() =
        runTest {
            val before = save("dinner", person("Lena"), person("Mark"))
            val lena = before.participants[1]
            val added = ok(people.addFriend(FriendDraft("Lena"), shareId = lena.id.value)) as FriendSaveResult.Saved
            val after = split("dinner")
            assertEquals(before.participants.map { it.id }, after.participants.map { it.id })
            assertEquals(before.shares(), after.shares())
            assertEquals(added.friend.id to true, after.participants[1].personId to after.participants[1].isFriend)
            assertFalse(after.participants[2].isFriend)
        }

    // R9, C7
    @Test
    fun theTickedSplitsGetTheSameFriendAndTheRestStay() =
        runTest {
            val ids = listOf("a", "b", "c").map { save(it, person("Mira")).participants[1].id.value }
            ok(people.addFriend(FriendDraft("Mira Sato"), shareId = ids[0], alsoShareIds = listOf(ids[1])))
            assertEquals(listOf("Mira Sato", "Mira Sato", "Mira"), listOf("a", "b", "c").map { split(it).participants[1].name })
            assertEquals(2, ledger().people().size)
        }

    // R8, C9
    @Test
    fun theSamePersonJoinsTheFriend() =
        runTest {
            val mira = friend("Mira")
            loan("l", "Mira")
            val other = person("Mira").copy(personId = "other")
            val share = save("taxi", other, cents = 2_000).participants[1]
            assertFalse(share.isFriend)
            assertTrue(ok(people.joinToFriend(share.id.value, mira.id)))
            assertEquals(
                1_500,
                ledger()
                    .people()
                    .single()
                    .net.amount.valueInCents,
            )
        }

    // R10, C10
    @Test
    fun aFriendIsOnOneSplitOnlyOnce() =
        runTest {
            val mira = friend("Mira")
            val split = save("taxi", person("Mira", isFriend = true), person("Mirah"))
            assertFalse(ok(people.joinToFriend(split.participants[2].id.value, mira.id)))
            assertEquals(split, split("taxi"))
        }

    // R4, C11
    @Test
    fun nobodyIsSavedAsPersonAndANumber() =
        runTest {
            val share = save("taxi", person("Person 4")).participants[1]
            assertIs<FriendSaveResult.Invalid>(ok(people.addFriend(FriendDraft("Person 4"), shareId = share.id.value)))
            assertEquals(emptyList(), friendNames())
        }

    // R14, C15
    @Test
    fun paidBackCanBeTakenBack() =
        runTest {
            val lena = save("taxi", person("Lena")).participants[1].id
            ok(people.setPaid(lena.value, true))
            assertEquals(setOf(lena), split("taxi").settledParticipantIds)
            ok(people.setPaid(lena.value, false))
            assertTrue(split("taxi").settledParticipantIds.isEmpty())
        }

    @Test
    fun somebodyWhoIsTakenOffTheSplitLeavesNothingBehind() =
        runTest {
            val saved = save("taxi", person("Lena"), person("Mark"))
            ok(splits.update(saved.copy(participants = saved.participants.dropLast(1))))
            assertEquals(listOf("Lena"), livePeople())
            ok(splits.delete(saved.id))
            assertEquals(emptyList(), livePeople())
        }

    private fun livePeople() =
        db.personQueries
            .selectLivePeople()
            .executeAsList()
            .filter { it.id != ME_ID }
            .map { it.name }

    /** What the version before this one left behind: one friend "Person 2" for everybody. */
    private suspend fun oldUnnamed(
        vararg ids: String,
        cents: Long = 2_000,
    ) {
        db.personQueries.upsertFriend("old", "Person 2", "person 2", null, null, null, null)
        ids.forEachIndexed { i, id -> save(id, person("Person 2", isFriend = true), cents = cents, at = 1_000L + i) }
    }

    // R17, C18
    @Test
    fun everybodyWithoutANameIsSeparatedAndNoAmountChanges() =
        runTest {
            oldUnnamed("a", "b")
            val before = ledger().totals(usd)
            ok(friends.linkAll())
            assertEquals(emptyList(), friendNames())
            assertEquals(before, ledger().totals(usd))
            assertEquals(2, ledger().people().size)
            val once = ok(splits.getAll())
            ok(friends.linkAll())
            assertEquals(once, ok(splits.getAll()))
        }

    // R17, C19: what a payment covered is marked as paid.
    @Test
    fun aPaymentThatCoversWholeSharesIsKeptAsPaid() =
        runTest {
            oldUnnamed("a", "b")
            ok(settlements.record(Settlement("p", "person 2", usd(1_000), SettlementDirection.THEY_PAID_ME, 9_000)))
            val before = ledger().totals(usd)
            ok(friends.linkAll())
            assertEquals(emptyList(), friendNames())
            assertEquals(before, ledger().totals(usd))
            assertEquals(1, split("a").settledParticipantIds.size)
            assertTrue(split("b").settledParticipantIds.isEmpty())
        }

    // R17, C20: a part payment cannot be told apart, so that one stays as it is.
    @Test
    fun aPartPaymentKeepsThemAFriend() =
        runTest {
            oldUnnamed("a", "b")
            ok(settlements.record(Settlement("p", "person 2", usd(300), SettlementDirection.THEY_PAID_ME, 9_000)))
            val before = ledger().people()
            ok(friends.linkAll())
            assertEquals(listOf("Person 2"), friendNames())
            assertEquals(before, ledger().people())
        }

    // R17: details, a loan or an answer mean that somebody is meant.
    @Test
    fun somebodyWithDetailsOrALoanIsKept() =
        runTest {
            oldUnnamed("a")
            loan("l", "Person 2")
            db.personQueries.upsertFriend("note", "Person 3", "person 3", null, "0812", null, null)
            ok(friends.linkAll())
            assertEquals(listOf("Person 2", "Person 3"), friendNames().sorted())
        }

    // R17, C21: two phones write the same.
    @Test
    fun theSeparatedPeopleGetTheSameIdEverywhere() =
        runTest {
            oldUnnamed("a")
            ok(friends.linkAll())
            val share = split("a").participants[1]
            assertEquals(RowIds.personOfShare(share.id.value), share.personId)
        }

    private fun files(phone: FullPhone) = phone.storage.importExportRepository

    private suspend fun FullPhone.add(
        id: String,
        vararg others: Participant,
    ) = value(
        storage.sharedCostRepository.update(
            SharedCost(SharedCostId(id), id, usd(2_000), listOf(person("You")) + others, SplitStrategy.EqualSplit, 1),
        ),
    )

    private suspend fun FullPhone.people(id: String) = value(storage.sharedCostRepository.getById(SharedCostId(id)))!!.participants.drop(1)

    // R18, C23
    @Test
    fun aBackupBringsBackWhoIsAFriendAndWhoIsNot() =
        runTest {
            val from = FullPhone()
            value(from.storage.friendRepository.create(FriendDraft("Aiko")))
            from.add("dinner", person("Aiko"), person("Mira"))
            from.add("taxi", person("Mira"))
            val to = FullPhone()
            value(files(to).restore(value(files(from).exportGrouped()), withSettings = false))

            assertEquals(listOf("Aiko"), value(to.storage.friendRepository.getAll()).map { it.name })
            assertEquals(listOf(true, false), to.people("dinner").map { it.isFriend })
            assertEquals(from.people("dinner")[1].personId, to.people("dinner")[1].personId)
            assertNotEquals(to.people("dinner")[1].personId, to.people("taxi")[0].personId)
        }

    // R18, C24: an earlier backup names nobody's place; whoever a payback is with is a friend.
    @Test
    fun anEarlierBackupKeepsPaybacksWithTheirSplit() =
        runTest {
            val from = FullPhone()
            value(from.storage.friendRepository.create(FriendDraft("Aiko")))
            from.add("dinner", person("Aiko"), person("Mira"))
            value(
                from.storage.settlementRepository.record(
                    Settlement("p", "aiko", usd(500), SettlementDirection.THEY_PAID_ME, 9),
                ),
            )
            val old =
                value(files(from).exportGrouped())
                    .filterKeys { "friend" !in it }
                    .mapValues { (_, text) ->
                        text.replace(Regex(",\"\"(person\"\":\"\"[^\"]*\"\"|friend\"\":true)"), "")
                    }
            assertFalse(old.values.any { "friend\"\":true" in it })
            val to = FullPhone()
            value(files(to).restore(old, withSettings = false))

            assertEquals(listOf("Aiko"), value(to.storage.friendRepository.getAll()).map { it.name })
            assertEquals(listOf(true, false), to.people("dinner").map { it.isFriend })
        }

    @Test
    fun clearingSharedCostsLeavesOnlyFriends() =
        runTest {
            friend("Aiko")
            save("taxi", person("Lena"), person("Aiko"))
            ok(SqlDelightClearDataRepository(db, Unconfined).clear(setOf(com.arduia.expense.data.DataKind.SHARED_COSTS)))
            assertEquals(listOf("Aiko"), livePeople())
        }
}
