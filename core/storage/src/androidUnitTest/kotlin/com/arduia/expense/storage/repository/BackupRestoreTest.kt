package com.arduia.expense.storage.repository

import app.cash.sqldelight.db.SqlDriver
import com.arduia.expense.data.DataKind
import com.arduia.expense.data.FriendDraft
import com.arduia.expense.data.LastBackup
import com.arduia.expense.data.LastBackupPlace
import com.arduia.expense.data.PhotoChange
import com.arduia.expense.data.Result
import com.arduia.expense.domain.CategoryId
import com.arduia.expense.domain.LoanId
import com.arduia.expense.domain.PersonAlias
import com.arduia.expense.domain.PlanId
import com.arduia.expense.domain.RecordId
import com.arduia.expense.storage.migration.exec
import com.arduia.expense.storage.migration.rows
import com.arduia.expense.storage.migration.text
import kotlinx.coroutines.Dispatchers.Unconfined
import kotlinx.coroutines.cancelAndJoin
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertContentEquals
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertIs
import kotlin.test.assertNull
import kotlin.test.assertTrue

/** REQ-IE-2 R4, R13 to R17 on the app's own storage. */
class BackupRestoreTest {
    private val phone = FullPhone()

    private suspend fun FullPhone.export() = value(storage.importExportRepository.exportGrouped())

    private suspend fun FullPhone.compare(files: Map<String, String>) = value(storage.importExportRepository.compare(files))

    private suspend fun FullPhone.restore(
        files: Map<String, String>,
        withSettings: Boolean = false,
    ) = value(storage.importExportRepository.restore(files, withSettings))

    private suspend fun FullPhone.amounts() = storage.clearDataRepository.observeAmounts().first()

    private suspend fun FullPhone.expense(id: String) = value(storage.financeRecordRepository.getById(RecordId(id)))

    private fun SqlDriver.content(): Map<String, List<String>> =
        rows("SELECT name FROM sqlite_master WHERE type = 'table' AND name NOT LIKE 'sqlite_%' ORDER BY name") { it.text(0) }
            .associateWith { table ->
                val columns = rows("SELECT name FROM pragma_table_info('$table')") { it.text(0) }
                rows("SELECT ${columns.joinToString(" || ' | ' || ") { "quote($it)" }} FROM $table ORDER BY 1") { it.text(0) }
            }

    // C10, C11, C13: new and deleted records are added, the ones on the phone stay as the user changed them.
    @Test
    fun `only what is not on the phone is added`() =
        runTest {
            phone.fill()
            val files = phone.export()
            val lunch = checkNotNull(phone.expense("lunch"))
            value(phone.storage.financeRecordRepository.upsert(lunch.copy(note = "changed later")))
            value(phone.storage.financeRecordRepository.delete(RecordId("on-trip")))
            value(phone.storage.loanRepository.delete(LoanId("old-loan")))

            val compared = phone.compare(files)
            assertEquals(2, compared.new.entries)
            assertEquals(1 to 1, compared.new.expenses to compared.new.loans)
            assertEquals(12, compared.alreadyHere.entries)
            assertEquals(0, compared.unreadable.entries)

            val summary = phone.restore(files)

            assertEquals(compared.new, summary.added)
            assertEquals(compared.alreadyHere, summary.alreadyHere)
            assertEquals("changed later", phone.expense("lunch")?.note)
            assertEquals(
                4_000L,
                phone
                    .expense("on-trip")
                    ?.money
                    ?.amount
                    ?.valueInCents,
            )
            assertEquals("for the bus", value(phone.storage.loanRepository.getById(LoanId("old-loan")))?.note)
            assertEquals(0, phone.compare(files).new.entries)
        }

    // C12: a plan on the phone keeps what is inside it; its missing expense comes back.
    @Test
    fun `a plan on the phone keeps its own content`() =
        runTest {
            phone.fill()
            val files = phone.export()
            val plans = phone.storage.planRepository
            value(phone.storage.planItemRepository.delete("i2"))
            value(plans.setTripCategoryPlans(FullPhone.TRIP, mapOf("pets" to 5)))
            value(phone.storage.financeRecordRepository.delete(RecordId("on-trip")))

            assertEquals(1, phone.restore(files).added.entries)

            val items =
                phone.storage.planItemRepository
                    .observe(FullPhone.TRIP)
                    .first()
            assertEquals(listOf("i1"), items.map { it.id })
            assertEquals(mapOf("pets" to 5L), value(plans.getTripCategoryPlans(FullPhone.TRIP)))
            val paid =
                phone.storage.planGroupRepository
                    .observeFundPayments(FullPhone.TRIP)
                    .first()
            assertEquals(listOf("on-trip"), paid.map { it.recordId })
        }

