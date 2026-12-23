package com.arduia.expense.ui.home

import com.arduia.expense.data.DeleteWithUndo
import com.arduia.expense.data.FinanceRecordRepository
import com.arduia.expense.data.RepeatRuleRepository
import com.arduia.expense.data.Result
import com.arduia.expense.domain.Amount
import com.arduia.expense.domain.CategoryId
import com.arduia.expense.domain.CurrencyCode
import com.arduia.expense.domain.DueItem
import com.arduia.expense.domain.FinanceRecord
import com.arduia.expense.domain.Money
import com.arduia.expense.domain.RecordId
import com.arduia.expense.domain.RecordType
import com.arduia.expense.domain.RepeatFrequency
import com.arduia.expense.domain.RepeatRule
import com.arduia.expense.domain.RepeatRuleId
import com.arduia.expense.domain.RepeatSchedule
import com.arduia.expense.feature.logging.DeleteRecordUseCase
import com.arduia.expense.feature.logging.MarkDueLoggedUseCase
import com.arduia.expense.feature.logging.ObserveDueItemsUseCase
import com.arduia.expense.feature.logging.SkipDueUseCase
import com.arduia.expense.feature.logging.UndoSkipUseCase
import io.mockk.coEvery
import io.mockk.coVerify
import io.mockk.mockk
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

private const val TODAY = 20_000L

/** Rules held in memory; [loaded] and [saveGate] let a test hold the in-between states open. */
private class GatedRepeatRuleRepository(
    rules: List<RepeatRule>,
) : RepeatRuleRepository {
    val state = MutableStateFlow(rules)
    var saveGate: CompletableDeferred<Unit>? = null
    var failWrites = false

    override fun observeActive(): Flow<List<RepeatRule>> =
        state.map { list ->
            list.filter { it.isActive }.sortedBy { it.nextDueEpochDay }
        }

    override suspend fun getAll(): Result<List<RepeatRule>> = Result.Success(state.value)

    override suspend fun getById(id: RepeatRuleId): Result<RepeatRule?> {
        val rule = state.value.firstOrNull { it.id == id }
        return Result.Success(rule)
    }

    override suspend fun getForRecord(recordId: RecordId): Result<RepeatRule?> =
        Result.Success(state.value.firstOrNull { it.sourceRecordId == recordId && it.isActive })

    override suspend fun upsert(rule: RepeatRule): Result<Unit> {
        state.value = state.value.filterNot { it.id == rule.id } + rule
        return Result.Success(Unit)
    }

    override suspend fun setNextDue(
        id: RepeatRuleId,
        nextDueEpochDay: Long,
    ): Result<Unit> {
        saveGate?.await()
        if (failWrites) return Result.Error("disk full")
        state.value = state.value.map { if (it.id == id) it.copy(nextDueEpochDay = nextDueEpochDay) else it }
        return Result.Success(Unit)
    }

    override suspend fun stop(id: RepeatRuleId): Result<Unit> {
        state.value = state.value.map { if (it.id == id) it.copy(isActive = false) else it }
        return Result.Success(Unit)
    }

    override suspend fun stopForRecord(recordId: RecordId): Result<Unit> {
        state.value = state.value.map { if (it.sourceRecordId == recordId) it.copy(isActive = false) else it }
        return Result.Success(Unit)
    }
}

private fun rule(
    id: String,
    nextDue: Long,
    record: String? = "rec-$id",
) = RepeatRule(
    id = RepeatRuleId(id),
    sourceRecordId = record?.let(::RecordId),
    money = Money(Amount(1_000), CurrencyCode("USD")),
    categoryId = CategoryId("home"),
    note = id,
    frequency = RepeatFrequency.MONTHLY,
    anchorDay = 1,
    anchorMonth = null,
    nextDueEpochDay = nextDue,
)

