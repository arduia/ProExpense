package com.arduia.expense.storage.repository

import app.cash.sqldelight.db.SqlDriver
import com.arduia.expense.data.CloudRecords
import com.arduia.expense.data.DataAmounts
import com.arduia.expense.data.DataKind
import com.arduia.expense.data.FriendDraft
import com.arduia.expense.data.Result
import com.arduia.expense.data.StartOver
import com.arduia.expense.domain.PersonAlias
import com.arduia.expense.domain.ProfilePicture
import com.arduia.expense.storage.migration.rows
import com.arduia.expense.storage.migration.text
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertIs
import kotlin.test.assertNotEquals
import kotlin.test.assertTrue

/** REQ-MORE-5 R1, R2, R7, R11 and R12 on the app's own storage. */
class StartOverStorageTest {
    private val phone = FullPhone()
    private val clearing get() = phone.storage.clearDataRepository

    private suspend fun amounts() = clearing.observeAmounts().first()

    private suspend fun version() = clearing.observeVersion().first()

    private fun SqlDriver.tables() =
        rows("SELECT name FROM sqlite_master WHERE type = 'table' AND name NOT LIKE 'sqlite_%' ORDER BY name") { it.text(0) }

    private fun SqlDriver.content(): Map<String, List<String>> =
        tables().associateWith { table ->
            val columns = rows("SELECT name FROM pragma_table_info('$table')") { it.text(0) } - setOf("phone_id", "last", "seen")
            rows("SELECT ${columns.joinToString(" || ' | ' || ") { "quote($it)" }} FROM $table ORDER BY 1") { it.text(0) }
        }

    /** What a synced phone knows of its copy, and a question that was answered. */
    private fun fillTheRest() {
        listOf(
            "INSERT INTO sync_file(file_id, owner, segment) VALUES ('f', 'o', '2026-05')",
            "INSERT INTO sync_unknown(table_name, id, changed_at, changed_by, body) VALUES ('t', 'i', 1, 'b', 'x')",
            "INSERT INTO sync_phone(id, name) VALUES ('p', 'Pixel 7')",
            "INSERT INTO duplicate_answer(id, record_a, record_b) VALUES ('q', 'lunch', 'on-trip')",
            "INSERT INTO account(id) VALUES ('mine')",
            "INSERT INTO account_key(public_key, account_id) VALUES ('k', 'mine')",
            "INSERT INTO friend_account(id, account_id) SELECT min(id), 'theirs' FROM person WHERE is_friend = 1",
            "INSERT INTO shared_cost(id) VALUES ('dinner')",
            "INSERT INTO shared_member(id, shared_cost_id, person_id) VALUES ('m', 'dinner', 'me')",
            "INSERT INTO received_cost(id) VALUES ('from-ken')",
        ).forEach { phone.driver.execute(null, it, 0) }
    }

    // R12, C2: a new table that Start over forgets fails here; one that this test does not fill fails before that.
    @Test
    fun `starting over leaves the database like a new one`() =
        runTest {
            phone.fill()
            fillTheRest()
            value(phone.storage.personAliasRepository.answer(PersonAlias("aiko", "sam loan", false)))
            phone.storage.appMetaStore.update {
                it.copy(
                    pinHash = "hash",
                    securityAnswerHash = "a",
                    securityQuestionId = "q",
                    onboardingCompleted = true,
                    languageTag = "th",
                )
            }
            val filled = phone.driver.content()
            assertEquals(emptyList(), filled.filterValues { it.isEmpty() }.keys.toList())

            value(clearing.clearAll())

            val fresh = FullPhone()
            fresh.storage.seedDefaultCategories()
            fresh.storage.appMetaStore.update { it }
            assertEquals(fresh.driver.content(), phone.driver.content())
        }

    // R11, C10
    @Test
    fun `an error in the middle leaves everything as it was`() =
        runTest {
            phone.fill()
            val before = phone.driver.content()
            phone.driver.execute(null, "CREATE TRIGGER broken BEFORE DELETE ON category BEGIN SELECT RAISE(ABORT, 'full'); END", 0)
            assertIs<Result.Error>(clearing.clearAll())
            assertEquals(before, phone.driver.content())

            phone.driver.execute(null, "CREATE TRIGGER broken2 BEFORE UPDATE ON loan BEGIN SELECT RAISE(ABORT, 'full'); END", 0)
            listOf(false, true).forEach { inCloudToo ->
                assertIs<Result.Error>(clearing.clear(setOf(DataKind.EXPENSES, DataKind.LOANS), inCloudToo))
                assertEquals(before, phone.driver.content())
            }
        }