    @Test
    fun `a deleted plan comes back with everything inside it`() =
        runTest {
            phone.fill()
            val files = phone.export()
            value(phone.storage.planRepository.delete(FullPhone.TRIP))
            assertEquals(1, phone.compare(files).new.plans)

            phone.restore(files)

            val plan = checkNotNull(value(phone.storage.planRepository.getById(FullPhone.TRIP)))
            assertEquals("Bali" to 200L, plan.name to plan.closedAtEpochMillis)
            assertEquals(
                2,
                phone.storage.planItemRepository
                    .observe(FullPhone.TRIP)
                    .first()
                    .size,
            )
            assertEquals(
                2,
                phone.storage.planGroupRepository
                    .observeFund(FullPhone.TRIP)
                    .first()
                    .size,
            )
            assertEquals(
                2,
                phone.storage.planGroupRepository
                    .observePeople(FullPhone.TRIP)
                    .first()
                    .size,
            )
            assertEquals(1, value(phone.storage.planRepository.getRates(FullPhone.TRIP)).size)
        }

    // R14: a friend on the phone is the one with the same name, and an answer given there stays.
    @Test
    fun `friends and answers on the phone stay`() =
        runTest {
            phone.fill()
            val files = phone.export()
            val other = FullPhone()
            other.storage.seedDefaultCategories()
            value(other.storage.friendRepository.create(FriendDraft("AIKO", 1, note = "from work")))
            value(other.storage.personAliasRepository.answer(PersonAlias("aiko", "aiko s.", false)))

            other.restore(files)

            val aiko = value(other.storage.friendRepository.getAll()).single { it.key == "aiko" }
            assertEquals("AIKO" to "from work", aiko.name to aiko.note)
            assertEquals(false, aiko.hasPhoto)
            assertEquals(listOf(false), value(other.storage.personAliasRepository.getAll()).map { it.isSamePerson })
        }

    // C14: an error while any table is written leaves the database exactly as it was.
    @Test
    fun `a restore that breaks changes nothing`() =
        runTest {
            val files = FullPhone().apply { fill() }.export()
            val tables =
                listOf(
                    "category",
                    "repeat_rule",
                    "loan",
                    "split",
                    "split_share",
                    "settlement",
                    "plan",
                    "plan_item",
                    "plan_person",
                    "plan_fund_entry",
                    "plan_budget",
                    "plan_rate",
                    "person",
                    "photo",
                    "record",
                    "setting",
                )
            phone.storage.seedDefaultCategories()
            value(phone.storage.profileRepository.saveProfile("Kai", null))
            tables.forEach { table ->
                phone.driver.exec("CREATE TRIGGER broken BEFORE INSERT ON $table BEGIN SELECT RAISE(ABORT, 'full'); END")
                val before = phone.driver.content()

                assertIs<Result.Error>(phone.storage.importExportRepository.restore(files, withSettings = true), table)

                assertEquals(before, phone.driver.content(), table)
                assertEquals("Kai", value(phone.storage.profileRepository.getDisplayName()), table)
                phone.driver.exec("DROP TRIGGER broken")
            }
            assertEquals(14, phone.restore(files, withSettings = true).added.entries)
        }

    // R15: stopped before any record, up to the last one.
    @Test
    fun `a restore that is stopped changes nothing`() =
        runTest {
            val files = FullPhone().apply { fill() }.export()
            val before = phone.driver.content()
            val restore = BackupRestore(phone.database, phone.storage.appMetaStore, null)
            var records = 0
            restore.restore(files, withSettings = false) { records++ }
            assertTrue(records > 14)

            val other = FullPhone()
            for (stopAt in 1..records) {
                var written = 0
                assertFailsWith<Stopped> {
                    BackupRestore(other.database, other.storage.appMetaStore, null).restore(files, withSettings = stopAt % 2 == 0) {
                        if (++written == stopAt) throw Stopped()
                    }
                }
                assertEquals(before.filterKeys { it != "sync_clock" }, other.driver.content().filterKeys { it != "sync_clock" })
            }
        }

