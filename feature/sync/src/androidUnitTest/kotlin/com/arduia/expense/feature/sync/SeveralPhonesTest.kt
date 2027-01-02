package com.arduia.expense.feature.sync

import app.cash.sqldelight.db.QueryResult
import app.cash.sqldelight.driver.jdbc.sqlite.JdbcSqliteDriver
import com.arduia.expense.data.DataKind
import com.arduia.expense.data.JvmSegmentCipher
import com.arduia.expense.data.Result
import com.arduia.expense.storage.db.ProExpenseDatabase
import com.arduia.expense.storage.repository.SqlDelightClearDataRepository
import com.arduia.expense.storage.repository.SqlDelightDuplicateCheckRepository
import com.arduia.expense.storage.repository.SqlDelightSyncRowRepository
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import kotlin.random.Random
import kotlin.test.Test
import kotlin.test.assertContentEquals
import kotlin.test.assertEquals
import kotlin.test.assertIs
import kotlin.test.assertTrue

private const val DAY = 86_400_000L
private const val NOW = 1_796_500_000_000L

/** One phone with the real database, engine and encryption; only Drive and the Keystore are fakes. */
private class Phone(
    drive: FakeDrive,
    local: FakeLocalKeys = FakeLocalKeys(),
    name: String = "Pixel 9",
) {
    val driver =
        JdbcSqliteDriver(JdbcSqliteDriver.IN_MEMORY).also {
            ProExpenseDatabase.Schema.create(it)
            it.execute(null, "PRAGMA foreign_keys = ON", 0)
        }
    private val database = ProExpenseDatabase(driver)
    private val rows = SqlDelightSyncRowRepository(driver, database, Dispatchers.Unconfined)
    val people get() = database.personQueries
    val clearing = SqlDelightClearDataRepository(database, Dispatchers.Unconfined)
    val duplicates = SqlDelightDuplicateCheckRepository(database, Dispatchers.Unconfined)
    val engine =
        SyncEngine(
            { drive },
            fakeParts(rows, local = local, cipher = JvmSegmentCipher(), phoneName = name),
            FakeStatus(),
            { true },
            FakeConnectivity(),
        ) { 1L }

    init {
        run("INSERT INTO category(id, name, changed_at) VALUES ('food', 'Food', 1)")
    }

    fun run(sql: String) = driver.execute(null, sql, 0).value

    fun expense(
        id: String,
        at: Long = NOW,
        note: String = "Lunch",
    ) = run(
        "INSERT INTO record(id, category_id, amount_cents, currency_code, recorded_at, note, made_by) " +
            "VALUES ('$id', 'food', ${id.hashCode().toLong() and 0xFFFFF}, 'THB', $at, '$note', (SELECT phone_id FROM sync_clock)) " +
            "ON CONFLICT(id) DO UPDATE SET note = excluded.note, recorded_at = excluded.recorded_at, deleted_at = NULL",
    )

    fun count(from: String): Long =
        driver
            .executeQuery(
                null,
                "SELECT count(*) FROM $from",
                { QueryResult.Value(if (it.next().value) it.getLong(0) ?: 0 else 0) },
                0,
            ).value

    suspend fun sync() = assertIs<SyncOutcome.Done>(engine.sync())

    fun content(): String =
        driver
            .executeQuery(
                null,
                "SELECT group_concat(id || '|' || coalesce(note, '') || '|' || changed_at || '|' || changed_by, ';') " +
                    "FROM (SELECT * FROM record WHERE deleted_at IS NULL ORDER BY id)",
                { QueryResult.Value(if (it.next().value) it.getString(0).orEmpty() else "") },
                0,
            ).value
}

/** REQ-SYNC-3 R1, R2, R9, R30 with everything real but Drive itself. */
class SeveralPhonesTest {
    private val drive = FakeDrive()

    // R17: C19, C20
    @Test
    fun oneLunchTypedOnTwoPhones_isAskedOnBoth_andOneAnswerHoldsForBoth() =
        runTest {
            val mine = Phone(drive)
            val yours = Phone(drive, name = "Galaxy A54")
            // The same hash of the ID stands for the same amount in this test's expenses.
            mine.expense("Aa", at = NOW)
            yours.expense("BB", at = NOW + 60_000)
            repeat(2) { listOf(mine, yours).forEach { it.sync() } }

            val asked =
                listOf(mine, yours).map {
                    it.duplicates
                        .observePairs()
                        .first()
                        .single()
                }
            assertEquals(1, asked.map { it.id }.toSet().size)
            assertEquals(listOf("Pixel 9", "Galaxy A54"), asked[0].let { listOf(it.earlier.phoneName, it.later.phoneName) })
            assertEquals(listOf(true, false), asked.map { it.earlier.isThisPhone })

            assertIs<Result.Success<*>>(yours.duplicates.keepOne(asked[1]))
            listOf(yours, mine).forEach { it.sync() }
            assertEquals(yours.content(), mine.content())
            assertTrue("BB" !in mine.content() && "Aa" in mine.content())
            listOf(mine, yours).forEach {
                assertTrue(
                    it.duplicates
                        .observePairs()
                        .first()
                        .isEmpty(),
                )
            }
        }

