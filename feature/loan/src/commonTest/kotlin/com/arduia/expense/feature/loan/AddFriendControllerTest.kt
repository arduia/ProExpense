package com.arduia.expense.feature.loan

import com.arduia.expense.data.FriendDraft
import com.arduia.expense.data.FriendSaveResult
import com.arduia.expense.data.Result
import com.arduia.expense.data.SplitPeopleRepository
import com.arduia.expense.domain.Amount
import com.arduia.expense.domain.CurrencyCode
import com.arduia.expense.domain.FRIEND_AVATAR_COUNT
import com.arduia.expense.domain.Friend
import com.arduia.expense.domain.FriendError
import com.arduia.expense.domain.FriendField
import com.arduia.expense.domain.Money
import com.arduia.expense.domain.Participant
import com.arduia.expense.domain.ParticipantId
import com.arduia.expense.domain.SharedCost
import com.arduia.expense.domain.SharedCostId
import com.arduia.expense.domain.SplitStrategy
import com.arduia.expense.domain.billShare
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertIs
import kotlin.test.assertNull
import kotlin.test.assertTrue

private class FakeSplitPeople : SplitPeopleRepository {
    val added = mutableListOf<Triple<String, String?, List<String>>>()
    val joined = mutableListOf<Pair<String, String>>()
    var avatar: Int? = null
    var fails = false
    var invalid = false
    var alreadyThere = false
    var gate: CompletableDeferred<Unit>? = null

    override suspend fun addFriend(
        draft: FriendDraft,
        photo: ByteArray?,
        shareId: String?,
        alsoShareIds: List<String>,
    ): Result<FriendSaveResult> {
        gate?.await()
        if (fails) return Result.Error("full")
        if (invalid) return Result.Success(FriendSaveResult.Invalid(mapOf(FriendField.NAME to FriendError.NAME_TOO_LONG)))
        added += Triple(draft.name, shareId, alsoShareIds)
        avatar = draft.avatarIndex
        return Result.Success(FriendSaveResult.Saved(Friend("new", draft.name)))
    }

    override suspend fun joinToFriend(
        shareId: String,
        friendId: String,
    ): Result<Boolean> {
        if (fails) return Result.Error("full")
        if (!alreadyThere) joined += shareId to friendId
        return Result.Success(!alreadyThere)
    }

    override suspend fun setPaid(
        shareId: String,
        isPaid: Boolean,
    ) = Result.Success(Unit)
}

/** REQ-SHC-3 R3, R4, R8-R11, R20 · C7-C12, C25, C26 and the sheet transitions of the state matrix. */
@OptIn(ExperimentalCoroutinesApi::class)
class AddFriendControllerTest {
    private val people = FakeSplitPeople()
    private val mira = Friend("f1", "Mira")

    private fun split(
        id: String,
        name: String,
        at: Long = 1,
    ) = SharedCost(
        id = SharedCostId(id),
        title = id,
        total = Money(Amount(6_000), CurrencyCode("USD")),
        participants = listOf(Participant(ParticipantId("me-$id"), "You"), Participant(ParticipantId("s-$id"), name)),
        splitStrategy = SplitStrategy.EqualSplit,
        recordedAtEpochMillis = at,
    )

    private fun controller(
        from: SharedCost?,
        friends: List<Friend> = emptyList(),
        splits: List<SharedCost> = listOfNotNull(from),
        onBill: Set<String> = emptySet(),
        isSaved: Boolean = true,
    ): AddFriendController {
        val person = from?.participants?.last()
        val bill = person?.let { from.billShare(it) }?.let { if (isSaved) it else it.copy(shareId = null) }
        val request = AddFriendRequest(1, person?.name.orEmpty(), bill, onBill)
        return AddFriendController(request, people, flowOf(friends), flowOf(splits))
    }

    private fun AddFriendResult?.friend() = assertIs<AddFriendResult.Added>(this).friend

    @Test
    fun aNameWithoutADoubtIsSavedWithoutAQuestion() =
        runTest {
            val c = controller(split("dinner", "Mira"))
            val seen = mutableListOf<AddFriendState>()
            val job = launch(UnconfinedTestDispatcher(testScheduler)) { c.state.collect { seen += it } }
            val result = c.start()
            job.cancel()
            assertEquals("Mira", result.friend().name)
            assertEquals(listOf(Triple("Mira", "s-dinner", emptyList<String>())), people.added.toList())
            assertEquals(listOf<AddFriendState>(AddFriendState.Working), seen)
        }

    // REQ-PRD-3 R27, C34
    @Test
    fun aFriendAddedWithOneTapGetsAnAvatarNobodyHas() =
        runTest {
            val friends = (0 until FRIEND_AVATAR_COUNT).filter { it != 5 }.map { Friend("f$it", "Friend $it", avatarIndex = it) }
            controller(split("dinner", "Mira"), friends = friends).start()
            assertEquals(5, people.avatar)
        }

    @Test
    fun aBillThatIsNotSavedGivesAFriendWithoutAShare() =
        runTest {
            val result = controller(split("dinner", "Mira"), splits = emptyList(), isSaved = false).start()
            assertEquals(emptySet(), assertIs<AddFriendResult.Added>(result).shareIds)
            assertNull(people.added.single().second)
        }

