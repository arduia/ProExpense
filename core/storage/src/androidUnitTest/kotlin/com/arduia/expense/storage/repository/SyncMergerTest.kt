package com.arduia.expense.storage.repository

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

private fun table(vararg rows: Pair<String, Long>) =
    SyncTable(
        header = "id,value,updated_at",
        rows = rows.associate { (id, stamp) -> id to SyncRow(id, stamp, "\"$id\",\"v$stamp\",\"$stamp\"") },
    )

private fun merge(
    local: SyncTable,
    remote: SyncTable,
    localDeletions: List<SyncDeletion> = emptyList(),
    remoteDeletions: List<SyncDeletion> = emptyList(),
) = SyncMerger.merge(
    local = mapOf(SyncFiles.LOANS to local),
    remote = mapOf(SyncFiles.LOANS to remote),
    localDeletions = localDeletions,
    remoteDeletions = remoteDeletions,
)

// REQ-SYNC-1 R3 (newest wins, Drive wins ties), R4 (deletions), R5 (records without a time count as oldest).
class SyncMergerTest {
    @Test
    fun theNewerCopyWins() {
        val out = merge(table("a" to 10L), table("a" to 20L))
        assertEquals(listOf("a"), out.applyRows.getValue(SyncFiles.LOANS).map { it.id })
        assertEquals(1, out.received)
        assertEquals(0, out.toSend)
    }

    @Test
    fun theLocalCopyWinsWhenNewerAndIsSent() {
        val out = merge(table("a" to 30L), table("a" to 20L))
        assertTrue(out.applyRows.isEmpty())
        assertEquals(1, out.toSend)
    }

    @Test
    fun aTieGoesToDrive() {
        val local = SyncTable("id,value,updated_at", mapOf("a" to SyncRow("a", 5, "\"a\",\"local\",\"5\"")))
        val remote = SyncTable("id,value,updated_at", mapOf("a" to SyncRow("a", 5, "\"a\",\"remote\",\"5\"")))
        val out = merge(local, remote)
        assertEquals(
            "\"a\",\"remote\",\"5\"",
            out.applyRows
                .getValue(SyncFiles.LOANS)
                .single()
                .line,
        )
    }

    @Test
    fun recordsOnOnlyOneSideAreCarriedToTheOther() {
        val out = merge(table("l" to 1L), table("r" to 1L))
        assertEquals(listOf("r"), out.applyRows.getValue(SyncFiles.LOANS).map { it.id })
        assertEquals(1, out.toSend)
    }

    @Test
    fun aNewerRemoteDeletionRemovesTheLocalRecord() {
        val out = merge(table("a" to 10L), table(), remoteDeletions = listOf(SyncDeletion(SyncFiles.KIND_LOAN, "a", 20L)))
        assertEquals(listOf("a"), out.deleteLocal.map { it.id })
    }

    @Test
    fun aLocalEditNewerThanTheRemoteDeletionIsKept() {
        val out = merge(table("a" to 30L), table(), remoteDeletions = listOf(SyncDeletion(SyncFiles.KIND_LOAN, "a", 20L)))
        assertTrue(out.deleteLocal.isEmpty())
        assertEquals(1, out.toSend)
    }

    @Test
    fun aLocalDeletionKeepsAnOlderRemoteCopyOut() {
        val out = merge(table(), table("a" to 10L), localDeletions = listOf(SyncDeletion(SyncFiles.KIND_LOAN, "a", 20L)))
        assertTrue(out.applyRows.isEmpty())
    }

    @Test
    fun aRemoteDeletionForAnUnknownRecordIsRemembered() {
        val out = merge(table(), table(), remoteDeletions = listOf(SyncDeletion(SyncFiles.KIND_LOAN, "x", 20L)))
        assertEquals(listOf("x"), out.adoptDeletions.map { it.id })
    }

    @Test
    fun aRowWithoutAChangeTimeParsesAsOldest() {
        val table = SyncTable.parse("\"id\",\"value\"\n\"a\",\"1\"", listOf("id"))
        assertEquals(0L, table.rows.getValue("a").stamp)
    }
}