    // R1, R2, C1: every choice empties its own amount and no other, on this phone alone and in Drive too (R24, C23).
    @Test
    fun `each choice removes exactly what it names`() =
        runTest {
            listOf(false, true).forEach { inCloudToo ->
                DataKind.entries.forEach { kind -> assertRemovesOnly(kind, inCloudToo) }
            }
        }

    private suspend fun assertRemovesOnly(
        kind: DataKind,
        inCloudToo: Boolean,
    ) {
        val one = FullPhone().apply { fill() }
        val repository = one.storage.clearDataRepository
        val before = repository.observeAmounts().first()
        assertTrue(before[kind] > 0, "$kind")

        value(repository.clear(setOf(kind), inCloudToo))

        val left = before.copy(kinds = before.kinds + (kind to 0))
        val expected =
            when (kind) {
                DataKind.EXPENSES -> left.copy(firstExpenseAt = null, lastExpenseAt = null)
                DataKind.PLANS -> left.copy(trips = 0, groups = 0)
                DataKind.SHARED_COSTS -> left.copy(paybacks = 0)
                else -> left
            }
        assertEquals(expected, repository.observeAmounts().first(), "$kind, in the cloud too: $inCloudToo")
        val searches = if (kind == DataKind.EXPENSES) emptyList() else listOf("rent")
        assertEquals(
            searches,
            one.storage.recentSearchRepository
                .observe()
                .first(),
        )
    }

    // R24: the tables behind a choice hold nothing but deletions, all of them this phone's to send.
    @Test
    fun `clearing in the cloud too leaves deletions for the next sync`() =
        runTest {
            phone.fill()

            fun phoneId() =
                phone.database.syncQueries
                    .selectClock()
                    .executeAsOne()
                    .phone_id
            val me = phoneId()

            value(clearing.clear(DataKind.entries.toSet(), inCloudToo = true))

            assertEquals(me, phoneId())
            val cleared =
                "record plan plan_item plan_person plan_fund_entry plan_budget plan_rate " +
                    "loan split split_share settlement repeat_rule person_distinct duplicate_answer"
            cleared.split(" ").forEach { table ->
                val alive = "deleted_at IS NULL OR changed_by <> '$me'"
                assertEquals(emptyList(), phone.driver.rows("SELECT id FROM $table WHERE $alive") { it.text(0) }, table)
            }
            assertEquals(emptyList(), phone.driver.rows("SELECT id FROM person WHERE merged_into IS NOT NULL") { it.text(0) })
            val words = "SELECT coalesce(note, '') FROM record UNION SELECT name FROM plan UNION SELECT title FROM split"
            assertEquals(listOf(""), phone.driver.rows(words) { it.text(0) })
        }

    // R24, R27: a backup made before brings everything back, although the entries count as deleted.
    @Test
    fun `an import after clearing in the cloud too brings everything back`() =
        runTest {
            phone.fill()
            val before = amounts()
            val importExport = phone.storage.importExportRepository
            val backup = value(importExport.exportGrouped())

            value(clearing.clear(DataKind.entries.toSet(), inCloudToo = true))
            assertTrue(DataKind.entries.all { amounts()[it] == 0 })
            value(importExport.restore(backup, withSettings = false))

            assertEquals(before, amounts())
        }

    // R1: what the choices count is what an export writes.
    @Test
    fun `the amounts are the ones of the file`() =
        runTest {
            phone.fill()
            val inFile =
                value(phone.storage.importExportRepository.compare(value(phone.storage.importExportRepository.exportGrouped()))).alreadyHere
            val amounts = amounts()
            assertEquals(inFile.expenses, amounts[DataKind.EXPENSES])
            assertEquals(inFile.repeatingBills, amounts[DataKind.REPEATING_BILLS])
            assertEquals(inFile.plans, amounts[DataKind.PLANS])
            assertEquals(inFile.loans, amounts[DataKind.LOANS])
            assertEquals(inFile.sharedCosts, amounts[DataKind.SHARED_COSTS])
            assertEquals(inFile.friends, amounts.friends)
            assertEquals(inFile.categories, amounts.categories)
        }

