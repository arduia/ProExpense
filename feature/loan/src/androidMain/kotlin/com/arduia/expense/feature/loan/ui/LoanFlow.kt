package com.arduia.expense.feature.loan.ui

import androidx.compose.animation.AnimatedContent
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.rememberScrollState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.tooling.preview.Preview
import com.arduia.expense.domain.Friend
import com.arduia.expense.domain.FriendMatcher
import com.arduia.expense.domain.FriendPicture
import com.arduia.expense.domain.PersonKey
import com.arduia.expense.domain.SameName
import com.arduia.expense.feature.loan.R
import com.arduia.expense.feature.loan.ui.preview.LOAN_NOTE_MAX
import com.arduia.expense.feature.loan.ui.preview.LoanAddFormState
import com.arduia.expense.feature.loan.ui.preview.LoanAddFormStateSaver
import com.arduia.expense.feature.loan.ui.preview.LoanDetailUiState
import com.arduia.expense.feature.loan.ui.preview.LoanListUiState
import com.arduia.expense.feature.loan.ui.preview.LoanRecordUi
import com.arduia.expense.feature.loan.ui.preview.LoanSide
import com.arduia.expense.feature.loan.ui.preview.previewLoanLent
import com.arduia.expense.feature.loan.ui.preview.previewLoanOwe
import com.arduia.expense.ui.design.DatePickerScreen
import com.arduia.expense.ui.design.FriendOption
import com.arduia.expense.ui.design.PlatformDateFormatter
import com.arduia.expense.ui.design.ProAlertDialog
import com.arduia.expense.ui.design.ProButtonVariant
import com.arduia.expense.ui.design.ProIconGlyph
import com.arduia.expense.ui.design.sameNameHint
import com.arduia.expense.ui.theme.ProArtboard
import com.arduia.expense.ui.theme.ProExpenseTheme
import com.arduia.expense.ui.theme.rememberProReduceMotion
import com.arduia.expense.ui.theme.rememberProRtl
import com.arduia.expense.ui.theme.stepTransition
import kotlinx.coroutines.launch