private fun entry(id: String) =
    FinanceRecord(
        id = RecordId(id),
        money = Money(Amount(500), CurrencyCode("USD")),
        homeCurrencyMoney = Money(Amount(500), CurrencyCode("USD")),
        categoryId = CategoryId("food"),
        type = RecordType.EXPENSE,
        note = null,
        recordedAtEpochMillis = 0L,
    )

/**
 * REQ-PRD-1 R4, R5, R3a — Home's Due/Skip/Delete transitions (TD state matrix, Testing Contract
 * rule 10): every emitted state is recorded, and no empty Due list appears before the data settles.
 */
@OptIn(ExperimentalCoroutinesApi::class)
class HomeCaptureControllerTest {
    private val records: FinanceRecordRepository = mockk(relaxed = true)

    private fun TestScope.controller(repo: GatedRepeatRuleRepository): HomeCaptureController {
        val scope = TestScope(UnconfinedTestDispatcher(testScheduler))
        return HomeCaptureController(
            scope = scope,
            observeDueItems = ObserveDueItemsUseCase(repo) { TODAY },
            skipDue = SkipDueUseCase(repo),
            undoSkip = UndoSkipUseCase(repo),
            markDueLogged = MarkDueLoggedUseCase(repo),
            deleteRecord = DeleteRecordUseCase(records, repo),
            deleteWithUndo = DeleteWithUndo(records, repo),
        )
    }

    private fun List<DueItem>?.ids() = this?.map { it.rule.id.value }

    // R5 / ❷: while rules load the card is not drawn (null), and it never passes through "nothing due".
    @Test
    fun dueItems_stayNullUntilRulesLoad_thenShowOldestFirst() =
        runTest {
            val repo = GatedRepeatRuleRepository(listOf(rule("b", TODAY), rule("a", TODAY - 3)))
            val gate = CompletableDeferred<Unit>()
            val gatedRepo =
                object : RepeatRuleRepository by repo {
                    override fun observeActive(): Flow<List<RepeatRule>> =
                        repo.observeActive().map {
                            gate.await()
                            it
                        }
                }
            val scope = TestScope(UnconfinedTestDispatcher(testScheduler))
            val controller =
                HomeCaptureController(
                    scope,
                    ObserveDueItemsUseCase(gatedRepo) { TODAY },
                    SkipDueUseCase(gatedRepo),
                    UndoSkipUseCase(gatedRepo),
                    MarkDueLoggedUseCase(gatedRepo),
                    DeleteRecordUseCase(records, gatedRepo),
                    DeleteWithUndo(records, gatedRepo),
                )
            val seen = mutableListOf<List<String>?>()
            val job =
                launch(UnconfinedTestDispatcher(testScheduler)) {
                    controller.dueItems.collect { seen += it.ids() }
                }

            controller.start()
            assertEquals(listOf<List<String>?>(null), seen)
            gate.complete(Unit)
            advanceUntilIdle()

            assertEquals(listOf(null, listOf("a", "b")), seen)
            job.cancel()
            scope.cancel()
        }

    // R4 / ❹: Skip removes only that row; the others stay on screen the whole time, and Undo is offered.
    @Test
    fun skip_removesOnlyThatItem_withNoEmptyStateInBetween() =
        runTest {
            val repo = GatedRepeatRuleRepository(listOf(rule("a", TODAY - 3), rule("b", TODAY)))
            val controller = controller(repo)
            controller.start()
            val seen = mutableListOf<List<String>?>()
            val job =
                launch(UnconfinedTestDispatcher(testScheduler)) {
                    controller.dueItems.collect { seen += it.ids() }
                }
            repo.saveGate = CompletableDeferred()

            controller.skip("a", "Rent")
            assertEquals(listOf("a", "b"), seen.last())
            repo.saveGate?.complete(Unit)
            advanceUntilIdle()

            assertEquals(listOf(listOf("a", "b"), listOf("b")), seen)
            assertEquals(HomeSkippedDue(RepeatRuleId("a"), "Rent", TODAY - 3), controller.lastSkip.value)
            job.cancel()
        }

