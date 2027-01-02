package com.arduia.expense.feature.sharedcost.ui

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.tooling.preview.Preview
import com.arduia.expense.domain.CurrencyCode
import com.arduia.expense.domain.Friend
import com.arduia.expense.domain.PersonKey
import com.arduia.expense.domain.SameName
import com.arduia.expense.feature.sharedcost.R
import com.arduia.expense.feature.sharedcost.SharedCostFriendSlots
import com.arduia.expense.feature.sharedcost.SharedCostSplitLogic
import com.arduia.expense.feature.sharedcost.SharedSplitMode
import com.arduia.expense.feature.sharedcost.ui.preview.EventOptionUi
import com.arduia.expense.feature.sharedcost.ui.preview.SharedCostHistoryItemUi
import com.arduia.expense.feature.sharedcost.ui.preview.SharedCostUiState
import com.arduia.expense.feature.sharedcost.ui.preview.SplitPeopleUi
import com.arduia.expense.feature.sharedcost.ui.preview.previewSharedHistoryItems
import com.arduia.expense.ui.design.AmountInput
import com.arduia.expense.ui.design.FriendOption
import com.arduia.expense.ui.design.ProAlertDialog
import com.arduia.expense.ui.design.ProBottomSheetHost
import com.arduia.expense.ui.design.ProButtonVariant
import com.arduia.expense.ui.design.ProIconGlyph
import com.arduia.expense.ui.design.ProToastAction
import com.arduia.expense.ui.design.ProToastData
import com.arduia.expense.ui.design.ProToastHost
import com.arduia.expense.ui.design.ProToastKind
import com.arduia.expense.ui.design.rememberLast
import com.arduia.expense.ui.theme.ProArtboard
import com.arduia.expense.ui.theme.ProExpenseTheme
import com.arduia.expense.ui.theme.rememberProReduceMotion
import com.arduia.expense.ui.theme.rememberProRtl
import com.arduia.expense.ui.theme.stepTransition
import kotlin.random.Random

private enum class SharedCostStep {
    // Deep-link placeholder while initialViewingId's detail is still loading — a distinct step
    // (not a boolean read inside History's branch) so AnimatedContent's exiting content can never
    // flip to the real list mid-transition: Compose recomposes an exiting AnimatedContent slot
    // using its live captured `target`, so a boolean gate read from *ambient* state inside a
    // History branch would still see the gate flip and render the real list while fading out.
    Loading,
    History,
    Archived,
    Total,
    Details,
}

private const val NOBODY = -1