@Composable
fun LoanFlow(
    onDismiss: () -> Unit,
    lentState: LoanListUiState = previewLoanLent,
    oweState: LoanListUiState = previewLoanOwe,
    onSaveRecord: (
        side: LoanSide,
        person: String,
        amountRaw: String,
        dueEpochMillis: Long?,
        note: String,
        recordAsTransaction: Boolean,
    ) -> Unit = { _, _, _, _, _, _ -> },
    onUpdateRecord: (
        id: String,
        person: String,
        amountRaw: String,
        dueEpochMillis: Long?,
        note: String,
        recordAsTransaction: Boolean,
    ) -> Unit = { _, _, _, _, _, _ -> },
    onDeleteRecord: (String) -> Unit = {},
    onSettleRecord: (String) -> Unit = {},
    onCheckConflict: suspend (person: String, side: LoanSide) -> Boolean = { _, _ -> false },
    findSimilarPerson: (typed: String) -> String? = { null },
    onAnswerSamePerson: (typed: String, existing: String, same: Boolean) -> Unit = { _, _, _ -> },
    // Deep-open a specific record's detail on first composition — set by Recents/Journal when a
    // Loan-kind row is tapped, mirroring Shared Costs' `initialViewingId`.
    friends: List<Friend> = emptyList(),
    recentFriendKeys: List<String> = emptyList(),
    // By friend key, only for friends who share their name.
    sameNameCaptions: Map<String, String> = emptyMap(),
    initialSelectedRecordId: String? = null,
    // Non-null only when initialSelectedRecordId came from a deep link whose origin (Journal, Home
    // Recents) should be returned to directly on back, instead of LoanListScreen.
    deepLinkBackLabel: String? = null,
    onDeepLinkBack: (() -> Unit)? = null,
    startWithAdd: Boolean = false,
    modifier: Modifier = Modifier,
) {
    val colors = ProExpenseTheme.colors
    val motion = ProExpenseTheme.motion
    val reduceMotion = rememberProReduceMotion()
    val rtl = rememberProRtl()
    val scope = rememberCoroutineScope()

    var selectedRecordId by rememberSaveable { mutableStateOf(initialSelectedRecordId) }
    // Null until the loans are read or a side is picked. Working it out while drawing keeps the wrong
    // side from showing first; keeping it then stops the side from changing when a loan is settled.
    var pickedSide by rememberSaveable { mutableStateOf<LoanSide?>(null) }
    val side = pickedSide ?: openingSide(initialSelectedRecordId, lentState, oweState)
    LaunchedEffect(initialSelectedRecordId, lentState, oweState) {
        val isRead = !lentState.isLoading && !oweState.isLoading
        val isFound = initialSelectedRecordId?.let { lentState.holds(it) || oweState.holds(it) } ?: true
        if (pickedSide == null && isRead && isFound) pickedSide = side
    }
    var showForm by rememberSaveable { mutableStateOf(startWithAdd) }
    // Until a loan is saved, closing the form that opened the screen also leaves the screen.
    var leavesWithForm by rememberSaveable { mutableStateOf(startWithAdd) }
    var addForm by rememberSaveable(stateSaver = LoanAddFormStateSaver) { mutableStateOf(LoanAddFormState()) }
    var showDuePicker by rememberSaveable { mutableStateOf(false) }
    var conflictPerson by remember { mutableStateOf<String?>(null) }
    var pickedFriendId by rememberSaveable { mutableStateOf<String?>(null) }
    var pickedNew by rememberSaveable { mutableStateOf(false) }
    var samePersonAnswer by rememberSaveable { mutableStateOf<Triple<String, String, Boolean>?>(null) }
    var deleteTarget by remember { mutableStateOf<LoanRecordUi?>(null) }
    // The side whose first loan was just saved: it is not called empty while that loan is on its way.
    var savedSide by remember { mutableStateOf<LoanSide?>(null) }
    val listScroll = rememberScrollState()

    val listState = if (side == LoanSide.Lent) lentState else oweState
    LaunchedEffect(listState) {
        if (savedSide == side && !listState.hasNone) savedSide = null
    }

    fun closeForm() {
        // Leaving with the form keeps it drawn, so the list never shows while the screen closes.
        if (leavesWithForm) onDismiss() else showForm = false
    }

    /** The picked friend, else the person of the edited loan, else whoever the typed name can only mean. */
    fun personMeant(): String {
        val typed = addForm.person.trim()
        val edited = addForm.editingId?.let { id -> (lentState.all + oweState.all).firstOrNull { it.id == id } }
        return friends.firstOrNull { it.id == pickedFriendId }?.tag
            ?: edited?.person?.takeIf { edited.name.trim() == typed }
            ?: SameName.resolve(typed, friends)
    }

    fun commitRecord() {
        // The form can still be tapped while it slides away: a second tap must not save again.
        if (!showForm) return
        val editingId = addForm.editingId
        val note = addForm.note.trim()
        val person = personMeant()
        if (editingId != null) {
            onUpdateRecord(
                editingId,
                person,
                addForm.amountRaw,
                addForm.dueEpochMillis,
                note,
                addForm.recordAsTransaction,
            )
        } else {
            onSaveRecord(
                addForm.side,
                person,
                addForm.amountRaw,
                addForm.dueEpochMillis,
                note,
                addForm.recordAsTransaction,
            )
        }
        if (editingId == null) savedSide = addForm.side
        pickedSide = addForm.side
        showForm = false
        leavesWithForm = false
    }

    Box(
        modifier =
            modifier
                .fillMaxSize()
                .background(colors.paper),
    ) {
        AnimatedContent(
            targetState = LoanStep(selectedRecordId, showForm),
            transitionSpec = {
                motion.stepTransition(
                    fromIndex = initialState.index,
                    toIndex = targetState.index,
                    reduceMotion = reduceMotion,
                    rtl = rtl,
                )
            },
            label = "loanStep",
        ) { step ->
            val recordId = step.recordId
            if (step.isForm) {
                LoanFormStep(
                    form = addForm,
                    onFormChange = { change -> addForm = addForm.change() },
                    friends = friends,
                    isPersonOpen = PersonKey.isOpen(personMeant()),
                    sameNameCaptions = sameNameCaptions,
                    recentFriendKeys = recentFriendKeys,
                    pick = LoanFriendPick(pickedFriendId, pickedNew),
                    onPick = {
                        pickedFriendId = it.friendId
                        pickedNew = it.isNew
                    },
                    samePersonAnswer = samePersonAnswer,
                    findSimilarPerson = findSimilarPerson,
                    onAnswerSamePerson = { typed, existing, same ->
                        samePersonAnswer = Triple(typed, existing, same)
                        onAnswerSamePerson(typed, existing, same)
                    },
                    onPickDue = { showDuePicker = true },
                    onBack = ::closeForm,
                    onSave = {
                        val person = personMeant()
                        if (addForm.editingId != null) {
                            // Editing an already-committed record isn't a new conflict to warn about.
                            commitRecord()
                        } else {
                            scope.launch {
                                if (person.isNotBlank() && onCheckConflict(person, addForm.side)) {
                                    if (showForm) conflictPerson = PersonKey.nameIn(person)
                                } else {
                                    commitRecord()
                                }
                            }
                        }
                    },
                )
            } else if (recordId == null) {
                LoanListScreen(
                    state = if (savedSide == side && listState.hasNone) listState.copy(isLoading = true) else listState,
                    scrollState = listScroll,
                    onSideSelected = { pickedSide = it },
                    onAddRecord = {
                        addForm = LoanAddFormState(side = side)
                        pickedFriendId = null
                        pickedNew = false
                        showForm = true
                    },
                    onRecordClick = { id ->
                        val record = listState.settled.firstOrNull { it.id == id }
                        if (record != null) {
                            deleteTarget = record
                        } else {
                            selectedRecordId = id
                        }
                    },
                    onBack = onDismiss,
                )
            } else if ((listState.active + listState.settled).none { it.id == recordId }) {
                // A deep link (Journal/Recents tapping a Loan-kind row) can compose before the
                // real side is resolved above, or before aggregateLoans emits — detailStateFor's
                // defaults would otherwise flash the guessed `side`'s button color (e.g. the
                // Lent-only green "Mark as settled") before the record's real side arrives one
                // frame later. Mirrors JournalFlow's same-class fix for its own detail screen.
                Box(modifier = Modifier.fillMaxSize().background(colors.paper))
            } else {
                // "Close" (shown once the loan is settled) navigates back exactly like the top
                // bar's back action — there's nothing left to settle, so it's the same exit.
                val navigateBack = {
                    if (onDeepLinkBack != null && recordId == initialSelectedRecordId) {
                        onDeepLinkBack()
                    } else {
                        selectedRecordId = null
                    }
                }
                LoanDetailScreen(
                    state = detailStateFor(recordId, side, listState),
                    backLabel =
                        if (deepLinkBackLabel != null && recordId == initialSelectedRecordId) {
                            deepLinkBackLabel
                        } else {
                            stringResource(R.string.loan_detail_back)
                        },
                    onBack = navigateBack,
                    onClose = navigateBack,
                    onMore = {},
                    onEdit = {
                        val record = (listState.active + listState.settled).firstOrNull { it.id == recordId }
                        if (record != null) {
                            addForm =
                                LoanAddFormState(
                                    side = side,
                                    person = record.name,
                                    // Whole dollars when the cents are exactly zero, otherwise a
                                    // 2-decimal string — plain integer division here used to silently
                                    // truncate any cents on every edit-reload.
                                    amountRaw =
                                        if (record.amountCents % 100 == 0L) {
                                            (record.amountCents / 100).toString()
                                        } else {
                                            String.format(java.util.Locale.US, "%.2f", record.amountCents / 100.0)
                                        },
                                    dateLabel = record.recordedLabel(),
                                    dueLabel = record.dueEpochMillis?.let { PlatformDateFormatter.shortDateLabel(it) },
                                    editingId = record.id,
                                    dueEpochMillis = record.dueEpochMillis,
                                    note = record.subtitle.orEmpty(),
                                    recordAsTransaction = record.recordAsTransaction,
                                )
                            val key = PersonKey.of(record.person)
                            pickedFriendId = friends.firstOrNull { it.key == key }?.id
                            pickedNew = false
                            showForm = true
                        }
                    },
                    onMarkSettled = {
                        onSettleRecord(recordId)
                        selectedRecordId = null
                    },
                )
            }
        }

        DatePickerScreen(
            visible = showDuePicker,
            title = stringResource(R.string.loan_due_date),
            initialEpochMillis = addForm.dueEpochMillis,
            allowClear = true,
            onApply = { millis ->
                addForm = addForm.copy(dueEpochMillis = millis, dueLabel = PlatformDateFormatter.shortDateLabel(millis))
                showDuePicker = false
            },
            onClear = {
                addForm = addForm.copy(dueEpochMillis = null, dueLabel = null)
            },
            onDismiss = { showDuePicker = false },
        )

        ProAlertDialog(
            visible = conflictPerson != null,
            icon = ProIconGlyph.User,
            iconTint = colors.warning,
            iconBackground = colors.warningTint,
            title = stringResource(R.string.loan_conflict_title, conflictPerson.orEmpty()),
            body =
                conflictBody(
                    person = conflictPerson.orEmpty(),
                    addingSide = addForm.side,
                ),
            confirmLabel = stringResource(R.string.loan_continue),
            onConfirm = {
                conflictPerson = null
                commitRecord()
            },
            dismissLabel = stringResource(R.string.loan_cancel),
            onDismiss = { conflictPerson = null },
            confirmVariant = ProButtonVariant.Warning,
        )

        ProAlertDialog(
            visible = deleteTarget != null,
            icon = ProIconGlyph.Close,
            iconTint = colors.danger,
            iconBackground = colors.dangerTint,
            title = stringResource(R.string.loan_delete_title),
            body =
                buildAnnotatedString {
                    append(stringResource(R.string.loan_delete_body, deleteTarget?.name.orEmpty()))
                },
            confirmLabel = stringResource(R.string.loan_delete),
            onConfirm = {
                deleteTarget?.let { onDeleteRecord(it.id) }
                deleteTarget = null
            },
            dismissLabel = stringResource(R.string.loan_cancel),
            onDismiss = { deleteTarget = null },
            confirmVariant = ProButtonVariant.Danger,
        )
    }
}

