package com.arduia.expense.storage

import org.junit.Rule
import org.junit.rules.TemporaryFolder
import java.io.File
import java.util.concurrent.TimeUnit
import kotlin.test.Test
import kotlin.test.assertEquals

// REQ-SYNC-3 R21, C49 — the old encrypted database is kept beside the new one for 30 days.
class DatabaseCopiesTest {
    @get:Rule
    val folder = TemporaryFolder()

    private var now = System.currentTimeMillis()
    private var free = Long.MAX_VALUE
    private val database by lazy { File(folder.root, "proexpense.db").apply { writeText("old records") } }
    private val copies by lazy { DatabaseCopies(database, nowMillis = { now }, freeBytes = { free }) }

    private fun files() =
        folder.root
            .list()
            .orEmpty()
            .sorted()

    @Test
    fun theCopyHoldsTheOldDatabase_andTheDatabaseIsUntouched() {
        copies.make(6)
        assertEquals("old records", File(folder.root, "proexpense.db.before-update-from-6").readText())
        assertEquals("old records", database.readText())
    }

    @Test
    fun aFullPhoneGetsNoCopy_andGoesOn() {
        free = database.length()
        copies.make(6)
        assertEquals(listOf("proexpense.db"), files())
    }

    @Test
    fun aCopyThatCannotBeWritten_leavesNothingBehind_andGoesOn() {
        File(folder.root, "proexpense.db.copying/in the way").mkdirs()
        copies.make(6)
        assertEquals("old records", database.readText())
        assertEquals(false, File(folder.root, "proexpense.db.before-update-from-6").exists())
    }

    @Test
    fun aSecondTryReplacesTheCopyOfTheFirst() {
        copies.make(6)
        copies.make(6)
        assertEquals(2, files().size)
    }

    @Test
    fun theCopyGoesAfter30Days_notBefore() {
        copies.make(6)
        now += TimeUnit.DAYS.toMillis(30)
        copies.deleteOld()
        assertEquals(2, files().size)
        now += 5_000
        copies.deleteOld()
        assertEquals(listOf("proexpense.db"), files())
    }

    @Test
    fun clearingEverythingDeletesItAtOnce() {
        copies.make(6)
        copies.deleteAll()
        assertEquals(listOf("proexpense.db"), files())
    }
}
