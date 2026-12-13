package com.arduia.expense.feature.sharedcost.ui

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.Saver
import androidx.compose.runtime.saveable.listSaver
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.tooling.preview.Preview
import com.arduia.expense.domain.Friend
import com.arduia.expense.domain.FriendMatcher
import com.arduia.expense.domain.FriendPicture
import com.arduia.expense.domain.PersonKey
import com.arduia.expense.feature.sharedcost.R
import com.arduia.expense.feature.sharedcost.SharedCostSplitLogic
import com.arduia.expense.feature.sharedcost.SharedSplitMode
import com.arduia.expense.feature.sharedcost.ui.preview.EventOptionUi
import com.arduia.expense.feature.sharedcost.ui.preview.SharedCostHistoryItemUi
import com.arduia.expense.feature.sharedcost.ui.preview.SharedCostParticipantUi
import com.arduia.expense.feature.sharedcost.ui.preview.SharedCostUiState
import com.arduia.expense.feature.sharedcost.ui.preview.SplitPeopleUi
import com.arduia.expense.feature.sharedcost.ui.preview.previewSharedHistoryItems
import com.arduia.expense.feature.sharedcost.ui.preview.previewSharedInputEqual
import com.arduia.expense.ui.design.FriendOption
import com.arduia.expense.ui.design.AmountInput
import com.arduia.expense.ui.design.ProAlertDialog
import com.arduia.expense.ui.design.ProBottomSheetHost
import com.arduia.expense.ui.design.ProButtonVariant
import com.arduia.expense.ui.design.ProIconGlyph
import com.arduia.expense.ui.design.ProToastAction
import com.arduia.expense.ui.design.ProToastHost
import com.arduia.expense.ui.theme.ProArtboard
import com.arduia.expense.ui.theme.ProExpenseTheme
import com.arduia.expense.ui.theme.rememberProReduceMotion
import com.arduia.expense.ui.theme.rememberProRtl
import com.arduia.expense.ui.theme.stepTransition

private enum class SharedCostStep {
    // Deep-link placeholder while initialViewingId's detail is still loading — a distinct step
    // (not a boolean read inside History's branch) so AnimatedContent's exiting content can never
    // flip to the real list mid-transition: Compose recomposes an exiting AnimatedContent slot
    // using its live captured `target`, so a boolean gate read from *ambient* state inside a
    // History branch would still see the gate flip and render the real list while fading out.
    Loading,
    History,
    Archived,
    Input,
    Summary,
}

private data class SharedCostDraft(
    val rawTotal: String = "",
    val note: String = "",
    val peopleCount: Int = 2,
    // Custom is the default so a fresh split starts with an editable per-person amount already
    // seeded evenly (via syncCustomShares) — Equal remains one tap away via the segmented toggle.
    val mode: SharedSplitMode = SharedSplitMode.Custom,
    // Deliberately empty, not pre-filled with English "Person N" defaults — every construction
    // site immediately calls .withParticipants(nameTemplate, firstPersonName), and syncNames
    // only (re)generates names when the list size doesn't already match peopleCount, so a
    // non-empty default here would permanently freeze the very first render's names in the
    // non-localized fallback.
    val names: List<String> = emptyList(),
    val customShareRaws: List<String> = emptyList(),
    val showZeroValidation: Boolean = false,
    val amountConfirmed: Boolean = false,
    // Off by default (US-SHC-4) — a split only counts toward the user's own spend totals once
    // they explicitly opt in, mirroring Debt's "record as transaction" toggle.
    val recordAsTransaction: Boolean = false,
    val payerIndex: Int = 0,
    val settledIndices: Set<Int> = emptySet(),
    val eventId: String? = null,
) {
    fun toUiState(
        currencySymbol: String,
        nameTemplate: String,
    ): SharedCostUiState {
        // `names` is already fully synced by withParticipants() at every mutation site, so
        // buildParticipants' own internal sync is a no-op here — firstPersonName ("You" for
        // participant #1) only matters at the withParticipants()/resolveNames() call sites below.
        val participants =
            SharedCostSplitLogic
                .buildParticipants(
                    rawTotal = rawTotal,
                    peopleCount = peopleCount,
                    mode = mode,
                    names = names,
                    customShareRaws = customShareRaws,
                    currencySymbol = currencySymbol,
                    nameTemplate = nameTemplate,
                ).map { (name, share) -> SharedCostParticipantUi(name, share) }
        return SharedCostUiState(
            rawTotal = rawTotal,
            note = note,
            peopleCount = peopleCount,
            mode = mode,
            participants = participants,
            showZeroValidation = showZeroValidation,
            shareRaws = customShareRaws,
            amountConfirmed = amountConfirmed,
            recordAsTransaction = recordAsTransaction,
            payerIndex = payerIndex,
            settledIndices = settledIndices,
            eventId = eventId,
        )
    }
}

