package com.arduia.expense.feature.logging.ui

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.tooling.preview.Preview
import com.arduia.expense.data.TaxSettings
import com.arduia.expense.domain.IncludedTax
import com.arduia.expense.domain.RecordType
import com.arduia.expense.domain.TaxPercent
import com.arduia.expense.feature.logging.EntryTax
import com.arduia.expense.feature.logging.R
import com.arduia.expense.feature.logging.ui.preview.ExpenseEntryState
import com.arduia.expense.feature.logging.ui.preview.hasValidExchangeRate
import com.arduia.expense.feature.logging.ui.preview.previewExpenseAmountTyped
import com.arduia.expense.feature.logging.ui.preview.previewExpenseDraft
import com.arduia.expense.shared.CurrencyCatalog
import com.arduia.expense.ui.design.AmountInput
import com.arduia.expense.ui.design.CurrencyPickerContent
import com.arduia.expense.ui.design.DateTimePickerScreen
import com.arduia.expense.ui.design.ProBottomSheetHost
import com.arduia.expense.ui.design.ProToastData
import com.arduia.expense.ui.design.ProToastHost
import com.arduia.expense.ui.design.ProToastKind
import com.arduia.expense.ui.design.TagLinkKind
import com.arduia.expense.ui.design.TagLinkOption
import com.arduia.expense.ui.design.customExpenseCategories
import com.arduia.expense.ui.design.defaultExpenseCategories
import com.arduia.expense.ui.design.rememberLast
import com.arduia.expense.ui.theme.ProArtboard
import com.arduia.expense.ui.theme.ProExpenseTheme
import com.arduia.expense.ui.theme.rememberProReduceMotion
import com.arduia.expense.ui.theme.rememberProRtl
import com.arduia.expense.ui.theme.stepTransition
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Locale

private enum class QuickLogStep {
    DraftPrompt,
    Amount,
    Details,
}

private val currencyOptions =
    CurrencyCatalog.ALL.map {
        com.arduia.expense.ui.design
            .CurrencyOption(it.code, it.name)
    }

private const val LONG_SAVE_MILLIS = 300L

