package com.arduia.expense.storage.repository

import app.cash.sqldelight.driver.jdbc.sqlite.JdbcSqliteDriver
import com.arduia.expense.data.BASE_SEGMENT
import com.arduia.expense.data.DataKind
import com.arduia.expense.data.Result
import com.arduia.expense.data.SyncFile
import com.arduia.expense.domain.PlanId
import com.arduia.expense.storage.migration.exec
import com.arduia.expense.storage.migration.number
import com.arduia.expense.storage.migration.rows
import com.arduia.expense.storage.migration.text
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.runBlocking
import kotlin.random.Random
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertIs
import kotlin.test.assertTrue

internal const val DECEMBER = 1_796_083_200_000L
private const val JANUARY = 1_799_000_000_000L

/** Files in Drive as rows, without the encryption around them. */
internal class RowDrive {
    val files = mutableMapOf<String, Pair<SyncFile, List<String>>>()
    var uploads = 0
}

internal class RowPhone(
    id: String? = null,
    clockAhead: Long = 0,
) {
    val driver = JdbcSqliteDriver(JdbcSqliteDriver.IN_MEMORY)
    val database = inMemoryDatabase(driver)
    var sync = SqlDelightSyncRowRepository(driver, database, Dispatchers.Unconfined)
        private set
    var received = 0

    init {
        id?.let { driver.exec("UPDATE sync_clock SET phone_id = ?", it) }
        if (clockAhead != 0L) driver.exec("UPDATE sync_clock SET seen = ?", DECEMBER + clockAhead)
        listOf("food", "bills").forEach {
            driver.exec("INSERT INTO category(id, name, changed_at) VALUES (?, ?, 1)", it, it)
        }
    }

    /** The next start of the app, which looks at the tables again. */
    fun reopen() {
        sync = SqlDelightSyncRowRepository(driver, database, Dispatchers.Unconfined)
    }

    val phoneId get() = runBlocking { sync.phoneId() }

    fun put(
        table: String,
        id: String,
        vararg values: Pair<String, Any?>,
    ) {
        val names = listOf("id") + values.map { it.first }
        driver.exec(
            "INSERT INTO $table(${names.joinToString()}) VALUES (${names.joinToString { "?" }}) ON CONFLICT(id) DO UPDATE SET " +
                values.joinToString("") { "${it.first} = excluded.${it.first}, " } + "deleted_at = NULL",
            id,
            *values.map { it.second }.toTypedArray(),
        )
    }

    fun expense(
        id: String,
        note: String = "lunch",
        at: Long = DECEMBER,
        vararg more: Pair<String, Any?>,
    ) = put("record", id, "category_id" to "food", "amount_cents" to 100L, "note" to note, "recorded_at" to at, *more)

    fun delete(
        table: String,
        id: String,
    ) = driver.exec("UPDATE $table SET deleted_at = 5 WHERE id = ?", id)

    fun syncWith(drive: RowDrive) =
        runBlocking {
            val known = sync.files().associateBy { it.id }
            drive.files.forEach { (id, file) ->
                if (known[id]?.checksum != file.first.checksum) {
                    val merged = sync.merge(file.first.copy(sentThrough = 0), file.second)
                    received += assertIs<Result.Success<Int>>(merged, merged.toString()).data
                }
            }
            sync.settle()
            sync.segmentsToSend().forEach { segment ->
                val rows = sync.read(segment)
                drive.uploads++
                val file = SyncFile("$phoneId/$segment", phoneId, segment, checksum = "${drive.uploads}", sentThrough = rows.through)
                drive.files[file.id] = file to rows.rows
                sync.saveFile(file)
            }
        }

    fun value(sql: String): String = driver.rows(sql) { it.getString(0) ?: "null" }.joinToString()

    /** Everything another phone must hold too. */
    fun content(): List<String> =
        SyncTables(driver).all.flatMap { (table, columns) ->
            driver.rows("SELECT ${columns.joinToString { it.name }} FROM $table WHERE changed_at > 0 ORDER BY id") { row ->
                val values = columns.mapIndexed { index, column -> column.name to row.getString(index) }.toMap()
                val isDeleted = values["deleted_at"] != null
                table + values.filterKeys { !isDeleted || it in setOf("id", "changed_at", "changed_by", "deleted_at") }
            }
        }

    fun brokenLinks() = driver.rows("SELECT count(*) FROM pragma_foreign_key_check") { it.number(0) }.single()
}

internal fun settleAll(
    drive: RowDrive,
    vararg phones: RowPhone,
) = repeat(3) { phones.forEach { it.syncWith(drive) } }

