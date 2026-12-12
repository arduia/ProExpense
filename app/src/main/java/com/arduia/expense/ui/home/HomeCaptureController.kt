package com.arduia.expense.ui.home

import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import com.arduia.expense.data.RepeatRuleRepository
import com.arduia.expense.data.Result
import com.arduia.expense.domain.BudgetAlert
import com.arduia.expense.domain.DueItem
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
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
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

/** What Home reports once a delete has settled (REQ-PRD-1 R3a). */
/** A Home action's settled result, shown once as a toast. */
enum class HomeOutcome { DELETED, DELETE_FAILED, SKIP_FAILED }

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
    private val repeatRules: RepeatRuleRepository,
) {
    private val _dueItems = MutableStateFlow<List<DueItem>?>(null)

    /** null until the rules have loaded, so the card never flashes in or out on start (R5). */
    val dueItems: StateFlow<List<DueItem>?> = _dueItems.asStateFlow()

    private val _lastSkip = MutableStateFlow<HomeSkippedDue?>(null)
    val lastSkip: StateFlow<HomeSkippedDue?> = _lastSkip.asStateFlow()

    private val _deleteTarget = MutableStateFlow<HomeDeleteTarget?>(null)
    val deleteTarget: StateFlow<HomeDeleteTarget?> = _deleteTarget.asStateFlow()

    private val _outcome = MutableStateFlow<HomeOutcome?>(null)
    val outcome: StateFlow<HomeOutcome?> = _outcome.asStateFlow()

    /** The due item a QuickLog opened from Due → Log belongs to; cleared on save or dismiss. */
    var pendingDueLog: DueItem? = null
        private set

    fun start() {
        scope.launch { observeDueItems().collect { _dueItems.value = it } }
    }

    fun skip(
        ruleId: String,
        title: String,
    ) {
        _dueItems.value?.firstOrNull { it.rule.id.value == ruleId }?.let { item ->
            scope.launch {
                val result = skipDue(item)
                when (result) {
                    is Result.Success -> _lastSkip.value = HomeSkippedDue(item.rule.id, title, result.data)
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
        return pendingDueLog
    }

    /** QuickLog closed: a save marks the pending due date logged; a dismiss leaves it due. */
    fun finishDueLog(saved: Boolean) {
        val item = pendingDueLog
        pendingDueLog = null
        if (saved && item != null) {
            scope.launch { markDueLogged(item.rule.id, item.dueEpochDay) }
        }
    }

    fun requestDelete(
        recordId: String,
        title: String,
    ) {
        scope.launch {
            val repeats = (repeatRules.getForRecord(RecordId(recordId)) as? Result.Success)?.data != null
            _deleteTarget.value = HomeDeleteTarget(recordId, title, repeats)
        }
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
    repeatRules: RepeatRuleRepository = koinInject(),
): HomeCaptureController {
    val scope = rememberCoroutineScope()
    return remember {
        HomeCaptureController(scope, observeDueItems, skipDue, undoSkip, markDueLogged, deleteRecord, repeatRules)
            .also { it.start() }
    }
}

/** REQ-PRD-1 R5: a due item as the Due card shows it. */
internal fun DueItem.toHomeDueItem(
    categoryNames: Map<String, String>,
    nowEpochMillis: Long,
): HomeDueItem {
    val dueMillis = dueDateTimeMillisInSystemZone(dueEpochDay, nowEpochMillis)
    return HomeDueItem(
        ruleId = rule.id.value,
        categoryId = rule.categoryId.value,
        title =
            rule.note?.trim()?.takeIf { it.isNotEmpty() }
                ?: resolveCategoryLabel(rule.categoryId.value, categoryNames),
        amount = AmountInput.formatMoney(rule.money.amount.valueInCents, currencySymbol(rule.money.currency.code)),
        frequency = rule.frequency,
        dueDateLabel = SimpleDateFormat("MMM d", Locale.getDefault()).format(Date(dueMillis)),
        isDueToday = !overdue,
        overdue = overdue,
    )
}

/** REQ-PRD-1 R21: the banner state for this month's expense spend against the monthly budget. */
internal fun homeBudgetAlertState(
    spentCents: Long,
    budgetCents: Long?,
    symbol: String,
): HomeBudgetAlertState =
    HomeBudgetAlertState(
        alert = BudgetAlert.from(spentCents, budgetCents),
        percentUsed = BudgetAlert.percentUsed(spentCents, budgetCents),
        spentLabel = AmountInput.formatMoney(spentCents, symbol),
        budgetLabel = AmountInput.formatMoney(budgetCents ?: 0L, symbol),
    )

/** "Dec 1" for an epoch day, in the phone's locale and time zone. */
internal fun dueDayLabel(epochDay: Long): String =
    SimpleDateFormat("MMM d", Locale.getDefault()).format(Date(dueDateTimeMillisInSystemZone(epochDay, 0L)))