    // A large phone: everything is counted, exported and cleared.
    @Test
    fun `ten thousand entries are cleared and restored`() =
        runTest {
            phone.fill()
            val before = amounts()[DataKind.EXPENSES]
            val columns = phone.driver.rows("SELECT name FROM pragma_table_info('record') WHERE name != 'id'") { it.text(0) }
            val sql =
                """
                WITH RECURSIVE n(i) AS (SELECT 1 UNION ALL SELECT i + 1 FROM n WHERE i < 10000)
                INSERT INTO record(id, ${columns.joinToString()})
                SELECT 'more-' || i, ${columns.joinToString()} FROM record, n WHERE id = 'lunch'
                """.trimIndent()
            phone.driver.execute(null, sql, 0)
            assertEquals(before + 10_000, amounts()[DataKind.EXPENSES])

            val importExport = phone.storage.importExportRepository
            val backup = value(importExport.exportGrouped())
            assertEquals(before + 10_000, value(importExport.compare(backup)).alreadyHere.expenses)

            value(clearing.clear(setOf(DataKind.EXPENSES)))
            assertEquals(0, amounts()[DataKind.EXPENSES])
            assertTrue(amounts()[DataKind.LOANS] > 0)
            assertEquals(before + 10_000, value(importExport.compare(backup)).new.expenses)
            value(importExport.restore(backup, withSettings = false))
            assertEquals(before + 10_000, amounts()[DataKind.EXPENSES])
        }

    // R9, C8
    @Test
    fun `a new phone has nothing recorded, one with a friend has`() =
        runTest {
            phone.storage.seedDefaultCategories()
            assertTrue(amounts().isNothingRecorded)
            value(phone.storage.friendRepository.create(FriendDraft("Aiko", 3, null, null, null), null))
            assertFalse(amounts().isNothingRecorded)
            assertFalse(DataAmounts(mapOf(DataKind.LOANS to 1)).isNothingRecorded)
        }

    // R7, C6
    @Test
    fun `every change of what a backup holds gives another version`() =
        runTest {
            phone.fill()

            suspend fun assertChanges(
                what: String,
                change: suspend () -> Unit,
            ) {
                val before = version()
                assertEquals(before, version())
                change()
                assertNotEquals(before, version(), what)
            }
            val storage = phone.storage
            assertChanges("entry") { value(storage.planRepository.upsert(phone.plan(FullPhone.TRIP, "Lombok"))) }
            assertChanges("received") { phone.database.syncQueries.raiseSeen(Long.MAX_VALUE / 2) }
            assertChanges("budget") { storage.appMetaStore.update { it.copy(monthlyBudgetCents = 1) } }
            assertChanges("currency") { storage.appMetaStore.update { it.copy(homeCurrencyCode = "JPY") } }
            assertChanges("name") { value(storage.profileRepository.saveProfile("May", null)) }
            assertChanges("picture") { value(storage.profileRepository.saveProfile("May", ProfilePicture.Avatar(4))) }
        }

    // R12: the values in front of the database, also the ones held in memory.
    @Test
    fun `starting over empties the store in front of the database`() =
        runTest {
            val storage = phone.storage
            value(storage.profileRepository.setOnboardingComplete())
            value(storage.profileRepository.setDisplayName("Maya"))
            value(storage.localeRepository.setLanguageTag("th"))
            storage.connectivityModeRepository.setOffline(true)
            storage.syncStatusRepository.setAuto(false)
            storage.syncStatusRepository.recordSuccess(1, 1, 5, 0)
            phone.keyValues.putString("lock_during_update", "3,")
            var accountGoneFirst = false
            val cloud =
                object : CloudRecords {
                    override suspend fun isOn() = false

                    override suspend fun hasAccount() = true

                    override suspend fun turnOff() = Unit

                    override suspend fun removeAccount() {
                        assertTrue(storage.startOverMark.isSet)
                        accountGoneFirst = value(storage.profileRepository.getDisplayName()) == "Maya"
                    }
                }

            value(StartOver(clearing, cloud, listOf(storage.keyValueData), storage.startOverMark)())

            assertTrue(accountGoneFirst)
            assertEquals(emptyMap(), phone.keyValues.values)
            assertFalse(storage.connectivityModeRepository.offline.value)
            assertTrue(storage.syncStatusRepository.status.value.autoEnabled)
            assertFalse(value(storage.profileRepository.isOnboardingComplete()))
        }
}
