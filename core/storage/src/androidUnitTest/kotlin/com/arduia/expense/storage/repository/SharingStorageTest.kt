package com.arduia.expense.storage.repository

import com.arduia.expense.data.BackupEntries
import com.arduia.expense.data.DataKind
import com.arduia.expense.data.FriendDraft
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

/** REQ-PRD-6 C29: what is shared and received survives a backup, its keys only one with a password. */
class SharingStorageTest {
    private fun FullPhone.receive(
        id: String = "from-ken",
        person: String? = "k1",
    ) = database.receivedCostQueries.upsertReceived(id, person, "Dinner, \"late\"", "file", "key", "box", "bk", 7, "QUJD", 3, 9, "w")

    private fun FullPhone.share() {
        database.sharedWithFriendsQueries.upsertShared("dinner", SharedKinds.SPLIT, 1, "file", "key", "box", "bk", 4, 5)
        database.sharedWithFriendsQueries.upsertShared("bali", SharedKinds.PLAN, 1, "file2", "key2", null, null, 1, 0)
        database.sharedWithFriendsQueries.upsertShared("friends", SharedKinds.FRIENDS, 1, "list", "key3", "box3", "bk3", 2, 0)
        database.sharedWithFriendsQueries.upsertMember("m1", "dinner", "k1", "42", 11, 12, 1_800)
    }

    private fun FullPhone.received() = database.receivedCostQueries.selectAll().executeAsList()

    private fun FullPhone.shared() =
        database.sharedWithFriendsQueries
            .selectAllShared()
            .executeAsList()
            .associate { it.id to it.file_key }

    private fun FullPhone.members() = database.sharedWithFriendsQueries.selectAllMembers().executeAsList()

    private suspend fun FullPhone.export() = value(storage.importExportRepository.exportGrouped())

    private suspend fun FullPhone.restore(files: Map<String, String>) =
        value(storage.importExportRepository.restore(files, withSettings = false))

    private suspend fun filled() =
        FullPhone().apply {
            fill()
            database.writeFriend("k1", FriendDraft("Ken"))
            receive()
            share()
        }

    @Test
    fun aBackupWithAPasswordBringsEverythingBack() =
        runTest {
            val old = filled()
            val new = FullPhone()
            repeat(2) { new.restore(old.export()) }
            assertEquals(old.shared(), new.shared())
            val member = new.members().single()
            assertEquals(listOf("ken", "42", 11L, 12L, 1_800L), member.run { listOf(person_key, line, joined_at, paid_at, paid_cents) })
            val cost = new.received().single()
            assertEquals(
                listOf<Any?>("Dinner, \"late\"", "file", "key", "box", "bk"),
                cost.run {
                    listOf(title, file_address, file_key, box_address, box_key)
                },
            )
            assertEquals(listOf<Any?>(7L, "QUJD", 3L, 9L), cost.run { listOf(my_line, content, number, seen_at) })
            val ken =
                new.database.personQueries
                    .findByKey("ken")
                    .executeAsOne()
                    .id
            assertEquals(ken, cost.person_id)
        }

    @Test
    fun withoutAPasswordAReceivedCostIsACopy() =
        runTest {
            val new = FullPhone()
            val restored = new.restore(filled().export() - BackupEntries.ONLY_LOCKED)
            assertEquals(3, restored.added.sharedCosts, "the split, the payback and the cost from Ken")
            assertEquals("QUJD", new.received().single().content)
            assertNull(new.received().single().file_key)
            assertEquals(emptyMap(), new.shared())
        }

    @Test
    fun whatIsHereStaysAndSomethingWithoutItsCostIsLeftOut() =
        runTest {
            val phone = FullPhone()
            phone.receive(person = null)
            phone.database.receivedCostQueries.setSeen(1, "from-ken")
            val files = filled().export()
            phone.restore(files - BackupEntries.SHARED_COSTS)
            assertNull(phone.received().single().person_id)
            assertEquals(setOf("bali", "friends"), phone.shared().keys)
            assertEquals(emptyList(), phone.members())
        }

    @Test
    fun clearingSharedCostsForgetsTheirSharingAndThoseOfPlansStay() =
        runTest {
            listOf(false, true).forEach { inCloudToo ->
                val phone = filled()
                val clearing = phone.storage.clearDataRepository
                value(clearing.clear(setOf(DataKind.SHARED_COSTS), inCloudToo))
                assertEquals(setOf("bali", "friends"), phone.shared().keys)
                assertEquals(0, phone.received().size + phone.members().size)
                assertEquals(0, clearing.observeAmounts().first()[DataKind.SHARED_COSTS])
                value(clearing.clear(setOf(DataKind.PLANS), inCloudToo))
                assertEquals(setOf("friends"), phone.shared().keys)
            }
        }
}
