package com.arduia.expense.feature.logging.entry

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import com.arduia.expense.domain.ExchangeRate
import com.arduia.expense.domain.FinanceRecord
import com.arduia.expense.domain.MakerSignature
import com.arduia.expense.domain.Money
import com.arduia.expense.domain.PlanType
import com.arduia.expense.domain.RecordId
import com.arduia.expense.domain.RecordLink
import com.arduia.expense.domain.RecordType
import com.arduia.expense.domain.RepeatRule
import com.arduia.expense.feature.logging.LoggedExpenseHandoff
import com.arduia.expense.feature.logging.LoggingViewModel
import com.arduia.expense.feature.logging.SaveExpenseInput
import com.arduia.expense.feature.logging.SaveExpenseOutcome
import com.arduia.expense.feature.logging.TagOption
import com.arduia.expense.feature.logging.TagOptionKind
import com.arduia.expense.feature.logging.ui.ExpenseDraftPrefs
import com.arduia.expense.feature.logging.ui.QuickLogFlow
import com.arduia.expense.feature.logging.ui.preview.ExpenseEntryState
import com.arduia.expense.shared.Identifiers
import com.arduia.expense.ui.design.AmountInput
import com.arduia.expense.ui.design.PlatformDateFormatter
import com.arduia.expense.ui.design.ProIconGlyph
import com.arduia.expense.ui.design.TagLinkKind
import com.arduia.expense.ui.design.TagLinkOption
import com.arduia.expense.ui.theme.ProExpenseTheme
import kotlinx.coroutines.launch
import org.koin.compose.currentKoinScope
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Locale

interface LoggingFeatureEntry {
    @Composable
    fun QuickLogFlow(
        onDismiss: () -> Unit,
        onSaved: (LoggedExpenseHandoff) -> Unit,
        modifier: Modifier = Modifier,
        currencyCode: String = "USD",
        defaultCategoryId: String = "food",
        initialLinkedEventId: String? = null,
        initialDraftState: ExpenseEntryState? = null,
        homeCurrencySymbol: String = "$",
        homeCurrencyCode: String = currencyCode,
        onSaveFailed: (String) -> Unit = {},
        defaultCategories: List<Pair<String, String>> = emptyList(),
        customCategories: List<Pair<String, String>> = emptyList(),
        categoryTypes: Map<String, RecordType> = emptyMap(),
        onAddCategory: () -> Unit = {},
        // A new entry's date when it is not "now" (REQ-HOME-2 R16: long-press on a Home week day).
        initialRecordedAtEpochMillis: Long? = null,
        // A new entry started from existing values (REQ-PRD-1 R3 Log again, R4 Due → Log); unlike a
        // restored draft it shows no draft prompt, because the user just asked for it while unlocked.
        initialPrefillState: ExpenseEntryState? = null,
    )

    @Composable
    fun EditExpenseFlow(
        recordId: String,
        onDismiss: () -> Unit,
        onSaved: () -> Unit,
        modifier: Modifier = Modifier,
        homeCurrencySymbol: String = "$",
        onSaveFailed: (String) -> Unit = {},
        defaultCategories: List<Pair<String, String>> = emptyList(),
        customCategories: List<Pair<String, String>> = emptyList(),
        categoryTypes: Map<String, RecordType> = emptyMap(),
        onAddCategory: () -> Unit = {},
        amountAndNoteLocked: Boolean = false,
    )
}