@Composable
fun QuickLogFlow(
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier,
    startState: ExpenseEntryState = ExpenseEntryState(),
    showDraftPrompt: Boolean = false,
    draftAmountLabel: String? = null,
    onSaved: (ExpenseEntryState) -> Unit = { onDismiss() },
    tagEvents: List<TagLinkOption> = emptyList(),
    tagLoans: List<TagLinkOption> = emptyList(),
    defaultCategories: List<Pair<String, String>> = defaultExpenseCategories,
    customCategories: List<Pair<String, String>> = customExpenseCategories,
    // Direction (expense vs income) is derived from the selected category's own type — looked
    // up here, not set via a separate toggle (US-LOG income: "income is part of category only").
    categoryTypes: Map<String, RecordType> = emptyMap(),
    // Editing an existing record must never write it into the resumable-draft slot — otherwise
    // backing out of an edit leaves the record's values behind as a "draft" that a later
    // Continue re-creates as a duplicate (US-HIS-6 "no duplicate rows").
    persistDraft: Boolean = true,
    // How many async saves have failed, counted by the caller. The flow stays mounted on failure
    // (unlike success, which dismisses immediately), so this is the one outcome this composable can
    // reliably surface itself; a count, so a second failure shows again.
    failedSaves: Int = 0,
    // Saving waits while the database is still being updated (REQ-SYNC-3 R35).
    isSaving: Boolean = false,
    // A pre-selected event/loan link (e.g. "Add expense" from an Event card) resolved from a
    // live, asynchronously-loaded tag catalog. It is often still null on first composition —
    // baking it only into `startState` would silently drop it, since `state` below is captured
    // once via `remember` and never re-reads `startState` after that. Re-applied via effect
    // below whenever it transitions from unresolved to resolved.
    initialLinkedTag: TagLinkOption? = null,
    onAddCategory: () -> Unit = {},
    // An expense recorded for a plan item keeps its amount, currency and note (REQ-PLN-1 E5).
    amountAndNoteLocked: Boolean = false,
    // Null until read, and always for a draft shown before unlocking: no tax is offered then.
    taxSettings: TaxSettings? = null,
    onUseAsUsualTax: suspend (TaxPercent) -> Boolean = { true },
) {
    val colors = ProExpenseTheme.colors
    val dimens = ProExpenseTheme.dimensions
    val motion = ProExpenseTheme.motion
    val reduceMotion = rememberProReduceMotion()
    val rtl = rememberProRtl()
    val context = LocalContext.current

    var step by rememberSaveable {
        mutableStateOf(
            if (showDraftPrompt) QuickLogStep.DraftPrompt.name else QuickLogStep.Amount.name,
        )
    }
    // Saveable: Add expense stays on the back stack under Categories and across rotation (REQ-UI-2 C11).
    var state by rememberSaveable(stateSaver = ExpenseEntryStateSaver) { mutableStateOf(startState) }
    var toast by remember { mutableStateOf<ProToastData?>(null) }
    var showDateTimePicker by remember { mutableStateOf(false) }
    var showCurrencySheet by remember { mutableStateOf(false) }
    var taxSheet by remember { mutableStateOf<TaxSheetStart?>(null) }
    val scope = rememberCoroutineScope()
    val tax = state.entryTax(taxSettings)
    val usualTaxPercent = taxSettings?.takeIf { it.enabled }?.usualPercent

    // Picking a category sets the entry's direction to that category's own type — this is the
    // only place direction is decided (US-LOG income: no separate expense/income control).
    fun onCategorySelected(categoryId: String) {
        state =
            state
                .copy(
                    selectedCategoryId = categoryId,
                    type = categoryTypes[categoryId] ?: state.type,
                ).withoutUnofferedTax(taxSettings)
    }

    // The success toast is shown by the destination screen after this flow dismisses (see
    // ExpenseApp) — this composable unmounts too quickly on save for its own toast to ever
    // render. A failed save keeps the flow open, so the error toast is shown here instead.
    LaunchedEffect(failedSaves) {
        if (failedSaves > 0) {
            toast = ProToastData(ProToastKind.Problem, context.getString(R.string.save_failed))
        }
    }

    // Re-applies a pre-selected event/loan link once its async lookup resolves, since it is
    // frequently still null when `state` above captures its initial snapshot (US-PLN-1 "Add
    // expense" pre-tagging). Only applies while the user hasn't already picked a different tag.
    LaunchedEffect(initialLinkedTag) {
        val tag = initialLinkedTag
        if (tag != null && state.linkedTagId == null) {
            state = state.copy(linkedTagId = tag.id, linkedTagKind = tag.kind, linkedTagLabel = tag.title)
        }
    }

    // An expense tagged to an Event is always spend against that event's budget — an income
    // category makes no sense to offer there, so the picker excludes them while the tag is set
    // (checked live, not just for a pre-selected initialLinkedTag, so manually tagging an event
    // via the in-flow "@" picker also narrows the choices).
    val isLinkedToEvent = state.linkedTagKind == TagLinkKind.Event
    val visibleDefaultCategories =
        if (isLinkedToEvent) {
            defaultCategories.filter { (categoryId, _) -> categoryTypes[categoryId] != RecordType.INCOME }
        } else {
            defaultCategories
        }
    val visibleCustomCategories =
        if (isLinkedToEvent) {
            customCategories.filter { (categoryId, _) -> categoryTypes[categoryId] != RecordType.INCOME }
        } else {
            customCategories
        }

    var isLongSave by remember { mutableStateOf(false) }
    LaunchedEffect(isSaving) {
        if (isSaving) delay(LONG_SAVE_MILLIS)
        isLongSave = isSaving
    }

    val currentStep = QuickLogStep.valueOf(step)
    BackHandler {
        if (currentStep == QuickLogStep.Details) step = QuickLogStep.Amount.name else onDismiss()
    }

    // Persist the in-progress entry as a resumable draft so it survives process death or an
    // accidental close — cleared only on a discard or, by the caller, once it is stored; never on backing out.
    LaunchedEffect(state, currentStep) {
        if (persistDraft && currentStep != QuickLogStep.DraftPrompt) {
            ExpenseDraftPrefs.save(context, state)
        }
    }

    Box(
        modifier =
            modifier
                .fillMaxSize()
                .background(colors.paper),
    ) {
        AnimatedContent(
            targetState = currentStep,
            transitionSpec = {
                motion.stepTransition(
                    fromIndex = initialState.ordinal,
                    toIndex = targetState.ordinal,
                    reduceMotion = reduceMotion,
                    rtl = rtl,
                )
            },
            label = "quickLogStep",
        ) { target ->
            when (target) {
                QuickLogStep.DraftPrompt -> {
                    Box(
                        modifier =
                            Modifier
                                .fillMaxSize()
                                .background(colors.scrim)
                                .padding(horizontal = dimens.screenPadding),
                        contentAlignment = Alignment.Center,
                    ) {
                        ExpenseDraftDialog(
                            amountLabel =
                                draftAmountLabel ?: "$${
                                    AmountInput.formatDisplay(
                                        state.rawAmount.ifEmpty { "0" },
                                    )
                                }",
                            onContinue = { step = QuickLogStep.Amount.name },
                            onDiscard = {
                                ExpenseDraftPrefs.clear(context)
                                onDismiss()
                            },
                        )
                    }
                }
                QuickLogStep.Amount -> {
                    AddExpenseAmountScreen(
                        state = state,
                        onClose = onDismiss,
                        amountLocked = amountAndNoteLocked,
                        onKey = { key ->
                            if (!amountAndNoteLocked) {
                                state =
                                    state.copy(
                                        rawAmount =
                                            AmountInput.applyKey(
                                                state.rawAmount,
                                                key,
                                                CurrencyCatalog.fractionDigitsFor(state.currencyCode),
                                            ),
                                        showZeroValidation = false,
                                    )
                            }
                        },
                        onBackspace = {
                            if (!amountAndNoteLocked) {
                                state =
                                    state.copy(
                                        rawAmount = AmountInput.applyBackspace(state.rawAmount),
                                        showZeroValidation = false,
                                    )
                            }
                        },
                        onCategorySelected = { categoryId -> onCategorySelected(categoryId) },
                        onSave = {
                            if (!AmountInput.canProceed(state.rawAmount)) {
                                state = state.copy(showZeroValidation = true)
                            } else if (!state.hasValidExchangeRate() || tax is EntryTax.OverAmount) {
                                // Quick-commit needs a rate and a tax that fits; both are corrected on Details.
                                step = QuickLogStep.Details.name
                            } else {
                                onSaved(state)
                            }
                        },
                        isSaving = isLongSave,
                        onNext = {
                            if (AmountInput.canProceed(state.rawAmount)) {
                                step = QuickLogStep.Details.name
                            } else {
                                state = state.copy(showZeroValidation = true)
                            }
                        },
                        onOpenCurrencySheet = { if (!amountAndNoteLocked) showCurrencySheet = true },
                        defaultCategories = visibleDefaultCategories,
                        customCategories = visibleCustomCategories,
                        tax = tax,
                        onTaxToggle = { state = state.withTaxToggled(taxSettings) },
                    )
                }
                QuickLogStep.Details -> {
                    AddExpenseDetailsScreen(
                        state = state,
                        onBackToAmount = { step = QuickLogStep.Amount.name },
                        onCategorySelected = { categoryId -> onCategorySelected(categoryId) },
                        noteLocked = amountAndNoteLocked,
                        onNoteChange = { note -> if (!amountAndNoteLocked) state = state.copy(note = note) },
                        onDateClick = { showDateTimePicker = true },
                        onExchangeRateChange = { rate -> state = state.copy(exchangeRateRaw = rate) },
                        onOpenTagSheet = { state = state.copy(showTagSheet = true) },
                        onCloseTagSheet = { state = state.copy(showTagSheet = false) },
                        onTagSelected = { option ->
                            state =
                                state.copy(
                                    linkedTagId = option.id,
                                    linkedTagKind = option.kind,
                                    linkedTagLabel = option.title,
                                    includeInExpenseList = true,
                                )
                        },
                        onClearTag = {
                            state =
                                state.copy(
                                    linkedTagId = null,
                                    linkedTagKind = null,
                                    linkedTagLabel = null,
                                    includeInExpenseList = true,
                                )
                        },
                        onIncludeInListChange = { state = state.copy(includeInExpenseList = it) },
                        onSave = { onSaved(state) },
                        isSaving = isLongSave,
                        tagEvents = tagEvents,
                        tagLoans = tagLoans,
                        showTagField = tagEvents.isNotEmpty() || tagLoans.isNotEmpty(),
                        defaultCategories = visibleDefaultCategories,
                        customCategories = visibleCustomCategories,
                        onAddCategory = onAddCategory,
                        tax = tax,
                        usualTaxPercent = usualTaxPercent,
                        onTaxClick = {
                            taxSheet =
                                TaxSheetStart(
                                    paid = state.paid(),
                                    tax = state.tax ?: state.removedTax,
                                    isExisting = state.tax != null,
                                    usualPercent = usualTaxPercent,
                                )
                        },
                    )
                }
            }
        }

        // What is being saved must not change under the user's hands; system back still leaves.
        if (isLongSave) Box(Modifier.matchParentSize().pointerInput(Unit) { detectTapGestures {} })
        ProToastHost(toast = toast, onDismiss = { toast = null })

        DateTimePickerScreen(
            visible = showDateTimePicker,
            initialEpochMillis = state.recordedAtEpochMillis,
            onConfirm = { epochMillis ->
                val calendar = Calendar.getInstance().apply { timeInMillis = epochMillis }
                val dateFormat = SimpleDateFormat("MMMM d, yyyy", Locale.US)
                val timeFormat = SimpleDateFormat("h:mm a", Locale.US)
                state =
                    state.copy(
                        recordedAtEpochMillis = epochMillis,
                        dateLabel = dateFormat.format(calendar.time),
                        timeLabel = timeFormat.format(calendar.time),
                    )
                showDateTimePicker = false
            },
            onDismiss = { showDateTimePicker = false },
        )

        ProBottomSheetHost(
            visible = showCurrencySheet,
            title = stringResource(R.string.currency_sheet_title),
            onClose = { showCurrencySheet = false },
            sheetContent = {
                CurrencyPickerContent(
                    options = currencyOptions,
                    selectedCode = state.currencyCode,
                    onSelected = { code ->
                        state = state.withCurrency(code)
                        showCurrencySheet = false
                    },
                )
            },
        )

        TaxSheetHost(
            start = taxSheet,
            onDone = { entered, newUsualPercent ->
                state = state.copy(tax = entered, removedTax = null)
                taxSheet = null
                if (newUsualPercent != null) {
                    scope.launch {
                        if (!onUseAsUsualTax(newUsualPercent)) {
                            val message = context.getString(R.string.tax_setting_not_saved)
                            toast = ProToastData(ProToastKind.Problem, message)
                        }
                    }
                }
            },
            onRemove = {
                state = state.copy(tax = null, removedTax = null)
                taxSheet = null
            },
            onClose = { taxSheet = null },
        )
    }
}

