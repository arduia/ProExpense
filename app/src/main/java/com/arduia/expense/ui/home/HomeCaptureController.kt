package com.arduia.expense.ui.home

import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import com.arduia.expense.data.DeleteWithUndo
import com.arduia.expense.data.Result
import com.arduia.expense.domain.DueItem
import com.arduia.expense.domain.FinanceRecord
import com.arduia.expense.domain.RecordId
import com.arduia.expense.domain.RepeatRuleId
import com.arduia.expense.feature.logging.DeleteRecordUseCase
import com.arduia.expense.feature.logging.MarkDueLoggedUseCase
import com.arduia.expense.feature.logging.ObserveDueItemsUseCase
import com.arduia.expense.feature.logging.SkipDueUseCase
import com.arduia.expense.feature.logging.UndoSkipUseCase
import com.arduia.expense.feature.logging.dueDateTimeMillisInSystemZone
import com.arduia.expense.ui.design.AmountInput
import com.arduia.expense.ui.design.currencySymbol
import com.arduia.expense.ui.design.resolveCategoryLabel
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.launch
import org.koin.compose.koinInject
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/** The Skip this time that Undo can still put back (REQ-PRD-1 R4). */
data class HomeSkippedDue(
    val ruleId: RepeatRuleId,
    val title: String,
    val skippedEpochDay: Long,
)

/** The deleted entry that Undo can still bring back (REQ-HIS-2 R10). */
data class HomeDeletedEntry(
    val record: FinanceRecord,
    val title: String,
)

/** A Home action's settled result, shown once as a toast (REQ-PRD-1 R3a, R4). */
enum class HomeOutcome { DELETED, DELETE_FAILED, UNDO_FAILED, SKIP_FAILED, LOG_FAILED }

/**
 * Home's phase A state that changes on a user action: due items, the Skip/Undo window, the delete
 * confirmation and the Due → Log hand-off. Kept apart from `ExpenseApp` so each transition is tested.
 */
