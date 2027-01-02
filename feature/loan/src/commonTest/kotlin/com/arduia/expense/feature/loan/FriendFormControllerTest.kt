package com.arduia.expense.feature.loan

import com.arduia.expense.data.FriendDeleteResult
import com.arduia.expense.data.FriendDraft
import com.arduia.expense.data.FriendRepository
import com.arduia.expense.data.FriendSaveResult
import com.arduia.expense.data.PhotoChange
import com.arduia.expense.data.Result
import com.arduia.expense.domain.Friend
import com.arduia.expense.domain.FriendError
import com.arduia.expense.domain.FriendField
import com.arduia.expense.domain.FriendRules
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.toList
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertIs
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue

private class FakeFriends : FriendRepository {
    var gate: CompletableDeferred<Unit>? = null
    var created: Pair<FriendDraft, ByteArray?>? = null
    var updated: Triple<String, FriendDraft, PhotoChange>? = null
    val ensured = mutableListOf<String>()
    var deleteResult: FriendDeleteResult = FriendDeleteResult.Deleted

    override fun observeAll(): Flow<List<Friend>> = flowOf(emptyList())

    override suspend fun getAll() = Result.Success(emptyList<Friend>())

    override suspend fun getById(id: String) = Result.Success<Friend?>(null)

    override suspend fun create(
        draft: FriendDraft,
        photo: ByteArray?,
    ): Result<FriendSaveResult> {
        gate?.await()
        created = draft to photo
        return Result.Success(FriendSaveResult.Saved(Friend("n1", draft.name.trim(), draft.avatarIndex, photo != null)))
    }

    override suspend fun update(
        id: String,
        draft: FriendDraft,
        photo: PhotoChange,
    ): Result<FriendSaveResult> {
        updated = Triple(id, draft, photo)
        return Result.Success(FriendSaveResult.Saved(Friend(id, draft.name.trim())))
    }

    override suspend fun delete(id: String) = Result.Success(deleteResult)

    override suspend fun recordCount(id: String) = Result.Success(0)

    override suspend fun photo(id: String) = Result.Success<ByteArray?>(null)

    override fun observePhotoVersion(): Flow<Long> = flowOf(0L)

    override suspend fun linkAll() = Result.Success(0)

    override suspend fun ensure(name: String): Result<Friend> {
        ensured += name
        return Result.Success(Friend("e", name))
    }
}

/** REQ-PRD-3 R2, R3, R5, R6, R10 and the state matrix transitions of TD-PRD-3. */
@OptIn(ExperimentalCoroutinesApi::class)
class FriendFormControllerTest {
    private val repo = FakeFriends()

    @Test fun `empty name is not an error until a save was tried`() {
        val c = FriendFormController(repo)
        assertTrue(
            c.state.value.errors
                .isEmpty(),
        )
        assertFalse(c.state.value.canSave)
    }

    @Test fun `a taken name shows at once and blocks save`() {
        val c = FriendFormController(repo)
        c.updateFriends(listOf(Friend("1", "Aiko")))
        c.setName(" aiko ")
        assertEquals(FriendError.NAME_TAKEN, c.state.value.errors[FriendField.NAME])
        assertFalse(c.state.value.canSave)
    }

    @Test fun `a valid name enables save and saving creates the friend`() =
        runTest {
            val c = FriendFormController(repo)
            c.setName("Ken")
            c.chooseAvatar(3)
            assertTrue(c.state.value.canSave)
            val out = c.save()
            assertIs<FriendFormOutcome.Saved>(out)
            assertEquals("Ken", repo.created!!.first.name)
            assertEquals(3, repo.created!!.first.avatarIndex)
        }

    @Test fun `save never reaches the repository while a photo is processed`() =
        runTest {
            val c = FriendFormController(repo)
            c.setName("Ken")
            c.beginPhoto()
            assertNull(c.save())
            assertNull(repo.created)
            c.photoReady(byteArrayOf(1))
            assertNotNull(c.save())
            assertEquals(1, repo.created!!.second!!.size)
        }

    @Test fun `transition save records saving then settled and never a done state before the friend is stored`() =
        runTest {
            val c = FriendFormController(repo)
            c.setName("Ken")
            repo.gate = CompletableDeferred()
            val seen = mutableListOf<FriendFormSnapshot>()
            val job = launch(UnconfinedTestDispatcher(testScheduler)) { c.state.toList(seen) }
            val saving = launch(UnconfinedTestDispatcher(testScheduler)) { c.save() }
            assertTrue(seen.last().saving)
            assertTrue(seen.none { !it.saving && it.submitted && repo.created != null })
            repo.gate!!.complete(Unit)
            saving.join()
            assertFalse(seen.last().saving)
            job.cancel()
        }