@Composable
private fun TaxSheetHost(
    start: TaxSheetStart?,
    onDone: (IncludedTax, TaxPercent?) -> Unit,
    onRemove: () -> Unit,
    onClose: () -> Unit,
) {
    // The last content stays while the sheet slides away.
    val shown = rememberLast(start)
    ProBottomSheetHost(
        visible = start != null,
        title = stringResource(R.string.tax_sheet_title),
        onClose = onClose,
        allowTall = true,
        contentPadding = ProExpenseTheme.dimensions.screenPadding,
        containerColor = ProExpenseTheme.colors.paper,
    ) {
        if (shown != null) {
            TaxSheetContent(start = shown, onDone = onDone, onRemove = onRemove, onCancel = onClose)
        }
    }
}

@Preview(
    name = "Quick log — amount",
    widthDp = ProArtboard.PIXEL_9_PRO_WIDTH_DP,
    heightDp = ProArtboard.PIXEL_9_PRO_HEIGHT_DP,
    showBackground = true,
)
@Composable
private fun QuickLogFlowAmountPreview() {
    ProExpenseTheme {
        QuickLogFlow(
            onDismiss = {},
            startState = previewExpenseAmountTyped,
        )
    }
}

@Preview(
    name = "Quick log — draft prompt",
    widthDp = ProArtboard.PIXEL_9_PRO_WIDTH_DP,
    heightDp = ProArtboard.PIXEL_9_PRO_HEIGHT_DP,
    showBackground = true,
)
@Composable
private fun QuickLogFlowDraftPreview() {
    ProExpenseTheme {
        QuickLogFlow(
            onDismiss = {},
            startState = previewExpenseDraft,
            showDraftPrompt = true,
            draftAmountLabel = "$12.50",
        )
    }
}

@Preview(
    name = "Quick log — foreign currency selected",
    widthDp = ProArtboard.PIXEL_9_PRO_WIDTH_DP,
    heightDp = ProArtboard.PIXEL_9_PRO_HEIGHT_DP,
    showBackground = true,
)
@Composable
private fun QuickLogFlowForeignCurrencyPreview() {
    ProExpenseTheme {
        QuickLogFlow(
            onDismiss = {},
            startState = com.arduia.expense.feature.logging.ui.preview.previewExpenseAmountForeignCurrency,
        )
    }
}