/**
 * Flattened into a plain [List] (Bundle-safe primitives only) so the entire in-progress split
 * survives process death — US-SHC-2's NFR promises custom shares survive it "the same as any
 * other draft input", but a bare `remember` (the previous state) is wiped on rotation or the
 * process being killed in the background.
 */
private val SharedCostDraftSaver: Saver<SharedCostDraft, Any> =
    listSaver(
        save = { draft ->
            listOf(
                draft.rawTotal,
                draft.note,
                draft.peopleCount,
                draft.mode.name,
                draft.names.size,
            ) + draft.names + listOf(draft.customShareRaws.size) + draft.customShareRaws +
                listOf(
                    draft.showZeroValidation,
                    draft.amountConfirmed,
                    draft.recordAsTransaction,
                    draft.payerIndex,
                    draft.eventId.orEmpty(),
                ) +
                draft.settledIndices.sorted()
        },
        restore = { saved ->
            var i = 0
            val rawTotal = saved[i++] as String
            val note = saved[i++] as String
            val peopleCount = saved[i++] as Int
            val mode = SharedSplitMode.valueOf(saved[i++] as String)
            val namesSize = saved[i++] as Int
            val names = (0 until namesSize).map { saved[i++] as String }
            val sharesSize = saved[i++] as Int
            val customShareRaws = (0 until sharesSize).map { saved[i++] as String }
            val showZeroValidation = saved[i++] as Boolean
            val amountConfirmed = saved[i++] as Boolean
            val recordAsTransaction = saved[i++] as Boolean
            val payerIndex = saved[i++] as Int
            val eventId = (saved[i++] as String).ifEmpty { null }
            val settledIndices = saved.drop(i).map { it as Int }.toSet()
            SharedCostDraft(
                rawTotal = rawTotal,
                note = note,
                peopleCount = peopleCount,
                mode = mode,
                names = names,
                customShareRaws = customShareRaws,
                showZeroValidation = showZeroValidation,
                amountConfirmed = amountConfirmed,
                recordAsTransaction = recordAsTransaction,
                payerIndex = payerIndex,
                settledIndices = settledIndices,
                eventId = eventId,
            )
        },
    )

private fun SharedCostDraft.withParticipants(
    nameTemplate: String,
    firstPersonName: String,
): SharedCostDraft =
    copy(
        names = SharedCostSplitLogic.syncNames(names, peopleCount, nameTemplate, firstPersonName),
        customShareRaws = SharedCostSplitLogic.syncCustomShares(customShareRaws, peopleCount, rawTotal),
    )

/** Used by the people-count +/- stepper: unlike [withParticipants], this always re-splits every
 *  share evenly across the new [SharedCostDraft.peopleCount] rather than preserving old custom
 *  values — Equal mode is already even automatically, so this is what actually changes on a
 *  Custom split. */
private fun SharedCostDraft.withEvenParticipants(
    nameTemplate: String,
    firstPersonName: String,
): SharedCostDraft =
    copy(
        names = SharedCostSplitLogic.syncNames(names, peopleCount, nameTemplate, firstPersonName),
        customShareRaws = SharedCostSplitLogic.evenShareRaws(peopleCount, rawTotal),
    )

/** A new split started from Voice (REQ-PRD-1 R7): [rawTotal] as typed, [peopleCount] within 2–20 (US-SHC-3). */
data class SplitPrefill(
    val rawTotal: String,
    val peopleCount: Int,
    val note: String,
)

private fun SplitPrefill.toDraft(
    nameTemplate: String,
    firstPersonName: String,
): SharedCostDraft =
    SharedCostDraft(
        rawTotal = rawTotal,
        note = note,
        peopleCount = peopleCount,
        amountConfirmed = true,
    ).withParticipants(nameTemplate, firstPersonName)

private fun SharedCostUiState.toDraft(
    nameTemplate: String,
    firstPersonName: String,
): SharedCostDraft =
    SharedCostDraft(
        rawTotal = rawTotal,
        note = note,
        peopleCount = peopleCount,
        mode = mode,
        names = participants.map { it.name },
        customShareRaws = shareRaws,
        // A split loaded from History already has a finalized amount — its Edit action must land
        // on the detail screen (people/mode/participants), not the amount keypad. The keypad stays
        // reachable via the total's own edit icon (onEditAmount flips this back to false).
        amountConfirmed = true,
        recordAsTransaction = recordAsTransaction,
        payerIndex = payerIndex,
        settledIndices = settledIndices,
        eventId = eventId,
    ).withParticipants(nameTemplate, firstPersonName)