    @Test
    fun otherBillsAreAskedAllTickedAndThisOneStaysTicked() =
        runTest {
            val here = split("dinner", "Mira", 3)
            val c = controller(here, splits = listOf(here, split("ramen", "mira", 2), split("taxi", "Mira", 1)))
            assertNull(c.start())
            val asked = assertIs<AddFriendState.Bills>(c.state.value)
            assertEquals(listOf("dinner", "ramen", "taxi"), asked.rows.map { it.bill.title })
            assertTrue(asked.rows.all { it.isTicked })
            c.toggle(asked.rows[0].bill)
            c.toggle(asked.rows[2].bill)
            assertEquals(listOf(true, true, false), assertIs<AddFriendState.Bills>(c.state.value).rows.map { it.isTicked })
            val result = assertIs<AddFriendResult.Added>(c.saveBills())
            assertEquals(setOf("s-dinner", "s-ramen"), result.shareIds)
            assertEquals(listOf(Triple("Mira", "s-dinner", listOf("s-ramen"))), people.added.toList())
        }

    @Test
    fun aFriendOfThatNameJoinsOnYesAndANameIsAskedOnNo() =
        runTest {
            val yes = controller(split("dinner", "Mira"), friends = listOf(mira))
            assertNull(yes.start())
            assertEquals(AddFriendState.SameFriend(mira), yes.state.value)
            val result = assertIs<AddFriendResult.Added>(yes.sameFriend())
            assertEquals(false, result.isNew)
            assertEquals(listOf("s-dinner" to "f1"), people.joined.toList())
            val no = controller(split("dinner", "Mira"), friends = listOf(mira))
            no.start()
            no.someoneElse()
            assertEquals(AddFriendState.Form("Mira"), no.state.value)
        }

    @Test
    fun somebodyWithoutANameIsTypedInAndStoredOnThatBill() =
        runTest {
            val c = controller(split("dinner", "Person 2"))
            assertNull(c.start())
            assertEquals(AddFriendState.Form("Person 2"), c.state.value)
            c.create(FriendDraft("Tom"), null)
            assertEquals("s-dinner", people.added.single().second)
            assertEquals("Tom", c.formSaved(Friend("new", "Tom")).friend().name)
        }

    @Test
    fun aTypedFriendIsOfferedOnlyOnABillAndRefusedWhenTheyAreOnIt() =
        runTest {
            val onBill = controller(split("dinner", "Person 2"), onBill = setOf("mira"))
            assertEquals(mira, onBill.offeredFriend(" mira ", listOf(mira)))
            assertNull(onBill.offeredFriend("Mir", listOf(mira)))
            assertEquals(AddFriendResult.AlreadyOnBill("Mira"), onBill.use(mira))
            assertTrue(people.joined.isEmpty())
            assertNull(controller(null).offeredFriend("Mira", listOf(mira)))
        }

    @Test
    fun aFriendAddedInFriendsIsAskedAboutTheirBillsAndKeptWithoutAny() =
        runTest {
            val c = controller(null, splits = listOf(split("dinner", "Mira"), split("taxi", "Mira")))
            assertNull(c.start())
            assertEquals(AddFriendState.Form(), c.state.value)
            assertNull(c.formSaved(mira))
            val asked = assertIs<AddFriendState.Bills>(c.state.value)
            assertTrue(asked.rows.none { it.isThisBill })
            asked.rows.forEach { c.toggle(it.bill) }
            val result = assertIs<AddFriendResult.Added>(c.saveBills())
            assertEquals(mira, result.friend)
            assertTrue(people.joined.isEmpty())
            val closed = controller(null, splits = listOf(split("dinner", "Mira")))
            closed.start()
            closed.formSaved(mira)
            assertEquals(mira, closed.close().friend())
        }

    @Test
    fun aFailedSaveChangesNothing() =
        runTest {
            people.fails = true
            assertEquals(AddFriendResult.Failed, controller(split("dinner", "Mira")).start())
            val joining = controller(split("dinner", "Mira"), friends = listOf(mira))
            joining.start()
            assertEquals(AddFriendResult.Failed, joining.sameFriend())
            assertNull(joining.close())
        }

    @Test
    fun aNameNoFriendCanHaveOpensTheFormWithIt() =
        runTest {
            people.invalid = true
            val long = "Maximiliana Alexandra Wolfeschlegelstein"
            val c = controller(split("dinner", long))
            assertNull(c.start())
            assertEquals(AddFriendState.Form(long), c.state.value)
        }

    @Test
    fun savingTwiceStoresOneFriend() =
        runTest {
            val here = split("dinner", "Mira", 2)
            val c = controller(here, splits = listOf(here, split("taxi", "Mira")))
            c.start()
            val gate = CompletableDeferred<Unit>()
            people.gate = gate
            val first = launch(UnconfinedTestDispatcher(testScheduler)) { c.saveBills() }
            assertEquals(true, assertIs<AddFriendState.Bills>(c.state.value).isSaving)
            assertNull(c.saveBills())
            gate.complete(Unit)
            first.join()
            assertEquals(1, people.added.size)
        }
}