    // REQ-MORE-5 R24, C23
    @Test
    fun clearedInDriveToo_leavesTheOtherPhone_andANewOne() =
        runTest {
            val mine = Phone(drive)
            val yours = Phone(drive)
            mine.expense("mine")
            mine.expense("old", at = NOW - 90 * DAY)
            yours.expense("yours")
            mine.run("INSERT INTO plan(id, name, name_key) VALUES ('trip', 'Trip', 'trip')")
            repeat(2) { listOf(mine, yours).forEach { it.sync() } }
            assertEquals(3, mine.content().split(";").size)

            assertIs<Result.Success<*>>(mine.clearing.clear(setOf(DataKind.EXPENSES), inCloudToo = true))
            listOf(mine, yours, mine).forEach { it.sync() }

            listOf(mine, yours, Phone(drive).also { it.sync() }).forEach {
                assertEquals("", it.content())
                assertEquals(1, it.count("plan WHERE deleted_at IS NULL"))
            }
            // Each phone wrote its own files again, so a new one finds no word of them in Drive either.
            assertEquals(0, Phone(drive).also { it.sync() }.count("record WHERE note IS NOT NULL OR amount_cents > 0"))
        }

    // REQ-SYNC-3 R43, C76
    @Test
    fun aFriendsPhoto_isSentOnce_andNeverWithAnExpense() =
        runTest {
            val phone = Phone(drive)
            val id = Random(1).id()
            val face = Random(2).nextBytes(60 * 1024)
            phone.run("INSERT INTO person(id, name, name_key, is_friend) VALUES ('$id', 'Aiko', 'aiko', 1)")
            phone.people.upsertPhoto(id, face)
            phone.sync()
            // Drive refuses a property of more than 124 bytes, its one-letter name included.
            assertTrue(drive.everything.all { (_, label, _) -> label.orEmpty().length <= 123 })

            phone.expense("e1")
            drive.traffic = 0
            phone.sync()
            assertTrue(drive.traffic < 20 * 1024, "one expense beside a photo: ${drive.traffic} bytes")

            val yours = Phone(drive)
            yours.sync()
            assertContentEquals(
                face,
                yours.people
                    .selectPhoto(id)
                    .executeAsOne()
                    .jpeg,
            )
        }

    private fun Random.id() = buildString { repeat(32) { append("0123456789abcdef"[nextInt(16)]) } }

    // C1, C2
    @Test
    fun oneExpenseInThreeThousand_staysUnder20KB_andNothingNewUnder5KB() =
        runTest {
            val random = Random(1)
            val phone = Phone(drive)
            val words = "Coffee with Maya,Taxi to the office,Groceries,Electricity bill,Noodles,Bus 73,Birthday present".split(",")
            phone.run("BEGIN")
            // 300 in this month, the rest in the 18 before it.
            repeat(3_000) {
                val at = if (it < 300) NOW - random.nextLong(4 * DAY) else NOW - random.nextLong(30 * DAY, 560 * DAY)
                phone.expense(random.id(), at, words.random(random) + " " + random.nextInt(1_000))
            }
            phone.run("COMMIT")
            repeat(2) { phone.sync() }

            drive.traffic = 0
            phone.sync()
            assertTrue(drive.traffic < 5 * 1024, "nothing new: ${drive.traffic} bytes")

            phone.expense(random.id())
            drive.traffic = 0
            assertEquals(1, phone.sync().sent)
            println("One expense: ${drive.traffic} bytes")
            assertTrue(drive.traffic < 20 * 1024, "one expense: ${drive.traffic} bytes")
        }

    // C10
    @Test
    fun nothingInDriveIsReadable() =
        runTest {
            val phone = Phone(drive)
            phone.expense("e1", note = "Coffee with Maya")
            phone.sync()

            val all = drive.everything.joinToString { (name, label, bytes) -> "$name $label ${bytes.decodeToString()}" }
            assertTrue(listOf("Coffee", "Maya", "Food", "THB", "2026", "record").none { it in all })
        }

    // C42
    @Test
    fun eightPhones_inAnyOrder_endWithTheSameRecords() =
        runTest {
            repeat(6) { seed ->
                val random = Random(seed)
                val drive = FakeDrive()
                val phones = List(8) { Phone(drive) }
                repeat(160) { step ->
                    val phone = phones.random(random)
                    val id = "e${random.nextInt(12)}"
                    when (random.nextInt(5)) {
                        0, 1 -> phone.sync()
                        2 -> phone.run("UPDATE record SET deleted_at = 5 WHERE id = '$id' AND deleted_at IS NULL")
                        else -> phone.expense(id, NOW - random.nextInt(3) * 31 * DAY, "note $step")
                    }
                }
                repeat(3) { phones.forEach { it.sync() } }
                assertEquals(1, phones.map { it.content() }.toSet().size, "run $seed")
                assertEquals(phones[0].content(), Phone(drive).also { it.sync() }.content(), "new phone, run $seed")
            }
        }
}