@Composable
fun SharedCostsFlow(
    onDismiss: () -> Unit,
    // Null while they load; nothing then claims the user has no friends.
    friends: List<Friend>? = emptyList(),
    recentFriendKeys: List<String> = emptyList(),
    // Another feature owns the form, so the app hands it in.
    newFriendForm: @Composable (NewFriendRequest) -> Unit = {},
    // By friend key, only for friends who share their name.
    sameNameCaptions: Map<String, String> = emptyMap(),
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
    homeCurrencyCode: String = "USD",
    // Deep-open a specific split's view-only details on first composition, once its detail has
    // loaded — set by Recents/Journal when a Split-kind row is tapped, bypassing History.
    initialViewingId: String? = null,
    // Non-null only when initialViewingId came from a deep link whose origin (Journal, Home
    // Recents) should be returned to directly on back, instead of SharedCostsHistoryScreen.
    deepLinkBackLabel: String? = null,
    onDeepLinkBack: (() -> Unit)? = null,
    // Set by Home's Split quick-access tile so the flow opens straight on the New Split total
    // instead of History.
    startAtNewSplit: Boolean = false,
    // Opens the new split with its total and people already set.
    newSplitPrefill: SplitPrefill? = null,
    eventOptions: List<EventOptionUi> = emptyList(),
) {
    val colors = ProExpenseTheme.colors
    val dimens = ProExpenseTheme.dimensions
    val motion = ProExpenseTheme.motion
    val reduceMotion = rememberProReduceMotion()
    val rtl = rememberProRtl()
    val defaults =
        DefaultNames(
            template = stringResource(R.string.shared_default_person_name),
            firstPerson = stringResource(R.string.shared_default_person_you),
        )

    // When the caller already has this split's detail on the very first composition (the
    // common case now that ExpenseApp preloads sharedCostDetails), skip the Loading step
    // entirely and land directly on Details — otherwise even an instantly resolved deep link
    // still plays the Loading→Details crossfade animation (slide + fade, ~½s) before showing
    // real content, which itself reads as a blank-screen glitch. Loading stays reachable for a
    // genuine async wait (detail not loaded yet).
    val initialDetail = initialViewingId?.let { sharedCostDetails[it] }
    val startStep =
        when {
            newSplitPrefill != null -> SharedCostStep.Details
            startAtNewSplit -> SharedCostStep.Total
            initialDetail != null -> SharedCostStep.Details
            initialViewingId != null -> SharedCostStep.Loading
            else -> SharedCostStep.History
        }

    var step by rememberSaveable { mutableStateOf(startStep.name) }
    var showEventPicker by rememberSaveable { mutableStateOf(false) }
    var draft by rememberSaveable(stateSaver = SharedCostDraftSaver) {
        mutableStateOf(initialDetail?.toDraft(defaults) ?: newSplitPrefill?.toDraft(defaults) ?: SharedCostDraft())
    }
    // What is typed on the total step. It reaches the split only on Next, so no share is ever
    // worked out from a total that is still being typed.
    var entryTotal by rememberSaveable { mutableStateOf("") }
    var entryCount by rememberSaveable { mutableIntStateOf(SharedCostSplitLogic.MIN_PEOPLE) }
    var changingTotal by rememberSaveable { mutableStateOf(false) }
    var openedFromHistory by rememberSaveable { mutableStateOf(startStep == SharedCostStep.History) }
    // A prefilled split starts on the details step, so there is no total step behind it to go back to.
    var startedPrefilled by rememberSaveable { mutableStateOf(newSplitPrefill != null) }
    var viewingId by rememberSaveable { mutableStateOf(if (initialDetail != null) initialViewingId else null) }
    var detailsReadOnly by rememberSaveable { mutableStateOf(initialDetail != null) }
    var toast by remember { mutableStateOf<ProToastData?>(null) }
    var deleteTarget by remember { mutableStateOf<SharedCostHistoryItemUi?>(null) }
    var archiveTarget by remember { mutableStateOf<SharedCostHistoryItemUi?>(null) }
    var showActionsSheet by remember { mutableStateOf(false) }
    // Kept when the sheet closes: the sheet still draws this person while it slides away.
    var editingIndex by rememberSaveable { mutableIntStateOf(0) }
    var editSheetVisible by rememberSaveable { mutableStateOf(false) }
    var friendsSheetVisible by rememberSaveable { mutableStateOf(false) }
    // A new number per opening, so ticks from a sheet that was closed without Done never come back.
    var friendsSheetOpening by rememberSaveable { mutableIntStateOf(0) }
    val choosing = rememberChooseFriendsState(friendsSheetOpening)
    var newFriendVisible by rememberSaveable { mutableStateOf(false) }
    // Starts anywhere, so a form left over from an earlier split is never mistaken for this one's.
    var newFriendOpening by rememberSaveable { mutableIntStateOf(Random.nextInt()) }
    var newFriendName by rememberSaveable { mutableStateOf("") }
    // Who in the split is being added to the friends; the icons wait until it has ended.
    var addingIndex by rememberSaveable { mutableIntStateOf(NOBODY) }
    val defaultSplitTitle = stringResource(R.string.shared_split_default_title)

    val currentStep = SharedCostStep.valueOf(step)
    val viewingArchived = viewingId?.let { sharedCostDetails[it]?.isArchived } == true
    val isDeepLinkOrigin = onDeepLinkBack != null && viewingId == initialViewingId
    val context = LocalContext.current
    val friendsByKey = remember<Map<String, Friend>?>(friends) { friends?.associateBy { it.key } }
    // A saved split shows what is stored, so a friend added here or a bill that joined one is seen at once.
    val stored = viewingId?.takeIf { detailsReadOnly }?.let { sharedCostDetails[it] }?.toDraft(defaults)
    val shown = stored?.takeIf { it.friendCount >= draft.friendCount } ?: draft
    val details =
        shown
            .toUiState(homeCurrencySymbol, defaults, friendsByKey, isSaved = detailsReadOnly, captions = sameNameCaptions)
            .copy(canAddFriend = addingIndex == NOBODY)
    val names = details.participants.map { it.tag }

    fun tagOf(friend: FriendOption): String = friends?.firstOrNull { it.id == friend.id }?.tag ?: friend.name

    fun leaveArchivedSplit() {
        step = if (archivedHistory.size > 1) SharedCostStep.Archived.name else SharedCostStep.History.name
    }

    fun viewSplit(
        id: String,
        detail: SharedCostUiState,
    ) {
        viewingId = id
        draft = detail.toDraft(defaults)
        detailsReadOnly = true
        step = SharedCostStep.Details.name
    }

    fun openTotal(changing: Boolean) {
        entryTotal = draft.rawTotal
        entryCount = draft.peopleCount
        changingTotal = changing
        step = SharedCostStep.Total.name
    }

    // `draft` and `viewingId` are never cleared here: the page that is leaving still draws them while
    // it slides away. Opening another split sets both.
    fun leaveDetails() {
        val id = viewingId
        val split = id?.let { sharedCostDetails[it] }
        when {
            id == null && startedPrefilled -> onDismiss()
            id == null -> openTotal(changing = false)
            !detailsReadOnly && split != null -> {
                draft = split.toDraft(defaults)
                detailsReadOnly = true
            }
            isDeepLinkOrigin -> onDeepLinkBack?.invoke()
            viewingArchived -> step = SharedCostStep.Archived.name
            else -> step = SharedCostStep.History.name
        }
    }

    fun archive(split: SharedCostHistoryItemUi) {
        onArchiveSplit(split.id)
        toast =
            ProToastData(
                kind = ProToastKind.Archived,
                text = context.getString(R.string.shared_archived_toast, split.fullTitle),
                action =
                    ProToastAction(context.getString(R.string.shared_undo)) {
                        onUnarchiveSplit(split.id)
                        toast = null
                    },
            )
    }

    fun goBack() {
        when (currentStep) {
            SharedCostStep.Loading -> onDeepLinkBack?.invoke() ?: onDismiss()
            SharedCostStep.History -> onDismiss()
            SharedCostStep.Archived -> step = SharedCostStep.History.name
            SharedCostStep.Total ->
                when {
                    changingTotal -> step = SharedCostStep.Details.name
                    openedFromHistory -> step = SharedCostStep.History.name
                    else -> onDismiss()
                }
            SharedCostStep.Details -> leaveDetails()
        }
    }

    fun save() {
        // The page can still be tapped while it slides away: a second tap must not save the split again.
        if (step != SharedCostStep.Details.name) return
        if (!SharedCostSplitLogic.canSave(draft.rawTotal)) return
        val open = names.indexOfFirst { PersonKey.isOpen(it) }
        if (open >= 0) {
            editingIndex = open
            editSheetVisible = true
            return
        }
        val title = draft.note.trim().ifEmpty { defaultSplitTitle }
        val people =
            SplitPeopleUi(
                draft.payerIndex,
                draft.settledIndices,
                draft.eventId,
                draft.friendIndices(names, defaults, friendsByKey),
            )
        val id = viewingId
        // `names` never holds a blank: a cleared name is already "Person N" again (US-SHC-1).
        if (id != null) {
            onUpdateSplit(
                id,
                title,
                draft.rawTotal,
                draft.mode,
                names,
                draft.customShareRaws,
                draft.recordAsTransaction,
                people,
            )
        } else {
            onSaveSplit(
                title,
                draft.rawTotal,
                draft.mode,
                names,
                draft.customShareRaws,
                draft.recordAsTransaction,
                people,
            )
        }
        toast = savedToastMessage?.let { ProToastData(ProToastKind.Done, it) }
        onSaved()
        step = SharedCostStep.History.name
    }

    // sharedCostDetails loads asynchronously, so a deep link waits for its split. It applies once:
    // a later refresh must not pull the user back from History.
    var hasAppliedInitialViewing by rememberSaveable { mutableStateOf(initialDetail != null) }
    LaunchedEffect(initialViewingId, sharedCostDetails) {
        if (hasAppliedInitialViewing || initialViewingId == null) return@LaunchedEffect
        val detail = sharedCostDetails[initialViewingId] ?: return@LaunchedEffect
        viewSplit(initialViewingId, detail)
        hasAppliedInitialViewing = true
    }

    BackHandler(onBack = ::goBack)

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
                    // Details. A blank frame reads as loading; showing History even briefly reads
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
                            viewingId = null
                            draft = SharedCostDraft()
                            detailsReadOnly = false
                            startedPrefilled = false
                            openedFromHistory = true
                            openTotal(changing = false)
                        },
                        onItemClick = { item -> sharedCostDetails[item.id]?.let { viewSplit(item.id, it) } },
                        onBack = onDismiss,
                        onArchiveRequested = { archiveTarget = it },
                        onOpenArchived = { step = SharedCostStep.Archived.name },
                    )
                }
                SharedCostStep.Archived -> {
                    SharedCostsArchivedScreen(
                        items = archivedHistory,
                        isLoading = isLoading,
                        onItemClick = { item -> sharedCostDetails[item.id]?.let { viewSplit(item.id, it) } },
                        onBack = ::goBack,
                    )
                }
                SharedCostStep.Total -> {
                    SharedCostsTotalScreen(
                        rawTotal = entryTotal,
                        peopleCount = entryCount,
                        homeCurrencySymbol = homeCurrencySymbol,
                        backLabel =
                            when {
                                changingTotal -> stringResource(R.string.shared_costs_title)
                                openedFromHistory -> stringResource(R.string.shared_back_history)
                                else -> null
                            },
                        onBack = ::goBack,
                        onKey = { entryTotal = AmountInput.applyKey(entryTotal, it) },
                        onBackspace = { entryTotal = AmountInput.applyBackspace(entryTotal) },
                        onPeopleCountChange = { entryCount = it },
                        onNext = {
                            if (SharedCostSplitLogic.canSave(entryTotal)) {
                                draft = draft.withEntry(entryTotal, entryCount, defaults)
                                step = SharedCostStep.Details.name
                            }
                        },
                    )
                }
                SharedCostStep.Details -> {
                    SharedCostsDetailsScreen(
                        state = details,
                        homeCurrencySymbol = homeCurrencySymbol,
                        readOnly = detailsReadOnly,
                        friendOffers =
                            if (SharedCostFriendSlots.canAdd(names, defaults.template)) {
                                SharedCostFriendSlots
                                    .offer(friends.orEmpty(), names, recentFriendKeys)
                                    .map { it.toOption(sameNameCaptions[it.key]) }
                            } else {
                                emptyList()
                            },
                        eventName = eventOptions.firstOrNull { it.id == draft.eventId }?.name,
                        backLabel =
                            when {
                                viewingId == null || !detailsReadOnly -> stringResource(R.string.shared_costs_title)
                                isDeepLinkOrigin && deepLinkBackLabel != null -> deepLinkBackLabel
                                viewingArchived -> stringResource(R.string.shared_back_archived)
                                else -> stringResource(R.string.shared_back_history)
                            },
                        actions =
                            SplitDetailsActions(
                                onBack = ::goBack,
                                onMore = { showActionsSheet = true },
                                onEditTotal = { openTotal(changing = true) },
                                onNoteChange = { draft = draft.copy(note = it) },
                                onPeopleCountChange = { draft = draft.splitAgain(defaults, peopleCount = it) },
                                onModeSelected = { draft = draft.copy(mode = it).withPeople(defaults) },
                                onChooseFriends = {
                                    friendsSheetOpening++
                                    friendsSheetVisible = true
                                },
                                onAddFriend = {
                                    draft = draft.withFriends(listOf(tagOf(it)), emptySet(), defaults)
                                },
                                onEditPerson = {
                                    editingIndex = it
                                    editSheetVisible = true
                                },
                                onAddToFriends = {
                                    if (addingIndex == NOBODY) {
                                        // The message about the person before would lie over the answers of this one.
                                        toast = null
                                        newFriendOpening++
                                        addingIndex = it
                                    }
                                },
                                onPayerChange = { draft = draft.withPayer(it) },
                                onSettledToggle = { draft = draft.withSettledToggled(it) },
                                onPickEvent = { showEventPicker = true },
                                onRecordAsTransactionChange = { draft = draft.copy(recordAsTransaction = it) },
                                onSave = ::save,
                            ),
                    )
                }
            }
        }

        ProBottomSheetHost(
            visible = friendsSheetVisible,
            title = stringResource(R.string.shared_choose_friends),
            onClose = { friendsSheetVisible = false },
            fullHeight = true,
            contentPadding = dimens.screenPadding,
            containerColor = colors.paper,
        ) {
            key(friendsSheetOpening) {
                ChooseFriendsSheetContent(
                    friends = friends,
                    names = names,
                    recentFriendKeys = recentFriendKeys,
                    sameNameCaptions = sameNameCaptions,
                    resultOf = { ticked, unticked ->
                        draft.withFriends(ticked, unticked, defaults).toFriendsResult(homeCurrencySymbol, defaults)
                    },
                    onDone = { ticked, unticked ->
                        draft = draft.withFriends(ticked, unticked, defaults)
                        friendsSheetVisible = false
                    },
                    state = choosing,
                    onAddNew = { name ->
                        newFriendName = name
                        newFriendOpening++
                        newFriendVisible = true
                    },
                )
            }
        }
        val adding = addingIndex.takeIf { it in names.indices }
        newFriendForm(
            NewFriendRequest(
                visible = newFriendVisible || adding != null,
                opening = newFriendOpening,
                name = adding?.let { PersonKey.nameIn(names[it]) } ?: newFriendName,
                onSaved = { friend ->
                    if (adding != null) {
                        draft = draft.withFriend(adding, friend, defaults)
                    } else {
                        choosing.addSaved(friend)
                    }
                    addingIndex = NOBODY
                    newFriendVisible = false
                },
                onClose = {
                    addingIndex = NOBODY
                    newFriendVisible = false
                },
                bill =
                    adding?.let {
                        shown.billShare(
                            index = it,
                            name = names[it],
                            title = shown.note.trim().ifEmpty { defaultSplitTitle },
                            currency = CurrencyCode(homeCurrencyCode),
                            atEpochMillis =
                                viewingId?.let { id -> sharedCostDetails[id]?.recordedAtEpochMillis }
                                    ?: System.currentTimeMillis(),
                        )
                    },
                friendKeysOnBill =
                    shown.friendIndices(names, defaults, friendsByKey).map { PersonKey.of(names[it]) }.toSet(),
                otherKeysOnBill =
                    names.indices
                        .filter { it > 0 && it != adding }
                        .map { PersonKey.of(names[it]) }
                        .toSet(),
                onMessage = { toast = it },
            ),
        )

        ProBottomSheetHost(
            visible = editSheetVisible,
            title = stringResource(R.string.shared_edit_person_title),
            onClose = { editSheetVisible = false },
            fullHeight = true,
            contentPadding = dimens.screenPadding,
            containerColor = colors.paper,
        ) {
            val index = editingIndex
            SharedCostsEditPersonSheetContent(
                people = details.participants,
                activeIndex = index,
                mode = draft.mode,
                activeAmountRaw = draft.customShareRaws.getOrElse(index) { "" },
                equalShareLabel =
                    SharedCostSplitLogic.formatCents(
                        SharedCostSplitLogic.shareCents(draft.rawTotal, draft.peopleCount, index),
                        homeCurrencySymbol,
                    ),
                onPickPerson = { editingIndex = it },
                onNameChange = {
                    draft = draft.withName(index, SameName.resolve(it, friends.orEmpty()), defaults)
                },
                onPickFriend = { draft = draft.withName(index, tagOf(it), defaults) },
                onAmountKey = { key, freshEntry ->
                    draft = draft.withShare(index, { AmountInput.applyKey(if (freshEntry) "" else it, key) }, defaults)
                },
                onAmountBackspace = { freshEntry ->
                    draft = draft.withShare(index, { if (freshEntry) "" else AmountInput.applyBackspace(it) }, defaults)
                },
                onDone = { editSheetVisible = false },
                onNext = { editingIndex = index + 1 },
                isNameTaken = { SharedCostFriendSlots.isTaken(names, index, it) },
                homeCurrencySymbol = homeCurrencySymbol,
                friendOffers = { typed ->
                    SharedCostFriendSlots
                        .offer(friends.orEmpty(), names, recentFriendKeys, typed)
                        .map { it.toOption(sameNameCaptions[it.key]) }
                },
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
                            val title = archivedHistory.find { it.id == id }?.fullTitle.orEmpty()
                            onUnarchiveSplit(id)
                            toast =
                                ProToastData(
                                    ProToastKind.Done,
                                    context.getString(R.string.shared_restored_toast, title),
                                )
                            if (!isDeepLinkOrigin) leaveArchivedSplit()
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
                        draft = shown
                        detailsReadOnly = false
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

        ProToastHost(toast = toast, onDismiss = { toast = null })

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
                            deleteTarget?.fullTitle.orEmpty(),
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
                        if (deleteIsArchived) leaveArchivedSplit() else step = SharedCostStep.History.name
                    }
                }
                deleteTarget = null
            },
            dismissLabel = stringResource(R.string.shared_delete_cancel),
            onDismiss = { deleteTarget = null },
            confirmVariant = ProButtonVariant.Danger,
            dismissOnBack = true,
        )

        ArchiveQuestion(
            split = archiveTarget,
            onConfirm = {
                archiveTarget?.let { target ->
                    archive(target)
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
            onDismiss = { archiveTarget = null },
        )
    }
}