class HomeCaptureController(
    private val scope: CoroutineScope,
    private val observeDueItems: ObserveDueItemsUseCase,
    private val skipDue: SkipDueUseCase,
    private val undoSkip: UndoSkipUseCase,
    private val markDueLogged: MarkDueLoggedUseCase,
    private val deleteRecord: DeleteRecordUseCase,
    private val deleteWithUndo: DeleteWithUndo,
) {
    private val _dueItems = MutableStateFlow<List<DueItem>?>(null)

    /** null until the rules have loaded, so the card never flashes in or out on start (R5). */
    val dueItems: StateFlow<List<DueItem>?> = _dueItems.asStateFlow()

    private val _lastSkip = MutableStateFlow<HomeSkippedDue?>(null)
    val lastSkip: StateFlow<HomeSkippedDue?> = _lastSkip.asStateFlow()

    private val _deleteTarget = MutableStateFlow<HomeDeleteTarget?>(null)
    val deleteTarget: StateFlow<HomeDeleteTarget?> = _deleteTarget.asStateFlow()

    private val _lastDelete = MutableStateFlow<HomeDeletedEntry?>(null)
    val lastDelete: StateFlow<HomeDeletedEntry?> = _lastDelete.asStateFlow()

    private val _outcome = MutableStateFlow<HomeOutcome?>(null)
    val outcome: StateFlow<HomeOutcome?> = _outcome.asStateFlow()

    private val _settling = MutableStateFlow<DueItem?>(null)

    /**
     * The bill being logged. Its entry and its new due date are saved one after the other, so Home keeps
     * its figures until the bill has moved (REQ-HOME-4 R27).
     */
    val settling: StateFlow<DueItem?> = _settling.asStateFlow()

    /** The due item a QuickLog opened from Due → Log belongs to; cleared on save or dismiss. */
    var pendingDueLog: DueItem? = null
        private set

    private var reading: Job? = null

    /** Also reads again after a failed read; Home's card shows the error (REQ-HOME-4 R28). */
    fun start() {
        reading?.cancel()
        reading = scope.launch { observeDueItems().catch { }.collect { _dueItems.value = it } }
    }

    fun skip(
        ruleId: String,
        title: String,
    ) {
        _dueItems.value?.firstOrNull { it.rule.id.value == ruleId }?.let { item ->
            scope.launch {
                val result = skipDue(item)
                when (result) {
                    is Result.Success -> {
                        _lastDelete.value = null
                        _lastSkip.value = HomeSkippedDue(item.rule.id, title, result.data)
                    }
                    is Result.Error -> _outcome.value = HomeOutcome.SKIP_FAILED
                }
            }
        }
    }

    fun undoLastSkip() {
        _lastSkip.value?.let { skipped ->
            _lastSkip.value = null
            scope.launch { undoSkip(skipped.ruleId, skipped.skippedEpochDay) }
        }
    }

    fun clearLastSkip() {
        _lastSkip.value = null
    }

    fun startDueLog(ruleId: String): DueItem? {
        pendingDueLog = _dueItems.value?.firstOrNull { it.rule.id.value == ruleId }
        _settling.value = pendingDueLog
        return pendingDueLog
    }

    /** QuickLog closed: a save marks the pending due date logged; a dismiss leaves it due. */
    fun finishDueLog(saved: Boolean) {
        val item = pendingDueLog
        pendingDueLog = null
        if (saved && item != null) {
            scope.launch {
                if (markDueLogged(item.rule.id, item.dueEpochDay) is Result.Error) {
                    _settling.value = null
                    _outcome.value = HomeOutcome.LOG_FAILED
                }
            }
        } else {
            _settling.value = null
        }
    }

    /** Swipe → Delete, on Home and in the Journal: gone at once with Undo, or asks first (REQ-HIS-2 R10). */
    fun requestDelete(
        recordId: String,
        title: String,
    ) {
        scope.launch {
            when (val outcome = deleteWithUndo.request(RecordId(recordId))) {
                is DeleteWithUndo.Outcome.Deleted -> {
                    _lastSkip.value = null
                    _lastDelete.value = HomeDeletedEntry(outcome.record, title)
                }
                is DeleteWithUndo.Outcome.NeedsConfirmation ->
                    _deleteTarget.value = HomeDeleteTarget(recordId, title, outcome.repeats)
                DeleteWithUndo.Outcome.Failed -> _outcome.value = HomeOutcome.DELETE_FAILED
            }
        }
    }

    fun undoLastDelete() {
        _lastDelete.value?.let { deleted ->
            _lastDelete.value = null
            scope.launch {
                if (deleteWithUndo.undo(deleted.record) is Result.Error) _outcome.value = HomeOutcome.UNDO_FAILED
            }
        }
    }

    /** The Undo window of [entry] ended; a later delete keeps its own. */
    fun clearLastDelete(entry: HomeDeletedEntry) {
        _lastDelete.compareAndSet(entry, null)
    }

    fun dismissDelete() {
        _deleteTarget.value = null
    }

    fun confirmDelete(target: HomeDeleteTarget) {
        _deleteTarget.value = null
        scope.launch {
            _outcome.value =
                when (deleteRecord(RecordId(target.recordId))) {
                    is Result.Success -> HomeOutcome.DELETED
                    is Result.Error -> HomeOutcome.DELETE_FAILED
                }
        }
    }

    fun clearOutcome() {
        _outcome.value = null
    }
}

@Composable
fun rememberHomeCaptureController(
    observeDueItems: ObserveDueItemsUseCase = koinInject(),
    skipDue: SkipDueUseCase = koinInject(),
    undoSkip: UndoSkipUseCase = koinInject(),
    markDueLogged: MarkDueLoggedUseCase = koinInject(),
    deleteRecord: DeleteRecordUseCase = koinInject(),
    deleteWithUndo: DeleteWithUndo = koinInject(),
): HomeCaptureController {
    val scope = rememberCoroutineScope()
    return remember {
        HomeCaptureController(scope, observeDueItems, skipDue, undoSkip, markDueLogged, deleteRecord, deleteWithUndo)
            .also { it.start() }
    }
}

/** REQ-PRD-1 R5, REQ-HOME-4 R17: a due item as Home's Bills section shows it. */
internal fun DueItem.toHomeDueItem(
    categoryNames: Map<String, String>,
    todayEpochDay: Long,
): HomeDueItem =
    HomeDueItem(
        ruleId = rule.id.value,
        categoryId = rule.categoryId.value,
        title =
            rule.note?.trim()?.takeIf { it.isNotEmpty() }
                ?: resolveCategoryLabel(rule.categoryId.value, categoryNames),
        amount = AmountInput.formatMoney(rule.money.amount.valueInCents, currencySymbol(rule.money.currency.code)),
        daysLate = (todayEpochDay - dueEpochDay).coerceAtLeast(0).toInt(),
    )

/** "Dec 1" for an epoch day, in the phone's locale and time zone. */
internal fun dueDayLabel(epochDay: Long): String =
    SimpleDateFormat("MMM d", Locale.getDefault()).format(Date(dueDateTimeMillisInSystemZone(epochDay, 0L)))
