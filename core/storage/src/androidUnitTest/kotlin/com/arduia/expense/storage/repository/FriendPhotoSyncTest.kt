package com.arduia.expense.storage.repository

import com.arduia.expense.data.FriendDraft
import com.arduia.expense.data.FriendSaveResult
import com.arduia.expense.data.PhotoChange
import com.arduia.expense.data.Result
import kotlinx.coroutines.Dispatchers.Unconfined
import kotlinx.coroutines.flow.toList
import kotlinx.coroutines.launch
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertContentEquals
import kotlin.test.assertEquals
import kotlin.test.assertIs
import kotlin.test.assertNull
import kotlin.test.assertTrue

/** REQ-SYNC-3 R43, C75 to C77: friend photos on every phone, without sending them with anything else. */
class FriendPhotoSyncTest {
    private val drive = RowDrive()
    private val a = Phone("a")
    private val b = Phone("b")

    // Every byte value, also the ones that are no text.
    private val face = ByteArray(300) { it.toByte() }
    private val other = byteArrayOf(0, 9, -1)

    private class Phone(
        id: String,
    ) {
        val rows = RowPhone(id)
        val friends = SqlDelightFriendRepository(rows.database, Unconfined)

        fun add(
            name: String,
            photo: ByteArray?,
        ): String = assertIs<FriendSaveResult.Saved>(done(runBlocking { friends.create(FriendDraft(name), photo) })).friend.id

        fun change(
            id: String,
            name: String,
            photo: PhotoChange,
        ) = done(runBlocking { friends.update(id, FriendDraft(name), photo) })

        fun photo(id: String) = done(runBlocking { friends.photo(id) })

        fun hasPhoto(id: String) = done(runBlocking { friends.getById(id) })?.hasPhoto

        fun <T> done(result: Result<T>): T = assertIs<Result.Success<T>>(result, result.toString()).data
    }

    private fun sync(vararg phones: Phone) = settleAll(drive, *phones.map { it.rows }.toTypedArray())

    private fun uploadsOf(change: () -> Unit): Int {
        drive.uploads = 0
        change()
        sync(a, b)
        return drive.uploads
    }

    // C75
    @Test
    fun `a photo reaches the other phone, and so do a new one and its removal`() {
        val id = a.add("Aiko", face)
        sync(a, b)
        assertContentEquals(face, b.photo(id))
        assertEquals(true, b.hasPhoto(id))

        b.change(id, "Aiko", PhotoChange.Set(other))
        sync(a, b)
        assertContentEquals(other, a.photo(id))

        a.change(id, "Aiko", PhotoChange.Remove)
        sync(a, b)
        assertNull(b.photo(id))
        assertEquals(false, b.hasPhoto(id))
        assertEquals(a.rows.content(), b.rows.content())
        assertTrue(drive.files.values.none { file -> file.second.any { "jpeg" in it } }, "a removed photo is not kept in Drive")
    }

    // C76
    @Test
    fun `each photo is a file of its own and nothing else sends it again`() {
        val ids = listOf("Aiko", "Ben", "Chan").map { a.add(it, face) }
        a.rows.expense("lunch")
        sync(a, b)
        val holders = drive.files.values.filter { file -> file.second.any { "jpeg" in it } }
        assertEquals(listOf(1, 1, 1), holders.map { it.second.size })

        assertEquals(1, uploadsOf { a.rows.expense("tea") })
        assertEquals(1, uploadsOf { a.change(ids[0], "Aiko", PhotoChange.Set(other)) })
        assertEquals(0, uploadsOf { a.change(ids[0], "Aiko", PhotoChange.Keep) })
        assertEquals(1, uploadsOf { a.change(ids[1], "Benjamin", PhotoChange.Keep) })
    }

    // C76: base and months first, so that a new phone shows the records before it loads pictures.
    @Test
    fun `photos are sent last`() {
        a.add("Aiko", face)
        a.rows.expense("lunch")
        val segments =
            runBlocking {
                a.rows.sync.settle()
                a.rows.sync.segmentsToSend()
            }
        assertEquals(listOf("base", "2026-12"), segments.dropLast(1))
        assertTrue(segments.last().startsWith("photo-"))
    }

    // C75
    @Test
    fun `deleting a friend deletes the photo everywhere`() {
        val id = a.add("Aiko", face)
        sync(a, b)
        b.done(runBlocking { b.friends.delete(id) })
        sync(a, b)
        assertEquals("0", a.rows.value("SELECT count(*) FROM photo WHERE jpeg IS NOT NULL"))
    }

    // C75: the same friend added on two phones.
    @Test
    fun `friends that are joined share the photo, and a removed one does not come back`() {
        a.add("Aiko", face)
        b.add("aiko", null)
        sync(a, b)
        val kept = b.done(runBlocking { b.friends.getAll() }).single().id
        assertContentEquals(face, a.photo(kept))
        assertContentEquals(face, b.photo(kept))

        b.change(kept, "Aiko", PhotoChange.Remove)
        sync(a, b)
        b.done(runBlocking { b.friends.linkAll() })
        sync(a, b)
        assertNull(a.photo(kept))
        assertNull(b.photo(kept))
    }

    // C75, R18
    @Test
    fun `clearing one phone leaves the photos of the others`() {
        val id = a.add("Aiko", face)
        sync(a, b)
        a.done(runBlocking { SqlDelightClearDataRepository(a.rows.database, Unconfined).clearAll() })
        assertEquals("0", a.rows.value("SELECT count(*) FROM photo"))
        sync(a, b)
        assertContentEquals(face, b.photo(id))
        assertContentEquals(face, a.photo(id))
    }

    // C75: a picture on screen is loaded again.
    @Test
    fun `an open screen hears of a photo from another phone`() =
        runTest {
            val id = a.add("Aiko", face)
            sync(a, b)
            val seen = mutableListOf<Long>()
            val job = launch(Unconfined) { b.friends.observePhotoVersion().toList(seen) }
            a.change(id, "Aiko", PhotoChange.Set(other))
            sync(a, b)
            job.cancel()
            assertEquals(2, seen.distinct().size)
        }

    // C78: every kind of change tells the automatic sync.
    @Test
    fun `a photo is a change to send`() =
        runTest {
            val id = a.add("Aiko", null)
            sync(a)
            assertEquals(false, a.rows.sync.hasSomethingToSend())
            val seen = mutableListOf<Long>()
            val job =
                launch(Unconfined) {
                    a.rows.sync
                        .observeChanges()
                        .toList(seen)
                }
            a.change(id, "Aiko", PhotoChange.Set(face))
            job.cancel()
            assertEquals(2, seen.distinct().size)
            assertEquals(true, a.rows.sync.hasSomethingToSend())
        }

    // C78: rows from before an update have no owner yet and move no clock.
    @Test
    fun `what an update left to send is something to send`() =
        runTest {
            sync(a)
            a.rows.database.settingQueries
                .offerSetting("home_currency", "THB")
            assertTrue(
                a.rows.sync
                    .segmentsToSend()
                    .isEmpty(),
            )
            assertEquals(true, a.rows.sync.hasSomethingToSend())
            sync(a)
            assertEquals(false, a.rows.sync.hasSomethingToSend())
        }
}