    // R4 / ❹: Undo puts the item back in date order and closes the Undo offer.
    @Test
    fun undo_putsTheSkippedItemBackInDateOrder() =
        runTest {
            val repo = GatedRepeatRuleRepository(listOf(rule("a", TODAY - 3), rule("b", TODAY)))
            val controller = controller(repo)
            controller.start()
            controller.skip("a", "Rent")
            advanceUntilIdle()

            controller.undoLastSkip()
            advanceUntilIdle()

            assertEquals(listOf("a", "b"), controller.dueItems.value.ids())
            assertNull(controller.lastSkip.value)
        }

    // R5 / ❹: the card disappears only once the last item's skip has been saved.
    @Test
    fun skippingTheLastItem_settlesEmptyOnlyAfterTheSave() =
        runTest {
            val repo = GatedRepeatRuleRepository(listOf(rule("a", TODAY)))
            val controller = controller(repo)
            controller.start()
            val seen = mutableListOf<List<String>?>()
            val job =
                launch(UnconfinedTestDispatcher(testScheduler)) {
                    controller.dueItems.collect { seen += it.ids() }
                }
            repo.saveGate = CompletableDeferred()

            controller.skip("a", "Rent")
            assertEquals(listOf("a"), seen.last())
            repo.saveGate?.complete(Unit)
            advanceUntilIdle()

            assertEquals(listOf(listOf("a"), emptyList<String>()), seen)
            job.cancel()
        }

    // R4: a skip that cannot be saved keeps the bill due, offers no Undo and reports once.
    @Test
    fun skip_whenTheSaveFails_keepsTheItemAndReportsIt() =
        runTest {
            val repo = GatedRepeatRuleRepository(listOf(rule("a", TODAY))).apply { failWrites = true }
            val controller = controller(repo)
            controller.start()

            controller.skip("a", "a")
            advanceUntilIdle()

            assertEquals(listOf("a"), controller.dueItems.value.ids())
            assertNull(controller.lastSkip.value)
            assertEquals(HomeOutcome.SKIP_FAILED, controller.outcome.value)
            controller.clearOutcome()
            assertNull(controller.outcome.value)
        }

    // R4 / ❷: Log → save advances the rule from its due date; dismissing QuickLog leaves it due.
    @Test
    fun dueLog_advancesOnlyAfterSave() =
        runTest {
            val repo = GatedRepeatRuleRepository(listOf(rule("a", TODAY - 40)))
            val controller = controller(repo)
            controller.start()

            assertEquals(TODAY - 40, controller.startDueLog("a")?.dueEpochDay)
            controller.finishDueLog(saved = false)
            controller.finishDueLog(saved = true)
            advanceUntilIdle()
            assertEquals(listOf("a"), controller.dueItems.value.ids())

            controller.startDueLog("a")
            controller.finishDueLog(saved = true)
            advanceUntilIdle()
            // TD Q2: counted from the logged due date, so a bill two months late shows its next missed month.
            val expected = RepeatSchedule.nextAfter(RepeatFrequency.MONTHLY, 1, null, TODAY - 40)
            assertEquals(
                expected,
                repo.state.value
                    .single()
                    .nextDueEpochDay,
            )
        }

    // R3a / D9: Delete asks first and says when the entry repeats; nothing is deleted before Confirm.
    @Test
    fun requestDelete_ofARepeatingEntry_asksWithTheRepeatNote() =
        runTest {
            val repo = GatedRepeatRuleRepository(listOf(rule("a", TODAY, record = "rec-1")))
            val controller = controller(repo)
            coEvery { records.getById(RecordId("rec-1")) } returns Result.Success(entry("rec-1"))

            controller.requestDelete("rec-1", "Rent")
            advanceUntilIdle()

            assertEquals(HomeDeleteTarget("rec-1", "Rent", repeats = true), controller.deleteTarget.value)
            assertNull(controller.lastDelete.value)
            coVerify(exactly = 0) { records.delete(any()) }
        }