/** REQ-SYNC-3 R1, R3, R5, R6, R14, R15: the rows a phone sends and what it makes of the ones it receives. */
class SqlDelightSyncRowRepositoryTest {
    private val drive = RowDrive()
    private val a = RowPhone("a")
    private val b = RowPhone("b")

    @Test
    fun `an expense reaches the other phone with everything it points at`() {
        a.put("plan", "p", "name" to "Bali")
        a.expense("r", "ferry", DECEMBER, "plan_id" to "p")
        settleAll(drive, a, b)

        assertEquals("ferry", b.value("SELECT note FROM record_row WHERE tag_type = 'PLAN'"))
        assertEquals(a.content(), b.content())
        assertEquals(2, b.received)
    }

    // R1: only what this phone changed goes up, and only the segment it is in.
    @Test
    fun `one new expense sends one month and nothing new sends nothing`() {
        a.expense("r1", at = DECEMBER)
        a.expense("r2", at = JANUARY)
        settleAll(drive, a, b)
        assertTrue(drive.files.keys.containsAll(listOf("a/2026-12", "a/2027-01")))

        drive.uploads = 0
        settleAll(drive, a, b)
        assertEquals(0, drive.uploads)

        a.expense("r3", at = DECEMBER)
        assertEquals(listOf("2026-12"), runBlocking { a.sync.segmentsToSend() })
        settleAll(drive, a, b)
        assertEquals(1, drive.uploads)
    }

    // R1: what the message "sent" counts.
    @Test
    fun `a segment counts only its entries that are not in Drive yet`() {
        a.expense("r1")
        settleAll(drive, a, b)
        a.expense("r2")
        a.expense("r3")

        val rows = runBlocking { a.sync.read("2026-12") }

        assertEquals(3, rows.rows.size)
        assertEquals(2, rows.changes)
    }

    // R3: with the clock of one phone a month ahead, the later edit and the later deletion still win.
    @Test
    fun `the later change wins although one clock is wrong`() {
        val ahead = RowPhone("ahead", clockAhead = 90L * 86_400_000)
        ahead.expense("r", "first")
        settleAll(drive, ahead, a)
        a.expense("r", "second")
        settleAll(drive, ahead, a)
        assertEquals("second", ahead.value("SELECT note FROM record_row"))

        a.delete("record", "r")
        settleAll(drive, ahead, a)
        assertEquals("", ahead.value("SELECT note FROM record_row"))
    }

    // R5: neither the phone that deletes nor the one that wrote the entry keeps its content in Drive.
    @Test
    fun `deleted content is gone from every file`() {
        a.expense("r", "secret")
        settleAll(drive, a, b)
        b.delete("record", "r")
        settleAll(drive, a, b)

        assertTrue(drive.files.values.none { (_, rows) -> rows.any { "secret" in it } })
        assertEquals("null", a.value("SELECT note FROM record WHERE id = 'r'"))
    }

    // R6: files arrive in any order.
    @Test
    fun `an expense may arrive before its plan, category and debt`() {
        a.put("category", "own", "name" to "Own")
        a.put("person", "rob", "name" to "Rob", "name_key" to "rob")
        a.put("loan", "l", "person_id" to "rob", "recorded_at" to JANUARY)
        a.expense("r", "x", DECEMBER, "category_id" to "own", "loan_id" to "l")
        a.syncWith(drive)
        val late = listOf("a/$BASE_SEGMENT", "a/2027-01").associateWith { checkNotNull(drive.files.remove(it)) }
        b.syncWith(drive)
        assertEquals("x", b.value("SELECT note FROM record_row"))
        assertEquals("", b.value("SELECT id FROM loan_row"))

        drive.files += late
        settleAll(drive, b, a)
        assertEquals("Rob", b.value("SELECT person_name FROM loan_row"))
        assertEquals(a.content(), b.content())
    }

    // R15: fields and tables of a newer app survive an edit made by this one.
    @Test
    fun `what this app does not know is kept and sent on`() {
        val rows =
            listOf(
                """["category",{"id":"own","changed_at":50,"changed_by":"new","name":"Own","emoji":"E"}]""",
                """["goal",{"id":"g","changed_at":51,"changed_by":"new","title":"House"}]""",
            )
        drive.files["new/base"] = SyncFile("new/base", "new", BASE_SEGMENT, checksum = "n") to rows
        a.syncWith(drive)
        a.put("category", "own", "name" to "Mine")
        a.syncWith(drive)

        assertTrue(
            drive.files
                .getValue("a/base")
                .second
                .any { "Mine" in it && "\"emoji\":\"E\"" in it },
        )
        assertEquals("House", a.value("SELECT json_extract(body, '$[1].title') FROM sync_unknown"))
    }