internal class LoggingFeatureEntryImpl : LoggingFeatureEntry {
    @Composable
    override fun QuickLogFlow(
        onDismiss: () -> Unit,
        onSaved: (LoggedExpenseHandoff) -> Unit,
        modifier: Modifier,
        currencyCode: String,
        defaultCategoryId: String,
        initialLinkedEventId: String?,
        initialDraftState: ExpenseEntryState?,
        homeCurrencySymbol: String,
        homeCurrencyCode: String,
        onSaveFailed: (String) -> Unit,
        defaultCategories: List<Pair<String, String>>,
        customCategories: List<Pair<String, String>>,
        categoryTypes: Map<String, RecordType>,
        onAddCategory: () -> Unit,
        initialRecordedAtEpochMillis: Long?,
        initialPrefillState: ExpenseEntryState?,
    ) {
        val scope = rememberCoroutineScope()
        val viewModel = rememberLoggingViewModel()
        val uiState by viewModel.uiState.collectAsState()

        // A resumed draft is unauthenticated (US-LOG-7: shown before any PIN check), so it must
        // never expose live event/loan names or amounts via the `@` tag sheet — restrict to
        // exactly what the user already typed until the app is unlocked.
        val restrictSensitiveData = initialDraftState != null
        val tagEvents =
            if (restrictSensitiveData) {
                emptyList()
            } else {
                uiState.tagOptions.toTagLinkOptions(TagOptionKind.EVENT, homeCurrencySymbol)
            }
        val tagLoans =
            if (restrictSensitiveData) {
                emptyList()
            } else {
                uiState.tagOptions.toTagLinkOptions(TagOptionKind.LOAN, homeCurrencySymbol)
            }
        val linkedEvent = initialLinkedEventId?.let { id -> tagEvents.firstOrNull { it.id == id } }
        var failedSaves by remember { mutableIntStateOf(0) }
        var isSaving by remember { mutableStateOf(false) }
        val context = LocalContext.current
        val newRecordId = remember { MakerSignature.typed(Identifiers.newId()).value }

        // A pre-tagged "Add tagged expense" (US-PLN-1) needs the tag catalog resolved before the
        // category picker ever composes — see PendingEventLinkPlaceholder for why.
        if (showPendingEventLinkPlaceholder(initialLinkedEventId, uiState.tagOptionsLoaded, modifier)) return

        com.arduia.expense.feature.logging.ui.QuickLogFlow(
            onDismiss = onDismiss,
            startState =
                (
                    initialDraftState ?: initialPrefillState ?: ExpenseEntryState(
                        currencyCode = currencyCode,
                        homeCurrencyCode = homeCurrencyCode,
                        selectedCategoryId = defaultCategoryId,
                        linkedTagId = linkedEvent?.id,
                        linkedTagKind = linkedEvent?.kind,
                        linkedTagLabel = linkedEvent?.title,
                        // recordedAtEpochMillis default is a fixed preview/screenshot fixture (US-LOG
                        // baselines need a deterministic date) — a brand-new entry must start at "now".
                        recordedAtEpochMillis = initialRecordedAtEpochMillis ?: System.currentTimeMillis(),
                    )
                ).let { it.copy(recordId = it.recordId ?: newRecordId) },
            showDraftPrompt = initialDraftState != null,
            draftAmountLabel = initialDraftState?.let { homeCurrencySymbol + AmountInput.formatDisplay(it.rawAmount) },
            onSaved = { state ->
                if (!isSaving) {
                    isSaving = true
                    scope.launch {
                        when (val outcome = viewModel.save(state.toSaveInput())) {
                            is SaveExpenseOutcome.Saved -> {
                                ExpenseDraftPrefs.clear(context)
                                onSaved(state.toHandoff())
                            }
                            SaveExpenseOutcome.InvalidAmount -> {} // UI already has inline validation
                            SaveExpenseOutcome.InvalidExchangeRate -> {} // UI blocks Save until the rate is valid
                            SaveExpenseOutcome.InvalidTax -> {} // UI opens Details with the reason
                            is SaveExpenseOutcome.Failed -> {
                                failedSaves++
                                onSaveFailed(outcome.message)
                            }
                        }
                        isSaving = false
                    }
                }
            },
            isSaving = isSaving,
            tagEvents = tagEvents,
            tagLoans = tagLoans,
            defaultCategories = defaultCategories,
            customCategories = customCategories,
            categoryTypes = categoryTypes,
            modifier = modifier,
            failedSaves = failedSaves,
            initialLinkedTag = linkedEvent,
            onAddCategory = onAddCategory,
            taxSettings = uiState.taxSettings.takeUnless { restrictSensitiveData },
            onUseAsUsualTax = viewModel::useAsUsualTax,
        )
    }