/** The same question for More → Archive and for a swipe in the list; [split] is null while nothing is asked. */
@Composable
private fun ArchiveQuestion(
    split: SharedCostHistoryItemUi?,
    onConfirm: () -> Unit,
    onDismiss: () -> Unit,
) {
    val colors = ProExpenseTheme.colors
    val title = rememberLast(split)?.fullTitle.orEmpty()
    ProAlertDialog(
        visible = split != null,
        icon = ProIconGlyph.Archive,
        iconTint = colors.onSurfaceVariant,
        iconBackground = colors.paperAlt,
        title = stringResource(R.string.shared_archive_title),
        body = AnnotatedString(stringResource(R.string.shared_archive_body, title)),
        confirmLabel = stringResource(R.string.shared_archive_confirm),
        onConfirm = onConfirm,
        dismissLabel = stringResource(R.string.shared_archive_cancel),
        onDismiss = onDismiss,
        confirmVariant = ProButtonVariant.Warning,
        dismissOnBack = true,
    )
}

@Preview(
    name = "Shared costs — archive question",
    widthDp = ProArtboard.PIXEL_9_PRO_WIDTH_DP,
    heightDp = ProArtboard.PIXEL_9_PRO_HEIGHT_DP,
    showBackground = true,
)
@Composable
private fun ArchiveQuestionPreview() {
    ProExpenseTheme {
        ArchiveQuestion(split = previewSharedHistoryItems.first(), onConfirm = {}, onDismiss = {})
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
    name = "Shared costs flow — total",
    widthDp = ProArtboard.PIXEL_9_PRO_WIDTH_DP,
    heightDp = ProArtboard.PIXEL_9_PRO_HEIGHT_DP,
    showBackground = true,
)
@Composable
private fun SharedCostsFlowTotalPreview() {
    ProExpenseTheme {
        SharedCostsFlow(onDismiss = {}, startAtNewSplit = true)
    }
}

@Preview(
    name = "Shared costs flow — details",
    widthDp = ProArtboard.PIXEL_9_PRO_WIDTH_DP,
    heightDp = ProArtboard.PIXEL_9_PRO_HEIGHT_DP,
    showBackground = true,
)
@Composable
private fun SharedCostsFlowDetailsPreview() {
    ProExpenseTheme {
        SharedCostsFlow(
            onDismiss = {},
            newSplitPrefill = SplitPrefill(rawTotal = "120", peopleCount = 4, note = "Dinner at Nobu"),
        )
    }
}