    // R4, C4
    @Test
    fun `money put into one plan on two phones is all there`() {
        listOf(a, b).forEach { it.put("person", "9", "name" to "Nine", "name_key" to "nine") }
        a.put("plan", "p", "name" to "Bali", "name_key" to "bali")
        settleAll(drive, a, b)
        a.put("plan_fund_entry", "one", "plan_id" to "p", "person_id" to "9", "cents" to 100L)
        b.put("plan_fund_entry", "two", "plan_id" to "p", "person_id" to "9", "cents" to 200L)
        settleAll(drive, a, b)
        listOf(a, b).forEach { assertEquals("300", it.value("SELECT sum(cents) FROM plan_fund_entry WHERE deleted_at IS NULL")) }
    }

    // R5, C5
    @Test
    fun `an expense deleted and logged again is there on both phones`() {
        a.expense("r", "ferry")
        settleAll(drive, a, b)
        a.delete("record", "r")
        settleAll(drive, a, b)
        assertEquals("", b.value("SELECT note FROM record_row"))
        a.expense("r", "ferry again")
        settleAll(drive, a, b)
        listOf(a, b).forEach { assertEquals("ferry again", it.value("SELECT note FROM record_row")) }
    }

    // R6, C6
    @Test
    fun `the expenses of a deleted plan come back to the journal on both phones`() =
        runBlocking {
            a.put("plan", "p", "name" to "Bali", "name_key" to "bali")
            a.expense("r", "ferry", DECEMBER, "plan_id" to "p", "plan_only" to 1L)
            settleAll(drive, a, b)
            assertEquals("PLAN_ONLY", b.value("SELECT tag_type FROM record_row"))
            assertIs<Result.Success<*>>(SqlDelightPlanRepository(a.database).delete(PlanId("p")))
            settleAll(drive, a, b)
            listOf(a, b).forEach { assertEquals("null", it.value("SELECT tag_type FROM record_row")) }
        }

    // R18, C22, C23
    @Test
    fun `expenses cleared on one phone stay on the other and come back with the next sync`() =
        runBlocking {
            a.expense("r", "ferry")
            settleAll(drive, a, b)
            assertIs<Result.Success<*>>(SqlDelightClearDataRepository(a.database).clear(setOf(DataKind.EXPENSES)))
            assertEquals("", a.value("SELECT note FROM record_row"))

            a.sync.forgetFiles()
            settleAll(drive, a, b)
            listOf(a, b).forEach { assertEquals("ferry", it.value("SELECT note FROM record_row")) }
        }

    // R14: nothing of a file that cannot be used stays behind.
    @Test
    fun `a file with one bad row changes nothing`() =
        runBlocking {
            val before = a.content()
            val good = """["category",{"id":"x","changed_at":50,"changed_by":"b","name":"X"}]"""
            listOf("not json", """["record",{"id":"r"}]""", """["record",{"id":"r","changed_at":"soon"}]""").forEach {
                assertIs<Result.Error>(a.sync.merge(SyncFile("f", "b", BASE_SEGMENT), listOf(good, it)))
            }
            assertEquals(before, a.content())
            assertEquals(emptyList(), a.sync.files())
        }

    // R20: rows from before the update belong to nobody until the first sync.
    @Test
    fun `two updated phones with the same rows end with one owner each`() {
        listOf(a, b).forEach { phone ->
            phone.driver.exec(
                "INSERT INTO record(id, category_id, note, recorded_at, sync_month, changed_at) VALUES ('r', 'food', 'old', ?, '2026-12', 40)",
                DECEMBER,
            )
        }
        settleAll(drive, a, b)

        assertEquals("a", b.value("SELECT changed_by FROM record WHERE id = 'r'"))
        assertEquals(a.content(), b.content())
        assertEquals(setOf("a/base", "a/2026-12"), drive.files.keys)
    }

    // R3, R22, C28: a name that is free again on one phone never stops the sync.
    @Test
    fun `a deleted name given to somebody else ends as one person on both phones`() {
        a.put("person", "p1", "name" to "Rob", "name_key" to "rob")
        a.put("person", "p2", "name" to "Bob", "name_key" to "bob")
        settleAll(drive, a, b)
        a.delete("person", "p1")
        a.put("person", "p2", "name" to "Rob", "name_key" to "rob")
        settleAll(drive, a, b)

        listOf(a, b).forEach {
            assertEquals("p2", it.value("SELECT id FROM person WHERE name = 'Rob' AND deleted_at IS NULL AND merged_into IS NULL"))
        }
        assertEquals(a.content(), b.content())
    }