    @Composable
    override fun EditExpenseFlow(
        recordId: String,
        onDismiss: () -> Unit,
        onSaved: () -> Unit,
        modifier: Modifier,
        homeCurrencySymbol: String,
        onSaveFailed: (String) -> Unit,
        defaultCategories: List<Pair<String, String>>,
        customCategories: List<Pair<String, String>>,
        categoryTypes: Map<String, RecordType>,
        onAddCategory: () -> Unit,
        amountAndNoteLocked: Boolean,
    ) {
        val scope = rememberCoroutineScope()
        val viewModel = rememberLoggingViewModel()
        val uiState by viewModel.uiState.collectAsState()

        val tagEvents = uiState.tagOptions.toTagLinkOptions(TagOptionKind.EVENT, homeCurrencySymbol)
        val tagLoans = uiState.tagOptions.toTagLinkOptions(TagOptionKind.LOAN, homeCurrencySymbol)
        val eventNames =
            uiState.tagOptions
                .filter { it.kind == TagOptionKind.EVENT }
                .associate { it.id to it.eventName.orEmpty() }
        val loanNames =
            uiState.tagOptions
                .filter { it.kind == TagOptionKind.LOAN }
                .associate { it.id to loanLabel(it) }

        var startState by remember(recordId) { mutableStateOf<ExpenseEntryState?>(null) }

        LaunchedEffect(recordId, eventNames, loanNames) {
            viewModel.loadForEdit(recordId)
        }

        val record = uiState.existingRecord
        if (record != null && record.id.value == recordId && startState == null) {
            startState = record.toEntryState(eventNames, loanNames)
        }

        var failedSaves by remember(recordId) { mutableIntStateOf(0) }

        val loaded = startState
        if (loaded != null && record != null) {
            com.arduia.expense.feature.logging.ui.QuickLogFlow(
                onDismiss = onDismiss,
                startState = loaded,
                onSaved = { state ->
                    scope.launch {
                        when (val outcome = viewModel.update(state.toSaveInput())) {
                            is SaveExpenseOutcome.Saved -> onSaved()
                            SaveExpenseOutcome.InvalidAmount -> {}
                            SaveExpenseOutcome.InvalidExchangeRate -> {}
                            SaveExpenseOutcome.InvalidTax -> {}
                            is SaveExpenseOutcome.Failed -> {
                                failedSaves++
                                onSaveFailed(outcome.message)
                            }
                        }
                    }
                },
                tagEvents = tagEvents,
                tagLoans = tagLoans,
                defaultCategories = defaultCategories,
                customCategories = customCategories,
                categoryTypes = categoryTypes,
                modifier = modifier,
                // Editing writes into the existing record via update(), never via the create-path
                // draft slot — persisting it there would surface as a duplicate-creating "Continue"
                // prompt after simply backing out of an edit.
                persistDraft = false,
                failedSaves = failedSaves,
                onAddCategory = onAddCategory,
                amountAndNoteLocked = amountAndNoteLocked,
                taxSettings = uiState.taxSettings,
                onUseAsUsualTax = viewModel::useAsUsualTax,
            )
        }
    }
}

// Renders a neutral placeholder and returns true while a pre-tagged "Add tagged expense"
// (US-PLN-1) link is still resolving — otherwise the category picker briefly renders unfiltered
// (income categories visible) since ExpenseEntryState.linkedTagKind starts null until the async
// tagOptions load lands, then a late effect hides them a frame or more afterward.
@Composable
private fun showPendingEventLinkPlaceholder(
    initialLinkedEventId: String?,
    tagOptionsLoaded: Boolean,
    modifier: Modifier,
): Boolean {
    val pending = initialLinkedEventId != null && !tagOptionsLoaded
    if (pending) Box(modifier = modifier.fillMaxSize().background(ProExpenseTheme.colors.paper))
    return pending
}

