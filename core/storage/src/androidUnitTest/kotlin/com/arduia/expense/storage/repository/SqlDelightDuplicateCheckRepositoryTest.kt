package com.arduia.expense.storage.repository

import com.arduia.expense.data.ClearDataRepository
import com.arduia.expense.data.DataKind
import com.arduia.expense.data.DuplicatePair
import com.arduia.expense.data.RemovedDuplicate
import com.arduia.expense.data.Result
import com.arduia.expense.storage.migration.exec
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.test.runTest
import kotlinx.datetime.TimeZone
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertIs
import kotlin.test.assertNull
import kotlin.test.assertTrue

private const val HOUR = 3_600_000L

/** REQ-SYNC-3 R17: the same expense typed on two phones is asked about, and only then removed. */
class SqlDelightDuplicateCheckRepositoryTest {
    private val drive = RowDrive()
    private val a = RowPhone("a")
    private val b = RowPhone("b")

    private fun RowPhone.check(zone: TimeZone = TimeZone.UTC) =
        SqlDelightDuplicateCheckRepository(database, Dispatchers.Unconfined) { zone }

    private suspend fun RowPhone.pairs(zone: TimeZone = TimeZone.UTC) = check(zone).observePairs().first()

    private fun List<DuplicatePair>.ids() = map { it.earlier.record.id.value to it.later.record.id.value }

    private fun RowPhone.add(
        id: String,
        at: Long = DECEMBER + 10 * HOUR,
        vararg more: Pair<String, Any?>,
    ) {
        val usual = mapOf("category_id" to "food", "amount_cents" to 100L, "currency_code" to "THB", "note" to "taxi")
        val values = usual + mapOf("recorded_at" to at, "made_by" to phoneId) + more
        put("record", id, *values.toList().toTypedArray())
    }

    private fun RowPhone.liveRecords() = value("SELECT id FROM record WHERE deleted_at IS NULL AND changed_at > 0 ORDER BY id")

    /** z on phone a comes first, y on phone b an hour later. */
    private fun sameTaxi() {
        a.add("z")
        b.add("y", DECEMBER + 11 * HOUR)
        settleAll(drive, a, b)
    }

    // C19
    @Test
    fun `the same taxi typed on two phones is one pair on both, and both entries stay`() =
        runTest {
            runBlocking {
                a.sync.nameThisPhone("Pixel 9")
                b.sync.nameThisPhone("Galaxy A54")
            }
            sameTaxi()

            listOf(a, b).forEach {
                assertEquals(listOf("z" to "y"), it.pairs().ids())
                assertEquals("y, z", it.liveRecords())
            }
            val pair = a.pairs().single()
            assertEquals("Pixel 9" to true, pair.earlier.phoneName to pair.earlier.isThisPhone)
            assertEquals("Galaxy A54" to false, pair.later.phoneName to pair.later.isThisPhone)
        }

    @Test
    fun `a phone that has not told its name is shown without one`() =
        runTest {
            sameTaxi()
            assertNull(
                a
                    .pairs()
                    .single()
                    .later.phoneName,
            )
        }

    // C20
    @Test
    fun `two equal fares on one phone are not questioned`() =
        runTest {
            a.add("bus1")
            a.add("bus2", DECEMBER + 11 * HOUR)
            settleAll(drive, a, b)
            assertEquals(emptyList(), a.pairs())
            assertEquals(emptyList(), b.pairs())
        }

    @Test
    fun `another amount, currency, type or day is another expense`() =
        runTest {
            a.add("z")
            b.add("amount", more = arrayOf("amount_cents" to 101L))
            b.add("currency", more = arrayOf("currency_code" to "USD"))
            b.add("type", more = arrayOf("type" to 1L))
            b.add("day", DECEMBER + 25 * HOUR)
            settleAll(drive, a, b)
            assertEquals(emptyList(), a.pairs())
        }

    @Test
    fun `the day is the one on the phone's calendar`() =
        runTest {
            a.add("z", DECEMBER + 16 * HOUR)
            b.add("y", DECEMBER + 18 * HOUR)
            settleAll(drive, a, b)
            assertEquals(1, a.pairs().size)
            // Midnight in Bangkok is between them.
            assertEquals(emptyList(), a.pairs(TimeZone.of("Asia/Bangkok")))
        }

    @Test
    fun `the entry of a bill or a loan, and one from before the update, is never one of two`() =
        runTest {
            a.put("split", "s", "title" to "Taxi")
            a.add("bill", more = arrayOf("split_id" to "s"))
            a.add("old", more = arrayOf("made_by" to ""))
            b.add("y")
            settleAll(drive, a, b)
            assertEquals(emptyList(), a.pairs())
        }

    @Test
    fun `keep both is never asked again on any phone`() =
        runTest {
            sameTaxi()
            assertIs<Result.Success<Unit>>(b.check().keepBoth(b.pairs().single()))
            settleAll(drive, a, b)
            listOf(a, b).forEach {
                assertEquals(emptyList(), it.pairs())
                assertEquals("y, z", it.liveRecords())
            }
        }

    // C21
    @Test
    fun `both phones keep one at the same time and the same entry stays`() =
        runTest {
            sameTaxi()
            listOf(a, b).forEach { assertIs<Result.Success<*>>(it.check().keepOne(it.pairs().single())) }
            settleAll(drive, a, b)
            assertEquals("z", a.liveRecords())
            assertEquals(a.content(), b.content())
        }