    // R22, C29: the same person added on two phones becomes one.
    @Test
    fun `the same name on two phones is joined the same way`() {
        a.put("person", "p1", "name" to "Rob", "name_key" to "rob")
        b.put("person", "p2", "name" to "Rob", "name_key" to "rob")
        b.put("loan", "l", "person_id" to "p2", "recorded_at" to DECEMBER)
        settleAll(drive, a, b)

        assertEquals("p1", a.value("SELECT merged_into FROM person WHERE id = 'p2'"))
        assertEquals(a.content(), b.content())
    }

    // R29: the copy was started anew, and the phone that wrote a row is gone.
    @Test
    fun `a new copy gets every row, also those of a phone that is gone`() {
        a.expense("r", "kept")
        settleAll(drive, a, b)
        val anew = RowDrive()
        runBlocking { b.sync.forgetFiles() }
        b.syncWith(anew)

        val c = RowPhone("c")
        c.syncWith(anew)
        assertEquals("kept", c.value("SELECT note FROM record_row"))
    }

    // Reading the same copy again changes nothing, and its rows stay with the phone that wrote them.
    @Test
    fun `the same copy read again sends nothing twice`() {
        a.expense("r", "kept")
        settleAll(drive, a, b)
        val uploads = drive.uploads
        runBlocking { b.sync.forgetFiles() }
        settleAll(drive, a, b)

        assertEquals(uploads, drive.uploads)
        assertEquals("a", b.value("SELECT changed_by FROM record"))
    }

    @Test
    fun `random use of three phones with wrong clocks always ends equal`() {
        repeat(RUNS) { seed ->
            val random = Random(seed)
            val drive = RowDrive()
            val day = 86_400_000L
            val phones = listOf("a", "b", "c").map { RowPhone(it, listOf(0L, 0L, 40 * day, 400 * day).random(random)) }
            repeat(STEPS) {
                val phone = phones.random(random)
                val table = listOf("record", "person", "plan", "loan", "sync").random(random)
                val id = random.nextInt(5).toString()
                val exists = table != "sync" && phone.value("SELECT id FROM $table WHERE id = '$id' AND changed_at > 0") != ""
                when {
                    table == "sync" -> phone.syncWith(drive)
                    exists && random.nextInt(3) == 0 -> phone.delete(table, id)
                    table == "record" -> {
                        val plan = phone.driver.rows("SELECT id FROM plan ORDER BY id") { it.text(0) }.randomOrNull(random)
                        phone.expense(id, "$seed-$it", listOf(DECEMBER, JANUARY).random(random), "plan_id" to plan)
                    }
                    table == "loan" -> {
                        phone.put("person", "9", "name" to "Nine", "name_key" to "nine")
                        phone.put("loan", id, "person_id" to "9", "amount_cents" to it.toLong(), "recorded_at" to DECEMBER)
                    }
                    else -> "${"xyz".random(random)}".let { n -> phone.put(table, id, "name" to n, "name_key" to n) }
                }
            }
            settleAll(drive, *phones.toTypedArray())
            val fresh = RowPhone("fresh").also { settleAll(drive, it) }
            (phones + fresh).forEach {
                assertEquals(phones[0].content(), it.content(), "run $seed, phone ${it.phoneId}")
                assertEquals(0L, it.brokenLinks())
            }
            drive.uploads = 0
            settleAll(drive, *phones.toTypedArray(), fresh)
            assertEquals(0, drive.uploads, "run $seed does not come to rest")
        }
    }

    private companion object {
        const val RUNS = 150
        const val STEPS = 60
    }

    // REQ-MORE-5 R15: neither this phone, nor one it replaced, nor one without a name.
    @Test
    fun otherPhones_areTheOnesThatStillUseTheCopy() {
        val phone = RowPhone(id = "me")
        phone.driver.exec("INSERT OR REPLACE INTO sync_phone(id, name) VALUES ('me', 'Pixel 9')")
        phone.driver.exec("INSERT INTO sync_phone(id, name) VALUES ('b', 'Pixel 7'), ('c', 'Galaxy'), ('d', '')")
        phone.driver.exec("INSERT INTO sync_phone(id, name, taken_over_by) VALUES ('old', 'Pixel 9', 'me')")
        assertEquals(listOf("Galaxy", "Pixel 7"), runBlocking { phone.sync.otherPhones() })
    }
}