@Composable
fun SharedCostsFlow(
    onDismiss: () -> Unit,
    friends: List<Friend> = emptyList(),
    recentFriendKeys: List<String> = emptyList(),
    history: List<SharedCostHistoryItemUi> = previewSharedHistoryItems,
    archivedHistory: List<SharedCostHistoryItemUi> = emptyList(),
    isLoading: Boolean = false,
    sharedCostDetails: Map<String, SharedCostUiState> = emptyMap(),
    onSaveSplit: (
        title: String,
        rawTotal: String,
        mode: SharedSplitMode,
        names: List<String>,
        customShareRaws: List<String>,
        recordAsTransaction: Boolean,
        people: SplitPeopleUi,
    ) -> Unit = { _, _, _, _, _, _, _ -> },
    onUpdateSplit: (
        id: String,
        title: String,
        rawTotal: String,
        mode: SharedSplitMode,
        names: List<String>,
        customShareRaws: List<String>,
        recordAsTransaction: Boolean,
        people: SplitPeopleUi,
    ) -> Unit = { _, _, _, _, _, _, _, _ -> },
    onDeleteSplit: (id: String) -> Unit = {},
    onArchiveSplit: (id: String) -> Unit = {},
    onUnarchiveSplit: (id: String) -> Unit = {},
    modifier: Modifier = Modifier,
    savedToastMessage: String? = null,
    onSaved: () -> Unit = {},
    homeCurrencySymbol: String = "$",
    // Deep-open a specific split's read-only Summary on first composition, once its detail has
    // loaded — set by Recents/Journal when a Split-kind row is tapped, bypassing History.
    initialViewingId: String? = null,
    // Non-null only when initialViewingId came from a deep link whose origin (Journal, Home
    // Recents) should be returned to directly on back, instead of SharedCostsHistoryScreen.
    deepLinkBackLabel: String? = null,
    onDeepLinkBack: (() -> Unit)? = null,
    // Set by Home's Split quick-access tile so the flow opens straight on the New Split amount
    // input instead of History.
    startAtNewSplit: Boolean = false,
    // REQ-PRD-1 R7: a Voice "split" opens the new split with its total and people already set.
    newSplitPrefill: SplitPrefill? = null,
    eventOptions: List<EventOptionUi> = emptyList(),
) {
    val colors = ProExpenseTheme.colors
    val motion = ProExpenseTheme.motion
    val reduceMotion = rememberProReduceMotion()
    val rtl = rememberProRtl()
    val nameTemplate = stringResource(R.string.shared_default_person_name)
    val firstPersonName = stringResource(R.string.shared_default_person_you)

    // When the caller already has this split's detail on the very first composition (the
    // common case now that ExpenseApp preloads sharedCostDetails), skip the Loading step
    // entirely and land directly on Summary — otherwise even an instantly resolved deep link
    // still plays the Loading→Summary crossfade animation (slide + fade, ~½s) before showing
    // real content, which itself reads as a blank-screen glitch. Loading stays reachable for a
    // genuine async wait (detail not loaded yet).
    val initialDetail = initialViewingId?.let { sharedCostDetails[it] }
    val startStep =
        when {
            startAtNewSplit || newSplitPrefill != null -> SharedCostStep.Input
            initialDetail != null -> SharedCostStep.Summary
            initialViewingId != null -> SharedCostStep.Loading
            else -> SharedCostStep.History
        }

    var step by rememberSaveable { mutableStateOf(startStep.name) }
    var showEventPicker by rememberSaveable { mutableStateOf(false) }
    // Not seeding via withParticipants() here: rawTotal is empty at this point, and
    // syncCustomShares only reseeds while the share list size differs from peopleCount — an
    // early seed off an empty/zero total would freeze custom shares at "0" forever, never
    // reflecting the total once it's actually entered. onConfirmAmount seeds for real.
    var draft by rememberSaveable(stateSaver = SharedCostDraftSaver) {
        mutableStateOf(
            initialDetail?.toDraft(nameTemplate, firstPersonName)
                ?: newSplitPrefill?.toDraft(nameTemplate, firstPersonName)
                ?: SharedCostDraft(),
        )
    }
    var viewingId by remember { mutableStateOf(if (initialDetail != null) initialViewingId else null) }
    // Read-only only while browsing an already-saved split straight from History/a deep link,
    // without edit intent — `viewingId` alone can't drive this, since editing an existing split
    // (Actions sheet → Edit → Input → Continue) still needs `viewingId` set for onSave/back
    // navigation but must land back on an editable Summary (Save button), not the read-only one.
    var isSummaryReadOnly by remember { mutableStateOf(initialDetail != null) }
    var toastMessage by remember { mutableStateOf<String?>(null) }
    var undoArchiveId by remember { mutableStateOf<String?>(null) }
    var deleteTarget by remember { mutableStateOf<SharedCostHistoryItemUi?>(null) }
    var archiveTarget by remember { mutableStateOf<SharedCostHistoryItemUi?>(null) }
    var showActionsSheet by remember { mutableStateOf(false) }
    // editingIndex is deliberately not cleared when the sheet closes (Done / last-person Next) —
    // ProBottomSheetHost's exit fade keeps rendering `sheetContent()` for its duration, and
    // nulling the index immediately would flash person 0 mid-fade. editSheetVisible drives
    // visibility; onEditPerson sets a fresh editingIndex before the sheet opens again.
    var editingIndex by remember { mutableStateOf<Int?>(null) }
    var editSheetVisible by remember { mutableStateOf(false) }
    // Tracks which participants the user has actually finished editing (via Next, Done, or
    // picking someone else) this split — the roster only shows a check mark for these, not for
    // everyone who simply hasn't been visited yet.
    var visitedIndices by remember { mutableStateOf(emptySet<Int>()) }
    // Snapshot of rawTotal taken when the amount editor re-opens — lets onConfirmAmount tell
    // whether the total actually changed, so a Custom split's shares only get redistributed
    // evenly when that's actually warranted, not on every re-open/re-confirm.
    var preEditTotal by remember { mutableStateOf<String?>(null) }
    val defaultSplitTitle = stringResource(R.string.shared_split_default_title)

    val currentStep = SharedCostStep.valueOf(step)
    val viewingArchived = viewingId?.let { sharedCostDetails[it]?.isArchived } == true
    val isDeepLinkOrigin = onDeepLinkBack != null && viewingId == initialViewingId
    val context = LocalContext.current

    fun leaveArchivedSummary() {
        step = if (archivedHistory.size > 1) SharedCostStep.Archived.name else SharedCostStep.History.name
    }

    // sharedCostDetails loads asynchronously (Flow-backed) — waits for initialViewingId's detail
    // to actually arrive rather than seeding off a still-empty map on the first frame. Guarded by
    // hasAppliedInitialViewing so this fires once, not every time sharedCostDetails refreshes
    // (the user may navigate back to History afterward without snapping back to Summary). Seeded
    // to true when initialDetail already resolved the deep link at mount, so this effect is a
    // no-op rather than redoing (and re-flagging as "just visited") work already done above.
    var hasAppliedInitialViewing by rememberSaveable { mutableStateOf(initialDetail != null) }
    LaunchedEffect(initialViewingId, sharedCostDetails) {
        if (hasAppliedInitialViewing || initialViewingId == null) return@LaunchedEffect
        val detail = sharedCostDetails[initialViewingId] ?: return@LaunchedEffect
        viewingId = initialViewingId
        draft = detail.toDraft(nameTemplate, firstPersonName)
        visitedIndices = emptySet()
        isSummaryReadOnly = true
        step = SharedCostStep.Summary.name
        hasAppliedInitialViewing = true
    }

    fun updateParticipantName(
        index: Int,
        name: String,
    ) {
        val updated =
            SharedCostSplitLogic
                .syncNames(draft.names, draft.peopleCount, nameTemplate, firstPersonName)
                .toMutableList()
        if (index in updated.indices) {
            updated[index] = name
            draft = draft.copy(names = updated)
        }
    }

    fun applyCustomShareEdit(
        index: Int,
        transform: (String) -> String,
    ) {
        val updated =
            SharedCostSplitLogic
                .syncCustomShares(draft.customShareRaws, draft.peopleCount, draft.rawTotal)
                .toMutableList()
        while (updated.size <= index) {
            updated.add("")
        }
        updated[index] = transform(updated[index])
        draft = draft.copy(customShareRaws = updated)
    }

    BackHandler(enabled = true) {
        if (editSheetVisible) {
            editSheetVisible = false
            return@BackHandler
        }
        when (currentStep) {
            SharedCostStep.Summary -> {
                if (isDeepLinkOrigin) {
                    onDeepLinkBack?.invoke()
                } else if (viewingArchived) {
                    step = SharedCostStep.Archived.name
                } else if (viewingId != null) {
                    // Not resetting `draft` or `viewingId` here: the outgoing Summary content
                    // still reads them while AnimatedContent's exit transition plays. Clearing
                    // `draft` would flash an empty split; clearing `viewingId` would flip
                    // `readOnly` to false mid-transition, flashing the Save button on a split
                    // that's supposed to be view-only. `onNewSplit` and `onItemClick` already set
                    // a fresh `viewingId`/`draft` before the next Input/Summary show.
                    step = SharedCostStep.History.name
                } else {
                    step = SharedCostStep.Input.name
                }
            }
            SharedCostStep.Input -> {
                if (viewingId != null) {
                    step = SharedCostStep.Summary.name
                } else if (startStep == SharedCostStep.History) {
                    step = SharedCostStep.History.name
                } else {
                    onDismiss()
                }
            }
            SharedCostStep.History -> {
                onDismiss()
            }
            SharedCostStep.Archived -> {
                step = SharedCostStep.History.name
            }
            SharedCostStep.Loading -> {
                onDeepLinkBack?.invoke() ?: onDismiss()
            }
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
            label = "sharedCostStep",
        ) { target ->
            when (target) {
                SharedCostStep.Loading -> {
                    // A Split-kind row tapped from Recents/Journal deep-links straight past
                    // History — sharedCostDetails loads asynchronously (collectAsState(initial =
                    // null) upstream) and is empty for at least the first frame, so this step
                    // exists purely as a placeholder until the effect above resolves and jumps to
                    // Summary. A blank frame reads as loading; showing History even briefly reads
                    // as "wrong screen, why am I here." This must be its own step (not a boolean
                    // branch inside History) — AnimatedContent keeps recomposing the exiting
                    // slot's content against live state while it fades out, so a boolean gate
                    // would flip and reveal the real list mid-transition instead of staying blank.
                    Box(modifier = Modifier.fillMaxSize().background(colors.paper))
                }
                SharedCostStep.History -> {
                    SharedCostsHistoryScreen(
                        items = history,
                        isLoading = isLoading,
                        onNewSplit = {
                            // Not seeding via withParticipants() here — see the initial `draft`
                            // declaration above for why an empty-total seed would stick forever.
                            viewingId = null
                            draft = SharedCostDraft()
                            visitedIndices = emptySet()
                            isSummaryReadOnly = false
                            step = SharedCostStep.Input.name
                        },
                        onItemClick = { item ->
                            sharedCostDetails[item.id]?.let { detail ->
                                viewingId = item.id
                                draft = detail.toDraft(nameTemplate, firstPersonName)
                                visitedIndices = emptySet()
                                isSummaryReadOnly = true
                                step = SharedCostStep.Summary.name
                            }
                        },
                        onBack = onDismiss,
                        onDeleteRequested = { deleteTarget = it },
                        onOpenArchived = { step = SharedCostStep.Archived.name },
                    )
                }
                SharedCostStep.Archived -> {
                    SharedCostsArchivedScreen(
                        items = archivedHistory,
                        isLoading = isLoading,
                        onItemClick = { item ->
                            sharedCostDetails[item.id]?.let { detail ->
                                viewingId = item.id
                                draft = detail.toDraft(nameTemplate, firstPersonName)
                                visitedIndices = emptySet()
                                isSummaryReadOnly = true
                                step = SharedCostStep.Summary.name
                            }
                        },
                        onBack = { step = SharedCostStep.History.name },
                    )
                }
                SharedCostStep.Input -> {
                    SharedCostsInputScreen(
                        state = draft.toUiState(homeCurrencySymbol, nameTemplate),
                        homeCurrencySymbol = homeCurrencySymbol,
                        onBack = {
                            if (viewingId != null) {
                                step = SharedCostStep.Summary.name
                            } else if (startStep == SharedCostStep.History) {
                                step = SharedCostStep.History.name
                            } else {
                                onDismiss()
                            }
                        },
                        // Total is still being typed here — the amount isn't final yet, so this
                        // must not seed names/shares (withParticipants) off a partial rawTotal.
                        // syncCustomShares only reseeds while list size differs from peopleCount,
                        // so an early seed off e.g. "1" (mid-keystroke toward "120") would freeze
                        // custom shares at the wrong amount forever — reseeding happens once, in
                        // onConfirmAmount, off the finished total instead.
                        onKey = { key ->
                            draft =
                                draft.copy(
                                    rawTotal = AmountInput.applyKey(draft.rawTotal, key),
                                    showZeroValidation = false,
                                )
                        },
                        onBackspace = {
                            draft =
                                draft.copy(
                                    rawTotal = AmountInput.applyBackspace(draft.rawTotal),
                                    showZeroValidation = false,
                                )
                        },
                        onNoteChange = { note -> draft = draft.copy(note = note) },
                        onDecrementPeople = {
                            if (draft.peopleCount > 2) {
                                draft =
                                    draft
                                        .copy(peopleCount = draft.peopleCount - 1)
                                        .withEvenParticipants(nameTemplate, firstPersonName)
                            }
                        },
                        onIncrementPeople = {
                            if (draft.peopleCount < 20) {
                                draft =
                                    draft
                                        .copy(peopleCount = draft.peopleCount + 1)
                                        .withEvenParticipants(nameTemplate, firstPersonName)
                            }
                        },
                        onModeSelected = { mode ->
                            draft = draft.copy(mode = mode).withParticipants(nameTemplate, firstPersonName)
                        },
                        onEditPerson = { index ->
                            editingIndex = index
                            editSheetVisible = true
                        },
                        onConfirmAmount = {
                            if (SharedCostSplitLogic.canSave(draft.rawTotal)) {
                                // Only re-split evenly when the total actually changed value —
                                // preserves an intentionally-set Custom split if the user just
                                // re-opens and re-confirms the amount editor without editing it.
                                val totalChanged = preEditTotal != null && preEditTotal != draft.rawTotal
                                val confirmed = draft.copy(amountConfirmed = true)
                                draft =
                                    if (totalChanged) {
                                        confirmed.withEvenParticipants(nameTemplate, firstPersonName)
                                    } else {
                                        confirmed.withParticipants(nameTemplate, firstPersonName)
                                    }
                                preEditTotal = null
                            } else {
                                draft = draft.copy(showZeroValidation = true)
                            }
                        },
                        onEditAmount = {
                            preEditTotal = draft.rawTotal
                            draft = draft.copy(amountConfirmed = false)
                        },
                        onContinue = {
                            if (SharedCostSplitLogic.canSave(draft.rawTotal)) {
                                step = SharedCostStep.Summary.name
                            } else {
                                draft = draft.copy(showZeroValidation = true)
                            }
                        },
                        showKeypad = true,
                    )
                }
                SharedCostStep.Summary -> {
                    SharedCostsSummaryScreen(
                        state = draft.toUiState(homeCurrencySymbol, nameTemplate),
                        homeCurrencySymbol = homeCurrencySymbol,
                        readOnly = isSummaryReadOnly,
                        backLabel =
                            if (deepLinkBackLabel != null && viewingId == initialViewingId) {
                                deepLinkBackLabel
                            } else if (viewingArchived) {
                                stringResource(R.string.shared_back_archived)
                            } else if (viewingId != null) {
                                stringResource(R.string.shared_back_history)
                            } else {
                                stringResource(R.string.shared_back_split)
                            },
                        onBack = {
                            if (isDeepLinkOrigin) {
                                onDeepLinkBack?.invoke()
                            } else if (viewingArchived) {
                                step = SharedCostStep.Archived.name
                            } else if (viewingId != null) {
                                // Not resetting `draft` or `viewingId` here: the outgoing Summary
                                // content still reads them while AnimatedContent's exit transition
                                // plays. Clearing `draft` would flash a zero/empty split; clearing
                                // `viewingId` would flip `readOnly` to false mid-transition,
                                // flashing the Save button on a split that's supposed to be
                                // view-only. `onNewSplit` and `onItemClick` already set a fresh
                                // `viewingId`/`draft` before the next Input/Summary show.
                                step = SharedCostStep.History.name
                            } else {
                                step = SharedCostStep.Input.name
                            }
                        },
                        onSwitchToCustom = {
                            draft =
                                draft
                                    .copy(mode = SharedSplitMode.Custom)
                                    .withParticipants(nameTemplate, firstPersonName)
                            step = SharedCostStep.Input.name
                        },
                        onMore = if (isSummaryReadOnly) ({ showActionsSheet = true }) else null,
                        onRecordAsTransactionChange = { draft = draft.copy(recordAsTransaction = it) },
                        onPayerChange = {
                            draft = draft.copy(payerIndex = it, settledIndices = draft.settledIndices - it)
                        },
                        eventOptions = eventOptions,
                        onPickEvent = { showEventPicker = true },
                        onSettledToggle = {
                            draft =
                                draft.copy(
                                    settledIndices =
                                        if (it in draft.settledIndices) {
                                            draft.settledIndices - it
                                        } else {
                                            draft.settledIndices + it
                                        },
                                )
                        },
                        onSave = {
                            val title = draft.note.trim().ifEmpty { defaultSplitTitle }
                            // Cleared name fields fall back to "Person N" ("You" for participant
                            // #1) — blank participant names must never be persisted (US-SHC-1
                            // default-naming rule).
                            val names =
                                SharedCostSplitLogic.resolveNames(
                                    draft.names,
                                    draft.peopleCount,
                                    nameTemplate,
                                    firstPersonName,
                                )
                            val id = viewingId
                            if (id != null) {
                                onUpdateSplit(
                                    id,
                                    title,
                                    draft.rawTotal,
                                    draft.mode,
                                    names,
                                    draft.customShareRaws,
                                    draft.recordAsTransaction,
                                    SplitPeopleUi(draft.payerIndex, draft.settledIndices, draft.eventId),
                                )
                            } else {
                                onSaveSplit(
                                    title,
                                    draft.rawTotal,
                                    draft.mode,
                                    names,
                                    draft.customShareRaws,
                                    draft.recordAsTransaction,
                                    SplitPeopleUi(draft.payerIndex, draft.settledIndices, draft.eventId),
                                )
                            }
                            toastMessage = savedToastMessage
                            onSaved()
                            // Not resetting `draft` here: the outgoing Summary content still reads
                            // it while AnimatedContent's exit transition plays, so clearing it now
                            // would flash an empty split for the transition's duration. `onNewSplit`
                            // and `onItemClick` already set a fresh `draft` before the next show.
                            viewingId = null
                            step = SharedCostStep.History.name
                        },
                    )
                }
            }
        }

        ProBottomSheetHost(
            visible = editSheetVisible,
            title = stringResource(R.string.shared_edit_person_title),
            onClose = { editSheetVisible = false },
            fullHeight = true,
        ) {
            val index = editingIndex ?: 0
            val equalShareLabel =
                SharedCostSplitLogic.formatCents(
                    SharedCostSplitLogic.shareCents(draft.rawTotal, draft.peopleCount, index),
                    homeCurrencySymbol,
                )
            SharedCostsEditPersonSheetContent(
                people = draft.toUiState(homeCurrencySymbol, nameTemplate).participants,
                activeIndex = index,
                mode = draft.mode,
                activeAmountRaw = draft.customShareRaws.getOrElse(index) { "" },
                equalShareLabel = equalShareLabel,
                onPickPerson = { picked ->
                    visitedIndices = visitedIndices + index
                    editingIndex = picked
                },
                onNameChange = { name -> updateParticipantName(index, name) },
                onAmountKey = { key, freshEntry ->
                    applyCustomShareEdit(index) { current ->
                        AmountInput.applyKey(if (freshEntry) "" else current, key)
                    }
                },
                onAmountBackspace = { freshEntry ->
                    applyCustomShareEdit(index) { current ->
                        if (freshEntry) "" else AmountInput.applyBackspace(current)
                    }
                },
                onDone = {
                    visitedIndices = visitedIndices + index
                    editSheetVisible = false
                },
                onNext = {
                    visitedIndices = visitedIndices + index
                    if (index < draft.peopleCount - 1) {
                        editingIndex = index + 1
                    } else {
                        editSheetVisible = false
                        step = SharedCostStep.Summary.name
                    }
                },
                homeCurrencySymbol = homeCurrencySymbol,
                friendSuggestions = { typed ->
                    val others =
                        draft
                            .toUiState(homeCurrencySymbol, nameTemplate)
                            .participants
                            .filterIndexed { i, _ -> i != index }
                            .map { PersonKey.of(it.name) }
                            .toSet()
                    FriendMatcher
                        .suggest(typed, friends.filter { it.key !in others }, recentFriendKeys)
                        .friends
                        .filter { typed.isBlank() || it.key != PersonKey.of(typed) }
                        .take(SUGGESTION_ROWS)
                        .map { FriendOption(it.id, it.name, it.initial, (it.picture as? FriendPicture.Avatar)?.index, it.hasPhoto) }
                },
                visitedIndices = visitedIndices,
            )
        }

        EventPickerSheet(
            visible = showEventPicker,
            options = eventOptions,
            selectedId = draft.eventId,
            onSelect = {
                draft = draft.copy(eventId = it)
                showEventPicker = false
            },
            onClose = { showEventPicker = false },
        )

        ProBottomSheetHost(
            visible = showActionsSheet,
            title = null,
            onClose = { showActionsSheet = false },
        ) {
            if (viewingArchived) {
                SharedCostArchivedActionsSheetContent(
                    onRestore = {
                        showActionsSheet = false
                        viewingId?.let { id ->
                            val title = archivedHistory.find { it.id == id }?.title.orEmpty()
                            onUnarchiveSplit(id)
                            undoArchiveId = null
                            toastMessage = context.getString(R.string.shared_restored_toast, title)
                            if (!isDeepLinkOrigin) leaveArchivedSummary()
                        }
                    },
                    onDeleteForever = {
                        showActionsSheet = false
                        deleteTarget = archivedHistory.find { it.id == viewingId }
                    },
                    onCancel = { showActionsSheet = false },
                )
            } else {
                SharedCostActionsSheetContent(
                    onEdit = {
                        showActionsSheet = false
                        isSummaryReadOnly = false
                        step = SharedCostStep.Input.name
                    },
                    onArchive = {
                        showActionsSheet = false
                        archiveTarget = history.find { it.id == viewingId }
                    },
                    onDelete = {
                        showActionsSheet = false
                        deleteTarget = history.find { it.id == viewingId }
                    },
                    onCancel = { showActionsSheet = false },
                )
            }
        }

        val undoId = undoArchiveId
        ProToastHost(
            message = toastMessage,
            onDismiss = {
                toastMessage = null
                undoArchiveId = null
            },
            action =
                if (undoId != null) {
                    ProToastAction(
                        label = stringResource(R.string.shared_undo),
                        onClick = {
                            onUnarchiveSplit(undoId)
                            toastMessage = null
                            undoArchiveId = null
                        },
                    )
                } else {
                    null
                },
        )

        val deleteIsArchived = archivedHistory.any { it.id == deleteTarget?.id }
        ProAlertDialog(
            visible = deleteTarget != null,
            icon = ProIconGlyph.Close,
            iconTint = colors.danger,
            iconBackground = colors.dangerTint,
            title =
                stringResource(
                    if (deleteIsArchived) R.string.shared_delete_forever_title else R.string.shared_delete_title,
                ),
            body =
                buildAnnotatedString {
                    append(
                        stringResource(
                            if (deleteIsArchived) R.string.shared_delete_forever_body else R.string.shared_delete_body,
                            deleteTarget?.title.orEmpty(),
                        ),
                    )
                },
            confirmLabel =
                stringResource(
                    if (deleteIsArchived) R.string.shared_delete_forever_confirm else R.string.shared_delete_confirm,
                ),
            onConfirm = {
                deleteTarget?.let { target ->
                    onDeleteSplit(target.id)
                    if (viewingId == target.id) {
                        viewingId = null
                        if (deleteIsArchived) leaveArchivedSummary() else step = SharedCostStep.History.name
                    }
                }
                deleteTarget = null
            },
            dismissLabel = stringResource(R.string.shared_delete_cancel),
            onDismiss = { deleteTarget = null },
            confirmVariant = ProButtonVariant.Danger,
        )

        ProAlertDialog(
            visible = archiveTarget != null,
            icon = ProIconGlyph.EyeOff,
            iconTint = colors.onSurfaceVariant,
            iconBackground = colors.paperAlt,
            title = stringResource(R.string.shared_archive_title),
            body =
                buildAnnotatedString {
                    append(stringResource(R.string.shared_archive_body, archiveTarget?.title.orEmpty()))
                },
            confirmLabel = stringResource(R.string.shared_archive_confirm),
            onConfirm = {
                archiveTarget?.let { target ->
                    onArchiveSplit(target.id)
                    undoArchiveId = target.id
                    toastMessage = context.getString(R.string.shared_archived_toast, target.title)
                    if (viewingId == target.id) {
                        if (isDeepLinkOrigin) {
                            onDeepLinkBack?.invoke()
                        } else {
                            viewingId = null
                            step = SharedCostStep.History.name
                        }
                    }
                }
                archiveTarget = null
            },
            dismissLabel = stringResource(R.string.shared_archive_cancel),
            onDismiss = { archiveTarget = null },
            confirmVariant = ProButtonVariant.Warning,
        )
    }
}

@Preview(
    name = "Shared costs flow — history",
    widthDp = ProArtboard.PIXEL_9_PRO_WIDTH_DP,
    heightDp = ProArtboard.PIXEL_9_PRO_HEIGHT_DP,
    showBackground = true,
)
@Composable
private fun SharedCostsFlowHistoryPreview() {
    ProExpenseTheme {
        SharedCostsFlow(onDismiss = {})
    }
}

@Preview(
    name = "Shared costs flow — input",
    widthDp = ProArtboard.PIXEL_9_PRO_WIDTH_DP,
    heightDp = ProArtboard.PIXEL_9_PRO_HEIGHT_DP,
    showBackground = true,
)
@Composable
private fun SharedCostsFlowInputPreview() {
    ProExpenseTheme {
        SharedCostsInputScreen(
            state = previewSharedInputEqual,
            onBack = {},
            onKey = {},
            onBackspace = {},
            onNoteChange = {},
            onDecrementPeople = {},
            onIncrementPeople = {},
            onModeSelected = {},
            onContinue = {},
            showKeypad = false,
        )
    }
}

private const val SUGGESTION_ROWS = 3