/** What the flow shows: the form lies over a loan (edit) or the list (new). */
@Immutable
private data class LoanStep(
    val recordId: String?,
    val isForm: Boolean,
) {
    val index: Int get() =
        if (isForm) {
            2
        } else if (recordId != null) {
            1
        } else {
            0
        }
}

@Immutable
private data class LoanFriendPick(
    val friendId: String?,
    val isNew: Boolean,
)

private val LoanListUiState.all: List<LoanRecordUi> get() = active + settled

private fun LoanListUiState.holds(id: String): Boolean = all.any { it.id == id }

private fun LoanRecordUi.recordedLabel(): String =
    if (recordedAtEpochMillis > 0L) PlatformDateFormatter.shortDateLabel(recordedAtEpochMillis) else ""

/** The opened loan's own side, else the only side with open loans (REQ-LOAN-1 R13). */
private fun openingSide(
    openedId: String?,
    lent: LoanListUiState,
    owe: LoanListUiState,
): LoanSide =
    when {
        openedId != null && owe.holds(openedId) -> LoanSide.Owe
        openedId != null && lent.holds(openedId) -> LoanSide.Lent
        lent.active.isEmpty() && owe.active.isNotEmpty() -> LoanSide.Owe
        else -> LoanSide.Lent
    }

@Composable
private fun LoanFormStep(
    form: LoanAddFormState,
    onFormChange: (LoanAddFormState.() -> LoanAddFormState) -> Unit,
    friends: List<Friend>,
    isPersonOpen: Boolean,
    sameNameCaptions: Map<String, String>,
    recentFriendKeys: List<String>,
    pick: LoanFriendPick,
    onPick: (LoanFriendPick) -> Unit,
    samePersonAnswer: Triple<String, String, Boolean>?,
    findSimilarPerson: (typed: String) -> String?,
    onAnswerSamePerson: (typed: String, existing: String, same: Boolean) -> Unit,
    onPickDue: () -> Unit,
    onBack: () -> Unit,
    onSave: () -> Unit,
) {
    val typed = form.person.trim()
    val answered = samePersonAnswer?.takeIf { it.first == typed }
    val picked = friends.firstOrNull { it.id == pick.friendId }
    val called = SameName.friendsCalled(typed, friends)
    val isLooseName = typed.isNotEmpty() && picked == null && !pick.isNew && called.isEmpty()
    val similar =
        if (form.editingId == null && isLooseName) {
            answered?.second ?: findSimilarPerson(typed)
        } else {
            null
        }
    val matches = FriendMatcher.suggest(form.person, friends, recentFriendKeys)
    LoanFormScreen(
        form = form,
        similarPerson = similar,
        samePersonAnswer = answered?.third,
        friendField =
            LoanFriendFieldState(
                suggestions = matches.friends.map { it.toOption(sameNameCaptions[it.key]) },
                addNewName = typed.takeIf { matches.canAddNew },
                selected = picked?.let { it.toOption(sameNameCaptions[it.key]) },
                selectedIsNew = pick.isNew,
                sameName = if (isPersonOpen) sameNameHint(typed, called.size) else null,
                onPick = {
                    onPick(LoanFriendPick(it.id, isNew = false))
                    onFormChange { copy(person = it.name) }
                },
                onAddNew = { onPick(pick.copy(isNew = true)) },
                onClear = { onPick(LoanFriendPick(null, isNew = false)) },
            ),
        actions =
            LoanFormActions(
                onBack = onBack,
                onSideSelected = { onFormChange { copy(side = it) } },
                onPersonChange = { onFormChange { copy(person = it) } },
                onAmountChange = { onFormChange { copy(amountRaw = it) } },
                onPickDue = onPickDue,
                onNoteChange = { onFormChange { copy(note = it.take(LOAN_NOTE_MAX)) } },
                onRecordAsTransactionChange = { onFormChange { copy(recordAsTransaction = it) } },
                onSave = onSave,
                onSamePersonAnswer = { same -> similar?.let { onAnswerSamePerson(typed, it, same) } },
            ),
    )
}

