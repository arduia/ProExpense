package com.arduia.expense.storage.repository

import com.arduia.expense.data.FriendDraft
import com.arduia.expense.data.FriendSaveResult
import com.arduia.expense.data.Result
import com.arduia.expense.storage.db.ProExpenseDatabase
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.test.runTest
import org.junit.Test
import kotlin.test.assertContentEquals
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue

// REQ-PRD-3 R12 (export/import carries friends and pictures), R13 (sync carries friends, never pictures).
class FriendSyncAndExportTest {
    private class Phone {
        val db: ProExpenseDatabase = inMemoryDatabase()
        val records =
            SqlDelightFinanceRecordRepository(
                queries = db.financeRecordQueries,
                eventQueries = db.eventQueries,
                tombstoneQueries = db.financeRecordTombstoneQueries,
                dispatcher = Dispatchers.Unconfined,
            )
        val debts = SqlDelightDebtRepository(db.debtQueries, records, Dispatchers.Unconfined)
        val shared = SqlDelightSharedCostRepository(db.sharedCostQueries, records, Dispatchers.Unconfined)
        val settlements = SqlDelightSettlementRepository(db.settlementQueries, Dispatchers.Unconfined)
        val aliases = SqlDelightPersonAliasRepository(db.personAliasQueries, Dispatchers.Unconfined)
        val friends = SqlDelightFriendRepository(db, Dispatchers.Unconfined)
        val sync = SqlDelightSyncDataRepository(db, records, debts, shared, settlements, aliases, Dispatchers.Unconfined)
        val files =
            SqlDelightImportExportRepository(
                records,
                SqlDelightEventRepository(db.eventQueries, dispatcher = Dispatchers.Unconfined),
                debts,
                shared,
                friendRepository = friends,
                dispatcher = Dispatchers.Unconfined,
            )

        suspend fun syncWith(drive: MutableMap<String, String>) {
            sync.mergeRemote(drive)
            drive.clear()
            drive.putAll((sync.exportFiles() as Result.Success).data)
        }
    }

    private fun <T> ok(r: Result<T>): T = (r as Result.Success).data

    @Test
    fun `sync carries a friend's details to another phone but never the picture`() =
        runTest {
            val a = Phone()
            val b = Phone()
            val drive = mutableMapOf<String, String>()
            val saved =
                ok(
                    a.friends.create(FriendDraft("Aiko", 3, "0812", null, "classmate"), byteArrayOf(1, 2, 3)),
                ) as FriendSaveResult.Saved
            a.syncWith(drive)
            b.syncWith(drive)

            val got = ok(b.friends.getAll()).single()
            assertEquals("Aiko", got.name)
            assertEquals("classmate", got.note)
            assertEquals(3, got.avatarIndex)
            assertFalse(got.hasPhoto)
            assertNull(ok(b.friends.photo(saved.friend.id)))
            assertFalse(drive.values.any { it.contains("jpeg") })
        }

    @Test
    fun `two phones that added the same name converge on one friend`() =
        runTest {
            val a = Phone()
            val b = Phone()
            val drive = mutableMapOf<String, String>()
            ok(a.friends.create(FriendDraft("Aiko")))
            ok(b.friends.create(FriendDraft("aiko", phone = "0812")))
            a.syncWith(drive)
            b.syncWith(drive)
            a.syncWith(drive)

            assertEquals(1, ok(a.friends.getAll()).size)
            assertEquals(1, ok(b.friends.getAll()).size)
            assertEquals(ok(a.friends.getAll()).single().id, ok(b.friends.getAll()).single().id)
        }

    @Test
    fun `a deleted friend is removed on the other phone`() =
        runTest {
            val a = Phone()
            val b = Phone()
            val drive = mutableMapOf<String, String>()
            val saved = (ok(a.friends.create(FriendDraft("Aiko"))) as FriendSaveResult.Saved).friend
            a.syncWith(drive)
            b.syncWith(drive)
            Thread.sleep(5)
            a.friends.delete(saved.id)
            a.syncWith(drive)
            b.syncWith(drive)

            assertTrue(ok(b.friends.getAll()).isEmpty())
        }

    @Test
    fun `export then import restores friends with their details and pictures`() =
        runTest {
            val a = Phone()
            val b = Phone()
            ok(a.friends.create(FriendDraft("Aiko", 5, "0812", "a@b.co", "note"), byteArrayOf(9, 8, 7)))
            ok(a.friends.create(FriendDraft("Sam")))
            val files = ok(a.files.exportGrouped())
            assertNotNull(files["friends.csv"])
            assertNotNull(files["friend_photos.csv"])

            b.files.importPeopleData(files)

            val aiko = ok(b.friends.getAll()).first { it.name == "Aiko" }
            assertEquals("a@b.co", aiko.email)
            assertEquals(5, aiko.avatarIndex)
            assertContentEquals(byteArrayOf(9, 8, 7), ok(b.friends.photo(aiko.id)))
            assertEquals(2, ok(b.friends.getAll()).size)
        }

    @Test
    fun `importing a friend that already exists updates it instead of duplicating`() =
        runTest {
            val a = Phone()
            ok(a.friends.create(FriendDraft("Aiko")))
            val files = ok(a.files.exportGrouped())
            a.files.importPeopleData(files)
            assertEquals(1, ok(a.friends.getAll()).size)
        }
}