    @Test
    fun `an answer to a pair that is gone removes nothing`() =
        runTest {
            sameTaxi()
            val pair = a.pairs().single()
            a.delete("record", "z")
            assertIs<Result.Error>(a.check().keepOne(pair))
            assertEquals("y", a.liveRecords())
        }

    // C50
    @Test
    fun `undo brings the entry back on every phone and asks again`() =
        runTest {
            sameTaxi()
            val removed = assertIs<Result.Success<RemovedDuplicate>>(a.check().keepOne(a.pairs().single())).data
            settleAll(drive, a, b)
            assertEquals("z", b.liveRecords())

            assertIs<Result.Success<Unit>>(a.check().undo(removed))
            settleAll(drive, a, b)
            listOf(a, b).forEach {
                assertEquals("y, z", it.liveRecords())
                assertEquals(listOf("z" to "y"), it.pairs().ids())
                assertEquals("taxi", it.value("SELECT note FROM record WHERE id = 'y'"))
            }
            assertEquals(a.content(), b.content())
        }

    // C51
    @Test
    fun `the repeat, the plan and the item of the later entry go to the one that stays, and come back with undo`() =
        runTest {
            b.put("plan", "p", "name" to "Bali")
            b.add("y", DECEMBER + 11 * HOUR, "plan_id" to "p", "paid_from_fund" to 1L)
            b.put("plan_item", "i", "plan_id" to "p", "bought" to 1L, "record_id" to "y")
            b.put("repeat_rule", "r", "source_record_id" to "y", "category_id" to "food")
            a.add("z")
            settleAll(drive, a, b)
            val links =
                "SELECT (SELECT record_id FROM plan_item) || (SELECT source_record_id || is_active FROM repeat_rule) || " +
                    "coalesce((SELECT group_concat(id || plan_id || paid_from_fund) FROM record WHERE plan_id IS NOT NULL), '')"
            assertEquals("yy1yp1", a.value(links))

            val removed = assertIs<Result.Success<RemovedDuplicate>>(a.check().keepOne(a.pairs().single())).data
            settleAll(drive, a, b)
            listOf(a, b).forEach { assertEquals("zz1zp1", it.value(links)) }

            a.check().undo(removed)
            settleAll(drive, a, b)
            listOf(a, b).forEach { assertEquals("yy1yp1", it.value(links)) }
        }

    @Test
    fun `an entry with its own repeat and plan keeps them, and undo restarts the other repeat`() =
        runTest {
            listOf("p", "q").forEach { a.put("plan", it, "name" to it) }
            a.add("z", more = arrayOf("plan_id" to "p"))
            a.put("repeat_rule", "own", "source_record_id" to "z", "category_id" to "food")
            settleAll(drive, a, b)
            b.add("y", DECEMBER + 11 * HOUR, "plan_id" to "q")
            b.put("repeat_rule", "other", "source_record_id" to "y", "category_id" to "food")
            settleAll(drive, a, b)

            val removed = assertIs<Result.Success<RemovedDuplicate>>(a.check().keepOne(a.pairs().single())).data
            assertEquals("p", a.value("SELECT plan_id FROM record WHERE id = 'z'"))
            assertEquals("own", a.value("SELECT id FROM repeat_rule WHERE is_active = 1"))
            a.check().undo(removed)
            assertEquals("p, q", a.value("SELECT plan_id FROM record ORDER BY id DESC"))
            assertEquals("other, own", a.value("SELECT id FROM repeat_rule WHERE is_active = 1 ORDER BY id"))
        }

    // R21 with R17: after a part was cleared the phone has a new ID, and its earlier entries are still its own.
    @Test
    fun `a phone that cleared something is still the phone its earlier entries were typed on`() =
        runTest {
            a.sync.nameThisPhone("Pixel 9")
            a.add("before")
            repeat(2) { assertIs<Result.Success<Unit>>(a.clearing().clear(setOf(DataKind.PLANS))) }
            a.add("after", more = arrayOf("made_by" to a.sync.phoneId()))
            assertEquals(emptyList(), a.pairs())
            settleAll(drive, a, b)
            assertEquals(emptyList(), b.pairs())
        }

    private fun RowPhone.clearing(): ClearDataRepository =
        SqlDelightClearDataRepository(
            database,
            Dispatchers.Unconfined,
            AppMetaLocalStore(database, Dispatchers.Unconfined),
        )

    // State matrix: while one pair is answered the list goes from both pairs to the other one, never through empty.
    @Test
    fun `answering one of two pairs never shows an empty list`() =
        runTest {
            sameTaxi()
            a.add("z2", DECEMBER + 40 * HOUR)
            b.add("y2", DECEMBER + 41 * HOUR)
            settleAll(drive, a, b)
            val seen = mutableListOf<Int>()
            val counting = CoroutineScope(Dispatchers.Unconfined).launch { a.check().observePairs().collect { seen += it.size } }
            assertIs<Result.Success<*>>(a.check().keepOne(a.pairs().first()))
            counting.cancel()
            assertEquals(listOf(2, 1), seen)
        }

    @Test
    fun `ten thousand expenses are looked through quickly`() =
        runTest {
            a.driver.exec("BEGIN")
            repeat(10_000) { a.add("r$it", DECEMBER - it * HOUR, "made_by" to if (it % 2 == 0) "a" else "b", "amount_cents" to it % 201L) }
            a.driver.exec("COMMIT")
            val started = System.nanoTime()
            assertEquals(emptyList(), a.pairs())
            val millis = (System.nanoTime() - started) / 1_000_000
            println("LOOKALIKES $millis ms")
            assertTrue(millis < 1_000, "$millis ms")
        }
}