@Composable
private fun rememberLoggingViewModel(): LoggingViewModel {
    val scope = currentKoinScope()
    val viewModel = remember { scope.get<LoggingViewModel>() }
    DisposableEffect(viewModel) {
        onDispose { viewModel.onCleared() }
    }
    return viewModel
}

private fun List<TagOption>.toTagLinkOptions(
    kind: TagOptionKind,
    currencySymbol: String,
): List<TagLinkOption> =
    // Closed events can't take new links (US-PLN-1) — exclude them from what's selectable here.
    // Loan/event *names* for an already-linked record are still resolved from the full,
    // unfiltered tagOptions list elsewhere, so this never breaks an existing closed-event link.
    filter { it.kind == kind && (kind != TagOptionKind.EVENT || !it.eventIsClosed) }.map { option ->
        when (kind) {
            TagOptionKind.EVENT ->
                TagLinkOption(
                    id = option.id,
                    title = option.eventName.orEmpty(),
                    subtitle =
                        if (option.eventStartEpochMillis == null || option.eventEndEpochMillis == null) {
                            ""
                        } else {
                            PlatformDateFormatter.shortDateLabel(option.eventStartEpochMillis) + " - " +
                                PlatformDateFormatter.shortDateLabel(option.eventEndEpochMillis)
                        },
                    kind = TagLinkKind.Event,
                    glyph = option.planType.glyph(),
                )
            TagOptionKind.LOAN ->
                TagLinkOption(
                    id = option.id,
                    title = loanLabel(option),
                    subtitle = AmountInput.formatMoney(option.loanAmountCents ?: 0L, currencySymbol),
                    kind = TagLinkKind.Loan,
                )
        }
    }

// Same glyphs the Plans hub uses for each plan type (PlanKind).
private fun PlanType?.glyph(): ProIconGlyph =
    when (this) {
        PlanType.TRIP -> ProIconGlyph.Plane
        PlanType.GROUP -> ProIconGlyph.People
        else -> ProIconGlyph.Calendar
    }

private fun loanLabel(option: TagOption): String {
    val direction = if (option.loanIsOwedToMe == true) "Lent" else "Owe"
    return "$direction · ${option.loanPersonName.orEmpty()}"
}

private fun ExpenseEntryState.toSaveInput(): SaveExpenseInput =
    SaveExpenseInput(
        rawAmount = rawAmount,
        currencyCode = currencyCode,
        categoryId = selectedCategoryId,
        note = note,
        recordedAtEpochMillis = recordedAtEpochMillis,
        linkTagId = linkedTagId,
        linkTagKind =
            when (linkedTagKind) {
                TagLinkKind.Event -> TagOptionKind.EVENT
                TagLinkKind.Loan -> TagOptionKind.LOAN
                null -> null
            },
        homeCurrencyCode = homeCurrencyCode,
        exchangeRateRaw = exchangeRateRaw,
        type = type,
        includeInExpenseList = includeInExpenseList,
        tax = tax,
        recordId = recordId?.let(::RecordId),
    )

object LoggingFeatureUi : LoggingFeatureEntry by LoggingFeatureEntryImpl()

private fun ExpenseEntryState.toHandoff(): LoggedExpenseHandoff =
    LoggedExpenseHandoff(
        categoryId = selectedCategoryId,
        note = note,
        rawAmount = rawAmount,
        timeLabel = timeLabel,
        linkedTagLabel = linkedTagLabel,
        currencyCode = currencyCode,
        type = type,
    )

private fun FinanceRecord.toEntryState(
    eventNames: Map<String, String>,
    loanNames: Map<String, String>,
): ExpenseEntryState {
    val (tagId, tagKind, tagLabel) =
        when (val current = link) {
            is RecordLink.ToPlan -> Triple(current.planId.value, TagLinkKind.Event, eventNames[current.planId.value])
            is RecordLink.ToLoan -> Triple(current.loanId.value, TagLinkKind.Loan, loanNames[current.loanId.value])
            else -> Triple(null, null, null)
        }
    return entryStateOf(money, homeCurrencyMoney, categoryId.value, note, type, recordedAtEpochMillis).copy(
        linkedTagId = tagId,
        linkedTagKind = tagKind,
        linkedTagLabel = tagLabel,
        includeInExpenseList = (link as? RecordLink.ToPlan)?.personal != false,
        tax = tax,
    )
}