@Composable
private fun conflictBody(
    person: String,
    addingSide: LoanSide,
) = buildAnnotatedString {
    val otherSideLabel =
        stringResource(
            if (addingSide == LoanSide.Lent) R.string.loan_tab_owe else R.string.loan_tab_lent,
        )
    val addingSideLabel =
        stringResource(
            if (addingSide == LoanSide.Lent) R.string.loan_tab_lent else R.string.loan_tab_owe,
        )
    val emphasized = setOf("\"$otherSideLabel\"", "\"$addingSideLabel\"")
    val raw =
        stringResource(
            R.string.loan_conflict_body,
            person,
            "\"$otherSideLabel\"",
            "\"$addingSideLabel\"",
        )
    // Bold the quoted side labels wherever they land in the localized sentence.
    var cursor = 0
    while (cursor < raw.length) {
        val next =
            emphasized
                .mapNotNull { token -> raw.indexOf(token, cursor).takeIf { it >= 0 }?.let { it to token } }
                .minByOrNull { it.first }
        if (next == null) {
            append(raw.substring(cursor))
            break
        }
        val (start, token) = next
        append(raw.substring(cursor, start))
        withStyle(SpanStyle(fontWeight = FontWeight.SemiBold)) { append(token) }
        cursor = start + token.length
    }
}

