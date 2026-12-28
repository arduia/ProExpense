package com.arduia.expense.storage.repository

import com.arduia.expense.data.BASE_SEGMENT
import com.arduia.expense.data.Result
import com.arduia.expense.data.SyncFile
import com.arduia.expense.domain.MakerSignature
import com.arduia.expense.domain.Plan
import com.arduia.expense.domain.PlanId
import com.arduia.expense.domain.PlanStatus
import com.arduia.expense.domain.PlanType
import com.arduia.expense.domain.RepeatRule
import com.arduia.expense.domain.RepeatRuleId
import com.arduia.expense.storage.migration.exec
import kotlinx.coroutines.runBlocking
import kotlin.random.Random
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertIs
import kotlin.test.assertTrue

/** What a later release may add: a field and a table, by the rules for updates (TD-SYNC-4). */
private fun RowPhone.addWhatComesLater() {
    driver.exec("ALTER TABLE record ADD COLUMN emoji TEXT")
    driver.exec("ALTER TABLE record ADD COLUMN stars INTEGER NOT NULL DEFAULT 0")
    driver.exec(
        """
        CREATE TABLE goal (id TEXT NOT NULL PRIMARY KEY, title TEXT NOT NULL DEFAULT '', category_id TEXT REFERENCES category(id),
        changed_at INTEGER NOT NULL DEFAULT 0, changed_by TEXT NOT NULL DEFAULT '', deleted_at INTEGER, sync_month TEXT, extra TEXT)
        """,
    )
    driver.exec(
        """
        CREATE TRIGGER record_emoji AFTER UPDATE OF emoji, stars ON record
        WHEN new.changed_at = old.changed_at AND (new.emoji IS NOT old.emoji OR new.stars IS NOT old.stars) BEGIN
        UPDATE record SET changed_at = (SELECT max(last, seen) + 1 FROM sync_clock),
        changed_by = (SELECT phone_id FROM sync_clock) WHERE id = new.id;
        UPDATE sync_clock SET last = max(last, seen) + 1; END
        """,
    )
}

private fun newer(id: String) = RowPhone(id).apply { addWhatComesLater() }

private fun RowPhone.goal(
    id: String,
    title: String,
) {
    driver.exec("UPDATE sync_clock SET last = max(last, seen) + 1")
    driver.exec(
        "INSERT INTO goal(id, title, category_id, changed_at, changed_by) " +
            "SELECT ?, ?, 'food', last, phone_id FROM sync_clock WHERE true ON CONFLICT(id) DO UPDATE SET " +
            "title = excluded.title, changed_at = excluded.changed_at, changed_by = excluded.changed_by",
        id,
        title,
    )
}

/** REQ-SYNC-3 R31 to R33: phones with different app versions on one account. */
class MixedVersionsTest {
    private val drive = RowDrive()
    private val today = RowPhone("today")
    private val later = newer("later")

    /** The next start of [today] after its update. */
    private fun update() {
        today.addWhatComesLater()
        KeptRows(today.driver).unpack()
    }

    // C43
    @Test
    fun `an older app passes on a newer field and table that it cannot show`() {
        later.expense("r", "ferry", DECEMBER, "emoji" to "F", "stars" to 3L)
        later.goal("g", "House")
        settleAll(drive, later, today)
        today.expense("r", "ferry to Koh Tao")
        settleAll(drive, today, later)
        assertEquals("ferry to Koh Tao F 3", later.value("SELECT note || ' ' || emoji || ' ' || stars FROM record WHERE id = 'r'"))

        // The phone that made the rows is gone, and the older one alone fills a new one.
        val third = newer("third")
        drive.files.keys.removeAll { it.startsWith("later") }
        today.sync.let { runBlocking { it.forgetFiles() } }
        settleAll(drive, today, third)
        assertEquals("F", third.value("SELECT emoji FROM record WHERE id = 'r'"))
        assertEquals("House", third.value("SELECT title FROM goal"))
    }

    // C44, R32
    @Test
    fun `after the update the kept fields and rows appear and nothing is sent`() {
        later.expense("r", "ferry", DECEMBER, "emoji" to "F", "stars" to 3L)
        later.expense("plain")
        later.goal("g", "House")
        settleAll(drive, later, today)
        today.expense("r", "ferry to Koh Tao")
        today.expense("mine")
        settleAll(drive, today, later)
        val before = today.value("SELECT group_concat(id || changed_at || changed_by) FROM record")

        update()

        assertEquals("ferry to Koh Tao F 3", today.value("SELECT note || ' ' || emoji || ' ' || stars FROM record WHERE id = 'r'"))
        assertEquals("House", today.value("SELECT title FROM goal"))
        assertEquals("0", today.value("SELECT count(*) FROM sync_unknown"))
        assertEquals("0", today.value("SELECT count(*) FROM record WHERE extra IS NOT NULL"))
        assertEquals(before, today.value("SELECT group_concat(id || changed_at || changed_by) FROM record"))

        today.reopen()
        drive.uploads = 0
        repeat(2) { today.syncWith(drive) }
        assertEquals(0, drive.uploads)
        assertEquals(0L, today.brokenLinks())
    }