/** REQ-PRD-1 R3 Log again: the entry's amount, currency, category and note, dated [recordedAtEpochMillis]; no tag. */
fun FinanceRecord.toCopyEntryState(recordedAtEpochMillis: Long): ExpenseEntryState =
    entryStateOf(money, homeCurrencyMoney, categoryId.value, note, type, recordedAtEpochMillis)

/** REQ-PRD-1 R4 Due → Log: the rule's amount, currency, category and note, dated [recordedAtEpochMillis]. */
fun RepeatRule.toDueEntryState(
    recordedAtEpochMillis: Long,
    homeCurrencyCode: String,
): ExpenseEntryState =
    entryStateOf(money, null, categoryId.value, note, RecordType.EXPENSE, recordedAtEpochMillis)
        .copy(recordId = MakerSignature.bill(id, nextDueEpochDay).value)
        .let { state ->
            // The rule keeps no rate; a foreign-currency bill asks for today's rate instead of assuming 1.
            if (state.currencyCode == homeCurrencyCode) {
                state.copy(homeCurrencyCode = homeCurrencyCode)
            } else {
                state.copy(homeCurrencyCode = homeCurrencyCode, exchangeRateRaw = "")
            }
        }

/**
 * REQ-PLN-4 S8 — an expense started from a plan (record an item, a group's Add Expense): the item's cost and
 * title, written in the plan's [currencyCode] so it counts toward the plan, dated now;
 * a foreign currency asks for a rate.
 */
fun planEntryState(
    costRaw: String,
    title: String,
    currencyCode: String,
    homeCurrencyCode: String,
    categoryId: String,
    recordedAtEpochMillis: Long,
): ExpenseEntryState {
    val calendar = Calendar.getInstance().apply { timeInMillis = recordedAtEpochMillis }
    return ExpenseEntryState(
        rawAmount = costRaw,
        selectedCategoryId = categoryId,
        note = title,
        dateLabel = SimpleDateFormat("MMMM d, yyyy", Locale.US).format(calendar.time),
        timeLabel = SimpleDateFormat("h:mm a", Locale.US).format(calendar.time),
        recordedAtEpochMillis = recordedAtEpochMillis,
        currencyCode = currencyCode,
        homeCurrencyCode = homeCurrencyCode,
        exchangeRateRaw = if (currencyCode == homeCurrencyCode) "1" else "",
    )
}

private fun entryStateOf(
    money: Money,
    homeMoney: Money?,
    categoryId: String,
    note: String?,
    type: RecordType,
    recordedAtEpochMillis: Long,
): ExpenseEntryState {
    val calendar = Calendar.getInstance().apply { timeInMillis = recordedAtEpochMillis }
    // A foreign entry without a usable rate asks for one instead of assuming 1.
    val exchangeRateRaw =
        if (homeMoney == null || homeMoney.currency == money.currency) {
            "1"
        } else {
            ExchangeRate.between(money, homeMoney)?.toInputString().orEmpty()
        }
    return ExpenseEntryState(
        rawAmount =
            if (money.amount.valueInCents % 100 == 0L) {
                (money.amount.valueInCents / 100).toString()
            } else {
                String.format(Locale.US, "%.2f", money.amount.valueInCents / 100.0)
            },
        selectedCategoryId = categoryId,
        note = note.orEmpty(),
        dateLabel = SimpleDateFormat("MMMM d, yyyy", Locale.US).format(calendar.time),
        timeLabel = SimpleDateFormat("h:mm a", Locale.US).format(calendar.time),
        recordedAtEpochMillis = recordedAtEpochMillis,
        currencyCode = money.currency.code,
        homeCurrencyCode = (homeMoney ?: money).currency.code,
        exchangeRateRaw = exchangeRateRaw,
        type = type,
    )
}