private fun detailStateFor(
    id: String,
    side: LoanSide,
    listState: LoanListUiState,
): LoanDetailUiState {
    val record = (listState.active + listState.settled).firstOrNull { it.id == id }
    return LoanDetailUiState(
        id = id,
        side = side,
        name = record?.name.orEmpty(),
        amountLabel = record?.amountLabel.orEmpty(),
        dateRecordedLabel = record?.recordedLabel().orEmpty(),
        dueLabel = record?.dueEpochMillis?.let { PlatformDateFormatter.shortDateLabel(it) } ?: "No due date",
        statusLabel = if (record?.settled == true) "Settled" else "Active",
        settled = record?.settled ?: false,
        note = record?.subtitle,
    )
}

@Preview(
    name = "Loan flow — list",
    widthDp = ProArtboard.PIXEL_9_PRO_WIDTH_DP,
    heightDp = ProArtboard.PIXEL_9_PRO_HEIGHT_DP,
    showBackground = true,
)
@Composable
private fun LoanFlowPreview() {
    ProExpenseTheme {
        LoanFlow(onDismiss = {})
    }
}

@Preview(
    name = "Loan flow — form opened from Home",
    widthDp = ProArtboard.PIXEL_9_PRO_WIDTH_DP,
    heightDp = ProArtboard.PIXEL_9_PRO_HEIGHT_DP,
    showBackground = true,
)
@Composable
private fun LoanFlowFormPreview() {
    ProExpenseTheme {
        LoanFlow(onDismiss = {}, startWithAdd = true)
    }
}

private fun Friend.toOption(caption: String?) =
    FriendOption(id, name, initial, (picture as? FriendPicture.Avatar)?.index, hasPhoto, caption)