    @Test
    fun `a cancelled caller stops the restore`() =
        runTest {
            val files = FullPhone().apply { fill() }.export()
            val job =
                launch(Unconfined) {
                    kotlinx.coroutines.currentCoroutineContext()[kotlinx.coroutines.Job]?.cancel()
                    phone.storage.importExportRepository.restore(files, withSettings = false)
                }
            job.cancelAndJoin()
            assertEquals(0, phone.amounts()[DataKind.EXPENSES])
        }

    // Too late to stop: everything is in, and that is said.
    @Test
    fun `a caller cancelled after the last record gets the result`() =
        runTest {
            val files = FullPhone().apply { fill() }.export()
            var result: Result<*>? = null
            lateinit var job: kotlinx.coroutines.Job
            phone.database.recordQueries
                .selectAllRecords()
                .addListener { job.cancel() }
            job = launch { result = phone.storage.importExportRepository.restore(files, withSettings = false) }
            job.join()
            assertTrue(job.isCancelled)
            assertIs<Result.Success<*>>(result)
            assertTrue(phone.amounts()[DataKind.EXPENSES] > 0)
        }

    // C15
    @Test
    fun `rows that cannot be read are counted by kind and the rest is restored`() =
        runTest {
            val files =
                FullPhone().apply { fill() }.export().mapValues { (name, csv) ->
                    if (name in listOf("settings.csv", "profile.csv")) csv else "$csv\n\"broken\""
                }
            val unreadable = phone.compare(files).unreadable
            assertEquals(1, unreadable.expenses)
            assertEquals(1, unreadable.repeatingBills)
            assertEquals(7, unreadable.plans, "the plan and the six files of its content")
            assertEquals(1, unreadable.loans)
            assertEquals(2, unreadable.sharedCosts)
            assertEquals(3, unreadable.friends, "the friend, a picture and an answer")
            assertEquals(1, unreadable.categories)
            assertEquals(14, phone.restore(files).added.entries)
        }

    // R16: order and names of the built-in categories follow the settings switch.
    @Test
    fun `built-in categories change only with the settings`() =
        runTest {
            val old = FullPhone().apply { fill() }
            val categories = value(old.storage.categoryRepository.getAll())
            value(old.storage.categoryRepository.reorder(categories.map { it.id }.reversed()))
            val files = old.export()
            phone.storage.seedDefaultCategories()

            suspend fun order() = value(phone.storage.categoryRepository.getAll()).map { it.id }.filterNot { it == CategoryId("pets") }
            val before = order()
            val summary = phone.restore(files)
            assertEquals(1, summary.added.categories)
            assertEquals(before, order())

            phone.restore(files, withSettings = true)
            assertEquals(categories.map { it.id }.reversed().filterNot { it == CategoryId("pets") }, order())
        }

    @Test
    fun `a stopped or finished bill on the phone stays stopped`() =
        runTest {
            phone.fill()
            val files = phone.export()
            value(phone.storage.repeatRuleRepository.stop(FullPhone.RENT.id))
            assertEquals(0, phone.restore(files).added.repeatingBills)
            assertEquals(0, phone.amounts()[DataKind.REPEATING_BILLS])
        }

    @Test
    fun `a picture of a new friend comes back`() =
        runTest {
            phone.fill()
            val files = phone.export()
            val other = FullPhone()
            other.restore(files)
            val friends = other.storage.friendRepository
            val aiko = value(friends.getAll()).single { it.key == "aiko" }
            assertContentEquals(byteArrayOf(9, 8, 7), value(friends.photo(aiko.id)))
            value(friends.update(aiko.id, FriendDraft("Aiko"), PhotoChange.Remove))
            other.restore(files)
            assertNull(value(friends.photo(aiko.id)))
        }

    // R4, C7, C20
    @Test
    fun `the last backup is kept until it is forgotten and does not count as a change`() =
        runTest {
            phone.fill()
            val store = phone.storage.lastBackupStore
            val clearing = phone.storage.clearDataRepository
            assertNull(store.observe().first())
            val version = clearing.observeVersion().first()
            val last = LastBackup(1_000, 14, LastBackupPlace.DRIVE, version)

            value(store.save(last))
            assertEquals(last, store.observe().first())
            assertEquals(version, clearing.observeVersion().first())
            assertTrue(phone.export().values.none { version in it }, "never in a backup")

            value(phone.storage.planRepository.upsert(phone.plan(PlanId("other"), "Oslo")))
            assertTrue(version != clearing.observeVersion().first())
            phone.storage.appMetaStore.update { it.copy(themeMode = "dark") }
            assertEquals(last, store.observe().first())

            value(store.forget())
            assertNull(store.observe().first())
        }

    private class Stopped : RuntimeException()
}