    @Test fun `refused photo keeps the previous picture and shows the message`() {
        val c = FriendFormController(repo)
        c.chooseAvatar(2)
        c.beginPhoto()
        assertTrue(c.state.value.processing)
        c.photoRefused()
        assertTrue(c.state.value.photoRefused)
        assertFalse(c.state.value.processing)
        assertEquals(2, c.state.value.avatarIndex)
    }

    // REQ-PRD-3 R23: an open photo is not the picture yet, and Save waits only while it opens.
    @Test fun `an opened photo changes nothing until its part is ready`() {
        val c = FriendFormController(repo, Friend("k", "Ken", avatarIndex = 2))
        c.beginPhoto()
        c.photoOpened()
        assertFalse(c.state.value.processing)
        assertEquals(2, c.state.value.avatarIndex)
        assertNull(c.state.value.newPhoto)
        assertFalse(c.state.value.canSave)
    }

    // REQ-PRD-3 R23: a newer choice ends the wait for a photo.
    @Test fun `an avatar or no picture chosen while a photo opens ends the wait`() {
        listOf<FriendFormController.() -> Unit>({ chooseAvatar(3) }, { removePicture() }).forEach { choose ->
            val c = FriendFormController(repo)
            c.beginPhoto()
            c.choose()
            assertFalse(c.state.value.processing)
        }
    }

    @Test fun `a refusal is forgotten once seen`() {
        val c = FriendFormController(repo)
        c.beginPhoto()
        c.photoRefused()
        c.refusalSeen()
        assertFalse(c.state.value.photoRefused)
    }

    @Test fun `edit save is disabled until something changed and sends Keep for the photo`() =
        runTest {
            val ken = Friend("k", "Ken", hasPhoto = true)
            val c = FriendFormController(repo, ken)
            assertFalse(c.state.value.canSave)
            c.setNote("hi")
            assertTrue(c.state.value.canSave)
            c.save()
            assertEquals(PhotoChange.Keep, repo.updated!!.third)
        }

    @Test fun `removing the picture of a friend with a photo sends Remove`() =
        runTest {
            val c = FriendFormController(repo, Friend("k", "Ken", hasPhoto = true))
            c.removePicture()
            assertFalse(c.state.value.hasPicture)
            c.save()
            assertEquals(PhotoChange.Remove, repo.updated!!.third)
        }

    // REQ-PRD-3 R22, C25
    @Test fun `someone only a split names becomes a friend when saved, not before`() =
        runTest {
            val c = FriendFormController(repo, Friend("", "Person 2"), recordCount = 1, saved = false)
            c.updateFriends(listOf(Friend("1", "Aiko")))
            assertFalse(c.state.value.canSave)
            c.setName("aiko")
            assertNull(c.save())
            assertEquals(emptyList(), repo.ensured)
            c.setName("Mir")
            assertIs<FriendFormOutcome.Saved>(c.save())
            assertEquals(listOf("Person 2"), repo.ensured)
            assertEquals("e", repo.updated!!.first)
            assertEquals("Mir", repo.updated!!.second.name)
            // Their own stored name arriving afterwards is not a taken one.
            c.updateFriends(listOf(Friend("e", "Mir")))
            assertEquals(emptyMap(), c.state.value.errors)
        }

    @Test fun `delete reports a block when records exist`() =
        runTest {
            repo.deleteResult = FriendDeleteResult.HasRecords(2)
            val c = FriendFormController(repo, Friend("k", "Ken"))
            assertEquals(FriendFormOutcome.Blocked, c.delete())
            assertEquals(2, c.state.value.recordCount)
            assertFalse(c.state.value.deleted)
        }

    @Test fun `limits cut input one past the maximum so the error can show`() {
        val c = FriendFormController(repo)
        c.setName("a".repeat(100))
        assertEquals(FriendRules.NAME_MAX + 1, c.state.value.name.length)
        assertEquals(FriendError.NAME_TOO_LONG, c.state.value.errors[FriendField.NAME])
    }

    // REQ-PRD-3 R27, C33: the avatar the form opens with is the one that is saved.
    @Test fun `a new friend starts with its avatar and keeps it while it is filled in`() =
        runTest {
            val c = FriendFormController(repo, blank = FriendFormSnapshot(avatarIndex = 7))
            assertEquals(7, c.state.value.avatarIndex)
            c.setName("Aiko")
            c.updateFriends(listOf(Friend("1", "Ben", avatarIndex = 7)))
            assertEquals(7, c.state.value.avatarIndex)
            c.save()
            assertEquals(7, repo.created!!.first.avatarIndex)
        }

    @Test fun `a removed picture stays removed`() =
        runTest {
            val c = FriendFormController(repo, blank = FriendFormSnapshot(avatarIndex = 7))
            c.setName("Aiko")
            c.removePicture()
            c.save()
            assertNull(repo.created!!.first.avatarIndex)
        }
}