    // US-HIS-7 (REQ-HIS-2 R10): a plain entry goes at once, with no question, and Undo puts back that very entry.
    @Test
    fun requestDelete_ofAPlainEntry_deletesAtOnce_andUndoBringsItBack() =
        runTest {
            val controller = controller(GatedRepeatRuleRepository(emptyList()))
            val coffee = entry("rec-1")
            coEvery { records.getById(coffee.id) } returns Result.Success(coffee)
            coEvery { records.delete(coffee.id) } returns Result.Success(Unit)
            coEvery { records.restore(coffee) } returns Result.Success(Unit)

            controller.requestDelete("rec-1", "Coffee")
            advanceUntilIdle()
            assertEquals(HomeDeletedEntry(coffee, "Coffee"), controller.lastDelete.value)
            assertNull(controller.deleteTarget.value)
            assertNull(controller.outcome.value)

            controller.undoLastDelete()
            advanceUntilIdle()
            assertNull(controller.lastDelete.value)
            coVerify(exactly = 1) { records.restore(coffee) }
        }

    // The Undo of an earlier delete ending must not take away the one that replaced it.
    @Test
    fun aSecondDelete_keepsItsOwnUndo() =
        runTest {
            val controller = controller(GatedRepeatRuleRepository(emptyList()))
            listOf("a", "b").map(::entry).forEach { entry ->
                coEvery { records.getById(entry.id) } returns Result.Success(entry)
                coEvery { records.delete(entry.id) } returns Result.Success(Unit)
            }
            controller.requestDelete("a", "Coffee")
            advanceUntilIdle()
            val first = controller.lastDelete.value!!
            controller.requestDelete("b", "Bus")
            advanceUntilIdle()

            controller.clearLastDelete(first)

            assertEquals("Bus", controller.lastDelete.value?.title)
        }

    @Test
    fun aDeleteOrUndoThatFails_saysSo() =
        runTest {
            val controller = controller(GatedRepeatRuleRepository(emptyList()))
            val coffee = entry("rec-1")
            coEvery { records.getById(coffee.id) } returns Result.Success(coffee)
            coEvery { records.delete(coffee.id) } returns Result.Error("locked")
            controller.requestDelete("rec-1", "Coffee")
            advanceUntilIdle()
            assertEquals(HomeOutcome.DELETE_FAILED, controller.outcome.value)
            assertNull(controller.lastDelete.value)

            coEvery { records.delete(coffee.id) } returns Result.Success(Unit)
            coEvery { records.restore(coffee) } returns Result.Error("locked")
            controller.requestDelete("rec-1", "Coffee")
            advanceUntilIdle()
            controller.undoLastDelete()
            advanceUntilIdle()
            assertEquals(HomeOutcome.UNDO_FAILED, controller.outcome.value)
        }

    // R3a / C10a: a confirmed delete reports DELETED and stops the repeat; a failure reports FAILED and keeps it.
    @Test
    fun confirmDelete_reportsTheSettledOutcome() =
        runTest {
            val repo = GatedRepeatRuleRepository(listOf(rule("a", TODAY, record = "rec-1")))
            val controller = controller(repo)
            coEvery { records.delete(RecordId("rec-1")) } returns Result.Error("locked")

            controller.confirmDelete(HomeDeleteTarget("rec-1", "Rent", true))
            advanceUntilIdle()
            assertEquals(HomeOutcome.DELETE_FAILED, controller.outcome.value)
            assertTrue(
                repo.state.value
                    .single()
                    .isActive,
            )

            coEvery { records.delete(RecordId("rec-1")) } returns Result.Success(Unit)
            controller.confirmDelete(HomeDeleteTarget("rec-1", "Rent", true))
            advanceUntilIdle()
            assertEquals(HomeOutcome.DELETED, controller.outcome.value)
            assertFalse(
                repo.state.value
                    .single()
                    .isActive,
            )
            assertNull(controller.deleteTarget.value)
        }
}