    @Test
    fun `an update without anything kept changes nothing and may run twice`() {
        today.expense("r")
        today.syncWith(drive)
        val before = today.content()
        repeat(2) { KeptRows(today.driver).unpack() }
        assertEquals(before, today.content())
    }

    // C43: any order, any of the two apps; the fields an older app cannot show may only go with a newer edit.
    @Test
    fun `random use of old and new apps always ends equal`() {
        repeat(RUNS) { seed ->
            val random = Random(seed)
            val drive = RowDrive()
            val old = listOf("a", "b").map { RowPhone(it) }
            val new = listOf("c", "d").map { newer(it) }
            repeat(STEPS) {
                val phone = (old + new).random(random)
                val id = random.nextInt(4).toString()
                when (random.nextInt(5)) {
                    0, 1 -> phone.syncWith(drive)
                    2 -> phone.delete("record", id)
                    else ->
                        if (phone in new) {
                            phone.expense(id, "$seed-$it", DECEMBER, "emoji" to "e$it", "stars" to random.nextLong(3))
                            if (random.nextBoolean()) phone.goal(id, "goal $it")
                        } else {
                            phone.expense(id, "$seed-$it")
                        }
                }
            }
            settleAll(drive, *(old + new).toTypedArray())
            assertEquals(new[0].content(), new[1].content(), "run $seed, new apps")
            assertEquals(old[0].content(), old[1].content(), "run $seed, old apps")
            val shared =
                "SELECT group_concat(id || changed_at || changed_by || CASE WHEN deleted_at IS NULL THEN note ELSE deleted_at END) " +
                    "FROM (SELECT * FROM record ORDER BY id)"
            assertEquals(new[0].value(shared), old[0].value(shared), "run $seed, old and new")

            old.forEach {
                it.addWhatComesLater()
                KeptRows(it.driver).unpack()
            }
            old.forEach { it.reopen() }
            drive.uploads = 0
            old.forEach { it.syncWith(drive) }
            assertEquals(0, drive.uploads, "run $seed, an update sends nothing")
            old.forEach { assertEquals(new[0].content(), it.content(), "run $seed, updated") }
        }
    }

    // C48, R16: the ID comes from the bill and its day, so the app version does not matter.
    @Test
    fun `one bill logged on an old and a new app is one entry`() {
        val id = MakerSignature.bill(RepeatRuleId("rent"), DUE).value
        today.expense(id, "rent")
        later.expense(id, "rent", DECEMBER, "emoji" to "R")
        settleAll(drive, today, later)
        listOf(today, later).forEach { assertEquals("1", it.value("SELECT count(*) FROM record_row")) }
    }

    // C45, R33
    @Test
    fun `a plan of a later kind is a plan and keeps its kind when renamed`() =
        runBlocking {
            val row =
                """["plan",{"id":"p","changed_at":50,"changed_by":"later","name":"Savings","name_key":"savings","currency_code":"THB","plan_type":7,"status":3}]"""
            assertIs<Result.Success<*>>(today.sync.merge(SyncFile("later/base", "later", BASE_SEGMENT), listOf(row)))
            val plans = SqlDelightPlanRepository(today.database)
            val plan = checkNotNull(assertIs<Result.Success<Plan?>>(plans.getById(PlanId("p"))).data)
            assertEquals(PlanType.TRIP to PlanStatus.ACTIVE, plan.type to plan.status)

            assertIs<Result.Success<*>>(plans.upsert(plan.copy(name = "House")))
            assertEquals("House 7 3", today.value("SELECT name || ' ' || plan_type || ' ' || status FROM plan"))
        }

    // R33: read as a monthly one it would add entries on the wrong days; one unknown rule never hides the others.
    @Test
    fun `a repeat of a later rhythm waits and the others go on`() =
        runBlocking {
            listOf("known" to 1L, "weekly" to 9L).forEach { (id, frequency) ->
                today.put(
                    "repeat_rule",
                    id,
                    "category_id" to "food",
                    "amount_cents" to 5L,
                    "currency_code" to "THB",
                    "frequency" to frequency,
                    "anchor_day" to 1L,
                )
            }
            val rules = assertIs<Result.Success<List<RepeatRule>>>(SqlDelightRepeatRuleRepository(today.database).getAll())
            assertEquals(listOf("known"), rules.data.map { it.id.value })
            today.syncWith(drive)
            assertTrue(drive.files.values.any { file -> file.second.any { "\"frequency\":9" in it } })
        }

    private companion object {
        const val RUNS = 60
        const val STEPS = 50
        const val DUE = 20_820L
    }
}
