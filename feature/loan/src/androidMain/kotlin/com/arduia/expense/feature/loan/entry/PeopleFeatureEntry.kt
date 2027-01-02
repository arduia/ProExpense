package com.arduia.expense.feature.loan.entry

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.content.res.Resources
import android.net.Uri
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.Saver
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.AnnotatedString
import com.arduia.expense.data.ConnectRepository
import com.arduia.expense.data.FriendRepository
import com.arduia.expense.data.Result
import com.arduia.expense.domain.CurrencyCode
import com.arduia.expense.domain.Friend
import com.arduia.expense.domain.LedgerItem
import com.arduia.expense.domain.LedgerSource
import com.arduia.expense.domain.LoanDirection
import com.arduia.expense.domain.Money
import com.arduia.expense.domain.PersonBalance
import com.arduia.expense.domain.PersonKey
import com.arduia.expense.feature.loan.AddFriendRequest
import com.arduia.expense.feature.loan.AddFriendResult
import com.arduia.expense.feature.loan.AnswerSamePersonUseCase
import com.arduia.expense.feature.loan.FriendFilter
import com.arduia.expense.feature.loan.FriendFilterChoice
import com.arduia.expense.feature.loan.FriendFilterStore
import com.arduia.expense.feature.loan.FriendFormOutcome
import com.arduia.expense.feature.loan.FromSplits
import com.arduia.expense.feature.loan.ObservePeopleUseCase
import com.arduia.expense.feature.loan.PeopleData
import com.arduia.expense.feature.loan.PeopleModel
import com.arduia.expense.feature.loan.PeopleRow
import com.arduia.expense.feature.loan.PersonSummary
import com.arduia.expense.feature.loan.R
import com.arduia.expense.feature.loan.RecordSettlementUseCase
import com.arduia.expense.feature.loan.SettleOutcome
import com.arduia.expense.feature.loan.ui.people.ConnectionActions
import com.arduia.expense.feature.loan.ui.people.ConnectionDetailsSheet
import com.arduia.expense.feature.loan.ui.people.ConnectionScreen
import com.arduia.expense.feature.loan.ui.people.ContactInfoSheet
import com.arduia.expense.feature.loan.ui.people.FriendConnectionActions
import com.arduia.expense.feature.loan.ui.people.FriendEditScreen
import com.arduia.expense.feature.loan.ui.people.FriendFormActions
import com.arduia.expense.feature.loan.ui.people.FriendFormUi
import com.arduia.expense.feature.loan.ui.people.FromSplitRowUi
import com.arduia.expense.feature.loan.ui.people.FromSplitsActions
import com.arduia.expense.feature.loan.ui.people.PeopleActions
import com.arduia.expense.feature.loan.ui.people.PeopleScreen
import com.arduia.expense.feature.loan.ui.people.PeopleUiState
import com.arduia.expense.feature.loan.ui.people.PersonDetailScreen
import com.arduia.expense.feature.loan.ui.people.PersonDetailUi
import com.arduia.expense.feature.loan.ui.people.PersonItemUi
import com.arduia.expense.feature.loan.ui.people.PersonPlanUi
import com.arduia.expense.feature.loan.ui.people.PersonRowUi
import com.arduia.expense.feature.loan.ui.people.PersonTone
import com.arduia.expense.feature.loan.ui.people.SamePersonSheet
import com.arduia.expense.feature.loan.ui.people.SettleProblem
import com.arduia.expense.feature.loan.ui.people.SettleUi
import com.arduia.expense.feature.loan.ui.people.SettleUpSheet
import com.arduia.expense.feature.loan.ui.people.ShareSummarySheet
import com.arduia.expense.feature.loan.ui.people.lateLoanBadge
import com.arduia.expense.ui.design.AmountInput
import com.arduia.expense.ui.design.DatePickerScreen
import com.arduia.expense.ui.design.PlatformDateFormatter
import com.arduia.expense.ui.design.ProAlertDialog
import com.arduia.expense.ui.design.ProButtonVariant
import com.arduia.expense.ui.design.ProIconGlyph
import com.arduia.expense.ui.design.ProToastAction
import com.arduia.expense.ui.design.ProToastData
import com.arduia.expense.ui.design.ProToastHost
import com.arduia.expense.ui.design.ProToastKind
import com.arduia.expense.ui.design.connectedOnLabel
import com.arduia.expense.ui.theme.ProExpenseTheme
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.coroutines.withTimeoutOrNull
import org.koin.compose.koinInject
import kotlin.random.Random

private const val SEARCH_THRESHOLD = 10
private const val FROM_SPLITS_SHOWN = 3

interface PeopleFeatureEntry {
    /** People list and Person detail in one overlay; [initialPersonKey] opens a person directly (Home's sheets). */
    @Composable
    fun PeopleOverlay(
        onDismiss: () -> Unit,
        onSplitBill: () -> Unit,
        onRecordLoan: () -> Unit,
        // Keeps the open form; remembered above the PIN lock, as is this page's own saved state (REQ-PRD-3 R25).
        session: FriendFormSession,
        modifier: Modifier = Modifier,
        homeCurrencySymbol: String = "$",
        homeCurrencyCode: String = "USD",
        initialPersonKey: String? = null,
        eventNames: Map<String, String> = emptyMap(),
        // The plans a person is in, supplied by the shell; null while they load (REQ-PLN-5 R18).
        plansOf: @Composable (personKey: String) -> List<PersonPlanUi>? = { emptyList() },
        onOpenPlan: (planId: String) -> Unit = {},
        connect: PeopleConnect = PeopleConnect(),
        // The split a From splits row stands for.
        onOpenBill: (splitId: String) -> Unit = {},
        // Opens the From splits page directly; back then leaves the overlay (Reports).
        startOnFromSplits: Boolean = false,
    )

    /** Keeps an open friend form; remember it above the PIN lock where the form must outlive the lock. */
    @Composable
    fun rememberFriendFormSession(): FriendFormSession

    /**
     * Saves [request] as a friend, asking what has to be asked; null shows nothing. [onEnd] gets null when it was
     * closed without an answer, [onFormFailed] a New friend that could not be stored and is still open. Place it
     * last: its picture sheet and crop page also serve an Edit info [session] holds.
     */
    @Composable
    fun AddFriendFlow(
        session: FriendFormSession,
        request: AddFriendRequest?,
        onEnd: (AddFriendResult?) -> Unit,
        onFormFailed: () -> Unit,
        homeCurrencySymbol: String,
        homeCurrencyCode: String,
    )
}

internal class PeopleFeatureEntryImpl : PeopleFeatureEntry {
    @Composable
    override fun rememberFriendFormSession(): FriendFormSession = rememberFriendFormSessionImpl()

    @Composable
    override fun AddFriendFlow(
        session: FriendFormSession,
        request: AddFriendRequest?,
        onEnd: (AddFriendResult?) -> Unit,
        onFormFailed: () -> Unit,
        homeCurrencySymbol: String,
        homeCurrencyCode: String,
    ) = AddFriendFlowHost(session, request, onEnd, onFormFailed) { money ->
        money(money, symbolFor(money.currency.code, homeCurrencySymbol, homeCurrencyCode))
    }

    @Composable
    override fun PeopleOverlay(
        onDismiss: () -> Unit,
        onSplitBill: () -> Unit,
        onRecordLoan: () -> Unit,
        session: FriendFormSession,
        modifier: Modifier,
        homeCurrencySymbol: String,
        homeCurrencyCode: String,
        initialPersonKey: String?,
        eventNames: Map<String, String>,
        plansOf: @Composable (personKey: String) -> List<PersonPlanUi>?,
        onOpenPlan: (planId: String) -> Unit,
        connect: PeopleConnect,
        onOpenBill: (splitId: String) -> Unit,
        startOnFromSplits: Boolean,
    ) {
        val context = LocalContext.current
        val scope = rememberCoroutineScope()
        val observe: ObservePeopleUseCase = koinInject()
        val recordSettlement: RecordSettlementUseCase = koinInject()
        val answerSame: AnswerSamePersonUseCase = koinInject()
        val connections: ConnectRepository = koinInject()
        val friends: FriendRepository = koinInject()
        val connectionPages = rememberConnectionPages()
        val dataOrNull by remember(observe) { observe() }.collectAsState(initial = null)
        var adding by rememberSaveable(stateSaver = AddFriendRequestSaver) { mutableStateOf<AddFriendRequest?>(null) }
        var fromSplitsOpen by rememberSaveable { mutableStateOf(startOnFromSplits) }
        // Shares whose person became a friend here; they keep their place until the screen is left (REQ-SHC-3 R13).
        var justAdded by rememberSaveable { mutableStateOf(emptyList<String>()) }
        var editing by rememberSaveable { mutableStateOf(false) }
        var infoOpen by rememberSaveable { mutableStateOf(false) }
        var deleteAsk by rememberSaveable { mutableStateOf(false) }
        var highlightKey by rememberSaveable { mutableStateOf<String?>(null) }
        var toast by remember { mutableStateOf<ProToastData?>(null) }

        val filterStore: FriendFilterStore = koinInject()
        // Saved with the screen too, so turning the phone does not bring the kept filter back over a new friend.
        val filterChoice =
            rememberSaveable(
                saver =
                    Saver(
                        save = { it.current.value.id },
                        restore = { FriendFilterChoice(filterStore, FriendFilter.fromId(it)) },
                    ),
            ) {
                FriendFilterChoice(filterStore)
            }
        val filter by filterChoice.current.collectAsState()
        val listState = rememberLazyListState()
        var query by rememberSaveable { mutableStateOf("") }
        var selected by rememberSaveable { mutableStateOf(initialPersonKey) }
        var selectedCurrency by rememberSaveable { mutableStateOf<String?>(null) }
        var settleRaw by rememberSaveable { mutableStateOf<String?>(null) }
        var paidOnMillis by rememberSaveable { mutableStateOf<Long?>(null) }
        var paidOnPicker by rememberSaveable { mutableStateOf(false) }
        var shareText by rememberSaveable { mutableStateOf<String?>(null) }
        var reviewPair by rememberSaveable { mutableStateOf(false) }
        val startedOnDetail = remember { initialPersonKey != null }

        val data = dataOrNull
        // While a rename is stored the old name can be gone before Edit closes; the page then follows the new one.
        var savingKey by remember { mutableStateOf<String?>(null) }
        val shownKey = savingKey?.takeIf { data?.knows(selected) == false && data.knows(it) } ?: selected
        val detailBalance =
            data?.let { d ->
                shownKey?.let { d.ledger.mainBalance(it, selectedCurrency) }
            }
        val selectedFriend = shownKey?.let { data?.friend(it) }
        val unsavedFriend = shownKey?.let { data?.unsavedFriend(it) }
        val editable = selectedFriend ?: unsavedFriend
        // A person who disappears (their last item removed and no saved friend) leaves the detail rather than showing a blank one.
        LaunchedEffect(data, selected, editing) {
            // A new name reaches the ledger and the friends one after the other; Edit covers that moment.
            if (editing) return@LaunchedEffect
            if (data != null && selected != null && detailBalance == null && selectedFriend == null) selected = null
        }
        val startEditing = {
            session.clear()
            editing = true
        }
        val endEditing = {
            session.leave()
            editing = false
        }
        val editController =
            remember(session, selected, editable != null, editing) {
                val key = "edit:$selected"
                when {
                    !editing -> null
                    // After the PIN the form is there before the friends are read again.
                    editable == null -> session.held(key).takeIf { data == null }
                    else -> {
                        val saved = selectedFriend != null
                        val records = if (saved) 0 else detailBalance?.items?.size ?: 0
                        session.edit(key, editable, records, saved)
                    }
                }
            }
        LaunchedEffect(data?.friends, editController) { data?.friends?.let { editController?.updateFriends(it) } }

        val homeCurrency = homeCurrencyCode

        val sheetBalance =
            detailBalance
                ?: selectedFriend?.let {
                    PersonBalance(
                        it.key,
                        it.name,
                        com.arduia.expense.domain
                            .CurrencyCode(homeCurrency),
                        emptyList(),
                    )
                }
        val connectionUi =
            sheetBalance?.let { person ->
                data?.let {
                    val name = selectedFriend?.name ?: person.displayName
                    connectionUi(context, it, selectedFriend, name, person.personKey, connect.isUserSignedIn)
                }
            }
        val onConnectionChange: (Result<Unit>) -> Unit = {
            if (it is Result.Error) {
                toast = ProToastData(ProToastKind.Problem, context.getString(R.string.friend_change_failed))
            }
        }
        val openBill: (String) -> Unit = {
            justAdded = emptyList()
            onOpenBill(it)
        }
        val addFromSplit: (FromSplitRowUi) -> Unit = { row ->
            val share = data?.let(FromSplits::rows).orEmpty().firstOrNull { it.shareId == row.shareId }
            if (adding == null && share != null) {
                // The message about the person before would lie over the answers of this one.
                toast = null
                adding = share.toRequest(Random.nextInt())
            }
        }
        val personPlans = shownKey?.let { plansOf(it) }.orEmpty()
        if (sheetBalance != null) {
            val symbol = symbolFor(sheetBalance.currency.code, homeCurrencySymbol, homeCurrencyCode)
            val others = data?.ledger?.otherSettled(sheetBalance.personKey, sheetBalance.currency).orEmpty()
            val detailUi =
                sheetBalance.toDetailUi(context, symbol, eventNames, selectedFriend).let { ui ->
                    ui.copy(
                        settledItems =
                            ui.settledItems +
                                others.map {
                                    val itemSymbol =
                                        symbolFor(it.money.currency.code, homeCurrencySymbol, homeCurrencyCode)
                                    it.toItemUi(context, itemSymbol, eventNames, settled = true)
                                },
                    )
                }
            val onPhone: (String) -> Unit = { number ->
                startSafely(context, Intent(Intent.ACTION_DIAL, Uri.parse("tel:" + Uri.encode(number))))
            }
            val onEmail: (String) -> Unit = { address ->
                startSafely(context, Intent(Intent.ACTION_SENDTO, Uri.parse("mailto:" + Uri.encode(address))))
            }
            val onCopy: (String) -> Unit = { text ->
                copyToClipboard(context, text)
                toast = ProToastData(ProToastKind.Done, context.getString(R.string.friends_copied))
            }
            PersonDetailScreen(
                detail = detailUi,
                onEdit = if (editable != null) startEditing else null,
                onInfo = if (editable != null) ({ infoOpen = true }) else null,
                onSettleUp = {
                    paidOnMillis = null
                    settleRaw = plainAmount(sheetBalance.net.amount.valueInCents)
                },
                onBack = { if (startedOnDetail) onDismiss() else selected = null },
                modifier = modifier,
                plans = personPlans,
                onOpenPlan = onOpenPlan,
                connection = connectionUi,
                connectionActions =
                    FriendConnectionActions(
                        onConnect = {
                            scope.launch {
                                // Somebody known only from a split is saved first, so the connection is theirs.
                                val id =
                                    selectedFriend?.id
                                        ?: (friends.ensure(sheetBalance.displayName) as? Result.Success)?.data?.id
                                connect.onCode(id)
                            }
                        },
                        onShowCode = { selectedFriend?.let { connect.onShowCode(it.id) } },
                        onDetails = { connectionPages.isDetailsOpen = true },
                        onScan = { selectedFriend?.let { connect.onScan(it.id) } },
                        onSend = { selectedFriend?.let { connect.onSend(it.id) } },
                        onConnectAgain = {
                            selectedFriend?.let { scope.launch { onConnectionChange(connections.connectAgain(it.id)) } }
                        },
                    ),
            )
            if (connectionUi != null) {
                ConnectionDetailsSheet(
                    visible = connectionPages.isDetailsOpen && connectionUi.isConnected && !editing,
                    ui = connectionUi,
                    onClose = { connectionPages.isDetailsOpen = false },
                )
            }
            ContactInfoSheet(
                visible = infoOpen && editable != null && !editing,
                detail = detailUi,
                onPhone = onPhone,
                onEmail = onEmail,
                onCopy = onCopy,
                onEdit = {
                    infoOpen = false
                    startEditing()
                },
                onClose = { infoOpen = false },
            )
            val raw = settleRaw
            val settleUi = raw?.let { settleUi(context, sheetBalance, it, symbol, paidOnMillis) }
            SettleUpSheet(
                visible = raw != null,
                settle = settleUi ?: SettleUi(sheetBalance.displayName, "", ""),
                onAmountChange = { settleRaw = it },
                onRecord = {
                    val amount = settleRaw ?: return@SettleUpSheet
                    scope.launch {
                        val at = paidOnMillis ?: System.currentTimeMillis()
                        if (recordSettlement(sheetBalance, amount, at) == SettleOutcome.Recorded) settleRaw = null
                    }
                },
                onClose = { settleRaw = null },
                onPickPaidOn = { paidOnPicker = true },
            )
            DatePickerScreen(
                visible = paidOnPicker,
                title = stringResource(R.string.people_settle_paid_on),
                initialEpochMillis = paidOnMillis ?: System.currentTimeMillis(),
                allowClear = false,
                onApply = { picked ->
                    paidOnMillis = pickedToPaidOn(picked, System.currentTimeMillis())
                    paidOnPicker = false
                },
                onClear = {},
                onDismiss = { paidOnPicker = false },
                maxEpochMillis = todayAsUtcMidnight(System.currentTimeMillis()),
            )
            ShareSummarySheet(
                visible = shareText != null,
                text = shareText.orEmpty(),
                onTextChange = { shareText = it },
                onShare = {
                    shareText?.let { sendText(context, it) }
                    shareText = null
                },
                onClose = { shareText = null },
            )
        } else if (fromSplitsOpen) {
            FromSplitsPage(
                data = data,
                justAdded = justAdded.toSet(),
                canAdd = adding == null,
                actions =
                    FromSplitsActions(
                        onBack = { if (startOnFromSplits) onDismiss() else fromSplitsOpen = false },
                        onOpenBill = openBill,
                        onAdd = addFromSplit,
                    ),
                onToast = { toast = it },
                modifier = modifier,
            ) { money(it, symbolFor(it.currency.code, homeCurrencySymbol, homeCurrencyCode)) }
        } else {
            val state =
                peopleState(
                    context,
                    data,
                    filter,
                    query,
                    homeCurrencySymbol,
                    homeCurrencyCode,
                    eventNames,
                    highlightKey,
                    justAdded.toSet(),
                ).copy(canAdd = adding == null)
            PeopleScreen(
                state = state,
                actions =
                    PeopleActions(
                        onFilter = filterChoice::choose,
                        onQueryChange = { query = it },
                        onPersonClick = {
                            justAdded = emptyList()
                            selected = it.key
                            selectedCurrency = it.currencyCode
                        },
                        onSplitBill = onSplitBill,
                        onRecordLoan = onRecordLoan,
                        onReviewPair = { reviewPair = true },
                        onBack = onDismiss,
                        onAddFriend = { if (adding == null) adding = AddFriendRequest(Random.nextInt()) },
                        onOpenBill = openBill,
                        onAddFromSplit = addFromSplit,
                        onSeeAllFromSplits = { fromSplitsOpen = true },
                        onCode = { connect.onCode(null) },
                    ),
                modifier = modifier,
                listState = listState,
            )
            val pair = data?.pendingPairs?.firstOrNull()
            SamePersonSheet(
                visible = reviewPair && pair != null,
                pair = pair?.let { (a, b) -> displayName(data, a) to displayName(data, b) },
                onSame = { pair?.let { (a, b) -> scope.launch { answerSame(a, b, true) } } },
                onDifferent = { pair?.let { (a, b) -> scope.launch { answerSame(a, b, false) } } },
                onClose = { reviewPair = false },
            )
        }

        val editedFriend = session.friend.takeIf { editController != null }
        val editForm = editController?.state?.collectAsState()?.value
        val editUi =
            editForm
                ?.toUi(context, editedFriend, editedFriend?.id)
                ?.blockedByPlans(context, editedFriend?.name.orEmpty(), personPlans)
                ?.copy(savedName = editedFriend?.name, connection = connectionUi?.takeIf { it.isConnected })
        val editPhoto = remember(editForm?.newPhoto) { editForm?.newPhoto?.toBitmap() }

        if (editing && editController != null && editUi != null) {
            FriendEditScreen(
                form = editUi.copy(photo = editPhoto),
                actions =
                    FriendFormActions(
                        onName = editController::setName,
                        onPhone = editController::setPhone,
                        onEmail = editController::setEmail,
                        onNote = editController::setNote,
                        onExpand = editController::expand,
                        onPicture = session::openPicture,
                        onSave = {
                            scope.launch {
                                savingKey = PersonKey.renamed(selected.orEmpty(), editUi.name)
                                val out = editController.save()
                                if (out is FriendFormOutcome.Saved) {
                                    val key = out.friend.key
                                    val hadRecords = detailBalance != null
                                    withTimeoutOrNull(RENAME_WAIT_MILLIS) {
                                        snapshotFlow { dataOrNull }.first { it?.shows(key, hadRecords) == true }
                                    }
                                    selected = key
                                    endEditing()
                                }
                                savingKey = null
                            }
                        },
                        onDelete = { deleteAsk = true },
                        onConnection = { connectionPages.isPageOpen = true },
                    ),
                onBack = endEditing,
                modifier = modifier,
            )
            if (connectionPages.isPageOpen && connectionUi?.isConnected == true) {
                ConnectionScreen(
                    ui = connectionUi,
                    actions =
                        ConnectionActions(
                            onBack = connectionPages::closePage,
                            onAskToEnd = { connectionPages.isAskingToEnd = true },
                            onStay = { connectionPages.isAskingToEnd = false },
                            onEnd = {
                                val id = editedFriend?.id
                                connectionPages.isAskingToEnd = false
                                scope.launch {
                                    val ended = id?.let { connections.end(it) } ?: return@launch
                                    onConnectionChange(ended)
                                    if (ended is Result.Success) {
                                        connectionPages.closePage()
                                        // The friend's page shows that it ended; only typed changes keep the form open.
                                        if (!editForm.canSave) endEditing()
                                    }
                                }
                            },
                        ),
                    modifier = modifier,
                    isAskingToEnd = connectionPages.isAskingToEnd,
                )
            }
        }
        AddFriendFlow(
            session = session,
            request = adding,
            onEnd = { result ->
                val fromBill = adding?.bill != null
                adding = null
                if (result is AddFriendResult.Added && !fromBill) {
                    val friend = result.friend
                    filterChoice.showAllForNewFriend()
                    query = ""
                    highlightKey = friend.key
                    toast =
                        ProToastData(
                            kind = ProToastKind.Done,
                            text = context.getString(R.string.friends_added_toast, friend.name),
                            action =
                                ProToastAction(context.getString(R.string.friends_added_view)) {
                                    selected = friend.key
                                    selectedCurrency = null
                                    toast = null
                                },
                        )
                } else {
                    if (result is AddFriendResult.Added && result.isNew) justAdded = justAdded + result.shareIds
                    result?.toToast(context)?.let { toast = it }
                }
            },
            onFormFailed = { toast = couldNotSave(context) },
            homeCurrencySymbol = homeCurrencySymbol,
            homeCurrencyCode = homeCurrencyCode,
        )
        val friendName = (selectedFriend ?: editedFriend)?.name.orEmpty()
        ProAlertDialog(
            visible = deleteAsk,
            icon = ProIconGlyph.Trash,
            iconTint = ProExpenseTheme.colors.danger,
            iconBackground = ProExpenseTheme.colors.dangerSoft,
            title = stringResource(R.string.friends_delete_title, friendName),
            body = AnnotatedString(stringResource(R.string.friends_delete_body, friendName)),
            confirmLabel = stringResource(R.string.friends_delete_confirm),
            onConfirm = {
                deleteAsk = false
                scope.launch {
                    if (editController?.delete() is FriendFormOutcome.Saved) {
                        endEditing()
                        selected = null
                    }
                }
            },
            dismissLabel = stringResource(R.string.friends_delete_cancel),
            onDismiss = { deleteAsk = false },
            confirmVariant = ProButtonVariant.Danger,
        )
        LaunchedEffect(highlightKey) {
            if (highlightKey != null) {
                kotlinx.coroutines.delay(HIGHLIGHT_MILLIS)
                highlightKey = null
            }
        }
        ProToastHost(toast = toast, onDismiss = { toast = null })
    }
}

object PeopleFeatureUi : PeopleFeatureEntry by PeopleFeatureEntryImpl()

private fun displayName(
    data: PeopleData?,
    key: String,
): String =
    data
        ?.ledger
        ?.people()
        ?.firstOrNull { it.personKey == key }
        ?.displayName ?: PersonKey.nameIn(key)

private fun symbolFor(
    currencyCode: String,
    homeSymbol: String,
    homeCurrencyCode: String,
): String = if (currencyCode == homeCurrencyCode) homeSymbol else "$currencyCode "

private const val CENTS_PER_UNIT = 100L

private fun plainAmount(cents: Long): String {
    val fraction = (cents % CENTS_PER_UNIT).toString().padStart(2, '0')
    return "${cents / CENTS_PER_UNIT}.$fraction"
}

private fun money(
    value: Money,
    symbol: String,
): String = AmountInput.formatMoney(value.amount.valueInCents, symbol)

private fun peopleState(
    context: Context,
    data: PeopleData?,
    filter: FriendFilter,
    query: String,
    homeSymbol: String,
    homeCode: String,
    eventNames: Map<String, String>,
    highlightKey: String? = null,
    justAdded: Set<String> = emptySet(),
): PeopleUiState {
    if (data == null) return PeopleUiState(isLoading = true, filter = filter)
    val now = System.currentTimeMillis()
    val home = CurrencyCode(homeCode)
    val addedHere = FromSplits.newFriendsHere(data, justAdded)
    val all = PeopleModel.friends(data.ledger, data.friends, now, home).filter { it.balance.personKey !in addedHere }
    val allFromSplits = FromSplits.rows(data, justAdded)
    val inFilter = PeopleModel.matching(all, filter)
    val fromSplitsInFilter = FromSplits.matching(allFromSplits, filter)
    val showSearch = all.distinctBy { it.balance.personKey }.size + allFromSplits.size > SEARCH_THRESHOLD
    // Text typed while the field was offered must not narrow the list once it is gone.
    val appliedQuery = if (showSearch) query else ""
    val totals = data.ledger.totals(home)
    val rows = PeopleModel.filterByName(inFilter, appliedQuery)
    val fromSplits = FromSplits.matching(allFromSplits, filter, appliedQuery)
    return PeopleUiState(
        filter = filter,
        hasFriends = all.isNotEmpty() || allFromSplits.isNotEmpty(),
        showTotals = allFromSplits.isNotEmpty() || all.any { it.isOpen },
        owedToYouLabel = money(totals.owedToYou, homeSymbol),
        youOweLabel = money(totals.youOwe, homeSymbol),
        rows = rows.map { it.toRowUi(context, homeSymbol, homeCode, eventNames, now).apartFrom(data, context.resources) },
        fromSplits =
            fromSplits.take(FROM_SPLITS_SHOWN).map { row ->
                row.toUi(context) { money(it, symbolFor(it.currency.code, homeSymbol, homeCode)) }
            },
        found = rows.size + fromSplits.size,
        totalInFilter = inFilter.size + fromSplitsInFilter.size,
        query = appliedQuery,
        showSearch = showSearch,
        pendingPair = data.pendingPairs.firstOrNull()?.let { (a, b) -> displayName(data, a) to displayName(data, b) },
        highlightKey = highlightKey,
    )
}

/** Two friends of one name are told apart by the day they connected (REQ-PRD-5 R25). */
private fun PersonRowUi.apartFrom(
    data: PeopleData,
    resources: Resources,
): PersonRowUi {
    val link = data.link(friendId)?.takeIf { it.isConnected } ?: return this
    val name = PersonKey.nameIn(key)
    if (data.friends.count { PersonKey.nameIn(it.key) == name } < 2) return this
    val hasItems = data.ledger.balancesFor(key).any { it.items.isNotEmpty() }
    val shared = subtitle.takeIf { hasItems && it.isNotEmpty() }
    return copy(subtitle = listOfNotNull(connectedOnLabel(resources, link.connectedAtEpochMillis), shared).joinToString(" · "))
}

private fun PeopleRow.toRowUi(
    context: Context,
    homeSymbol: String,
    homeCode: String,
    eventNames: Map<String, String>,
    nowMillis: Long,
): PersonRowUi {
    val lateBadge = lateLoanBadge(context.resources, balance, nowMillis)
    // The badge already says it; without one, an old loan still shows its age here.
    val warnAgeDays = oldestOpenLoanAgeDays?.takeIf { lateBadge == null && it >= LOAN_AGE_WARN_DAYS }
    val symbol = symbolFor(balance.currency.code, homeSymbol, homeCode)
    val amount = money(balance.net, symbol)
    val noRecords = balance.items.isEmpty()
    return PersonRowUi(
        key = balance.personKey,
        currencyCode = balance.currency.code,
        name = name,
        friendId = friend?.id,
        initial = friend?.initial.orEmpty(),
        avatarIndex = friend?.avatarIndex,
        hasPhoto = friend?.hasPhoto == true,
        lateBadge = lateBadge,
        subtitle =
            when {
                noRecords -> context.getString(R.string.friends_no_records)
                !isOpen -> ""
                else -> openItemsLine(context.resources, eventNames, warnAgeDays)
            },
        subtitleWarn = warnAgeDays != null,
        amountText =
            when {
                noRecords -> ""
                !isOpen -> context.getString(R.string.people_settled_label)
                isEven -> context.getString(R.string.friends_even_label)
                balance.isOwedToYou -> context.getString(R.string.people_owes_you, amount)
                else -> context.getString(R.string.people_you_owe_amount, amount)
            },
        tone =
            when {
                !isOpen || isEven -> PersonTone.Neutral
                balance.isOwedToYou -> PersonTone.OwesYou
                else -> PersonTone.YouOwe
            },
    )
}

private fun PeopleRow.openItemsLine(
    res: Resources,
    eventNames: Map<String, String>,
    ageDays: Int?,
): String =
    listOfNotNull(
        openSplits.takeIf { it > 0 }?.let { res.getQuantityString(R.plurals.people_row_splits, it, it) },
        openLoans.takeIf { it > 0 }?.let { res.getQuantityString(R.plurals.people_row_loans, it, it) },
        eventId?.let { eventNames[it.value] },
        ageDays?.let { res.getQuantityString(R.plurals.people_age_days, it, it) },
    ).joinToString(" · ")

private const val LOAN_AGE_WARN_DAYS = 30

private fun PersonBalance.toDetailUi(
    context: Context,
    symbol: String,
    eventNames: Map<String, String>,
    friend: Friend? = null,
): PersonDetailUi {
    val settled = openItems.isEmpty()
    val even = net.amount.valueInCents == 0L
    return PersonDetailUi(
        name = friend?.name ?: displayName,
        friendId = friend?.id,
        initial = friend?.initial.orEmpty(),
        avatarIndex = friend?.avatarIndex,
        hasPhoto = friend?.hasPhoto == true,
        phone = friend?.phone,
        email = friend?.email,
        note = friend?.note,
        netLabel = money(net, symbol),
        netCaption =
            when {
                settled -> context.getString(R.string.people_net_even)
                even -> context.getString(R.string.friends_even_label)
                isOwedToYou -> context.getString(R.string.people_net_owes_you, displayName)
                else -> context.getString(R.string.people_net_you_owe, displayName)
            },
        owedToYou = isOwedToYou,
        isEven = even,
        openItems = openItems.map { it.toItemUi(context, symbol, eventNames, settled = false) },
        settledItems = settledItems.map { it.toItemUi(context, symbol, eventNames, settled = true) },
    )
}

private fun LedgerItem.toItemUi(
    context: Context,
    symbol: String,
    eventNames: Map<String, String>,
    settled: Boolean,
): PersonItemUi {
    val kind =
        context.getString(
            if (source == LedgerSource.SPLIT) R.string.people_item_split else R.string.people_item_loan,
        )
    val meta =
        listOfNotNull(
            kind,
            eventId?.let { eventNames[it.value] },
            PlatformDateFormatter.shortDateLabel(atEpochMillis),
        )
    val owedToMe = direction == LoanDirection.OWED_TO_ME
    val shown = if (settled) money else openAmount
    val amount = money(shown, symbol)
    return PersonItemUi(
        title = title,
        meta = meta.joinToString(" · "),
        amountText = if (settled) amount else (if (owedToMe) "+" else "−") + amount,
        owedToYou = owedToMe,
        isLoan = source == LedgerSource.LOAN,
    )
}

private fun settleUi(
    context: Context,
    balance: PersonBalance,
    raw: String,
    symbol: String,
    paidOnMillis: Long?,
): SettleUi {
    val now = System.currentTimeMillis()
    val paidOn = paidOnMillis ?: now
    val open = balance.openItems
    val cents =
        com.arduia.expense.domain.Amount
            .parseOrNull(raw)
            ?.valueInCents ?: 0L
    val check =
        com.arduia.expense.domain.PersonLedger
            .checkSettle(balance, cents)
    val net = balance.net.amount.valueInCents
    return SettleUi(
        personName = balance.displayName,
        openLabel =
            context.getString(
                R.string.people_settle_open,
                money(balance.net, symbol),
                context.resources.getQuantityString(R.plurals.people_item_count, open.size, open.size),
            ),
        amountRaw = raw,
        paidOnLabel = PlatformDateFormatter.shortDateLabel(paidOn),
        problem =
            when {
                paidOn > now -> SettleProblem.InFuture
                else -> amountProblem(check, raw)
            },
        maxLabel = money(balance.net, symbol),
        partRemainingLabel =
            if (check == com.arduia.expense.domain.SettleCheck.Ok && cents < net) {
                AmountInput.formatMoney(net - cents, symbol)
            } else {
                null
            },
    )
}

private fun amountProblem(
    check: com.arduia.expense.domain.SettleCheck,
    raw: String,
): SettleProblem =
    when (check) {
        com.arduia.expense.domain.SettleCheck.Ok -> SettleProblem.None
        com.arduia.expense.domain.SettleCheck.TooMuch -> SettleProblem.TooMuch
        com.arduia.expense.domain.SettleCheck.NotPositive ->
            if (raw.isBlank()) SettleProblem.None else SettleProblem.NotPositive
        com.arduia.expense.domain.SettleCheck.InFuture -> SettleProblem.InFuture
    }

/** The date picker speaks UTC midnights; this is today's local date as one, the latest day it may pick. */
private fun todayAsUtcMidnight(now: Long): Long {
    val local =
        java.util.Calendar
            .getInstance()
            .apply { timeInMillis = now }
    return java.util.Calendar
        .getInstance(java.util.TimeZone.getTimeZone("UTC"))
        .apply {
            clear()
            set(
                local.get(java.util.Calendar.YEAR),
                local.get(java.util.Calendar.MONTH),
                local.get(java.util.Calendar.DAY_OF_MONTH),
            )
        }.timeInMillis
}

/** A picked day at the current time of day, never later than now (so picking today records now). */
private fun pickedToPaidOn(
    pickedUtcMidnight: Long,
    now: Long,
): Long {
    val picked =
        java.util.Calendar
            .getInstance(java.util.TimeZone.getTimeZone("UTC"))
            .apply { timeInMillis = pickedUtcMidnight }
    val nowLocal =
        java.util.Calendar
            .getInstance()
            .apply { timeInMillis = now }
    val at =
        java.util.Calendar
            .getInstance()
            .apply {
                timeInMillis = now
                set(
                    picked.get(java.util.Calendar.YEAR),
                    picked.get(java.util.Calendar.MONTH),
                    picked.get(java.util.Calendar.DAY_OF_MONTH),
                )
                set(java.util.Calendar.HOUR_OF_DAY, nowLocal.get(java.util.Calendar.HOUR_OF_DAY))
                set(java.util.Calendar.MINUTE, nowLocal.get(java.util.Calendar.MINUTE))
            }.timeInMillis
    return minOf(at, now)
}

/** Kept with its sheet but not opened from any screen (REQ-PRD-3 R20). */
internal fun buildSummaryText(
    context: Context,
    balance: PersonBalance,
    symbol: String,
): String {
    val summary = PersonSummary.of(balance)
    val name = summary.personName
    val lines =
        summary.lines.map {
            val amount = AmountInput.formatMoney(it.money.amount.valueInCents, symbol)
            val date = PlatformDateFormatter.shortDateLabel(it.atEpochMillis)
            if (it.isOwedToYou) {
                context.getString(R.string.people_summary_owes_me, it.title, name, amount, date)
            } else {
                context.getString(R.string.people_summary_i_owe, it.title, name, amount, date)
            }
        }
    val net = AmountInput.formatMoney(summary.net.amount.valueInCents, symbol)
    val total =
        if (summary.isOwedToYou) {
            context.getString(R.string.people_summary_total_owes_me, name, net)
        } else {
            context.getString(R.string.people_summary_total_i_owe, name, net)
        }
    return (listOf(context.getString(R.string.people_summary_title, name)) + lines + total).joinToString("\n")
}

/** Hands the text to the system share sheet; nothing leaves the phone except through the app the user picks. */
internal fun sendText(
    context: Context,
    text: String,
) {
    val send = Intent(Intent.ACTION_SEND).setType("text/plain").putExtra(Intent.EXTRA_TEXT, text)
    context.startActivity(Intent.createChooser(send, null).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
}

private const val HIGHLIGHT_MILLIS = 2_500L
private const val RENAME_WAIT_MILLIS = 1_000L

private fun startSafely(
    context: Context,
    intent: Intent,
) {
    runCatching { context.startActivity(intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)) }
}

private fun copyToClipboard(
    context: Context,
    text: String,
) {
    val manager = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
    manager.setPrimaryClip(ClipData.newPlainText("friend", text))
}

private fun FriendFormUi.blockedByPlans(
    context: Context,
    name: String,
    plans: List<PersonPlanUi>,
): FriendFormUi =
    if (plans.isEmpty()) {
        this
    } else {
        copy(
            canDelete = false,
            deleteBlockedTitle =
                context.resources.getQuantityString(R.plurals.friends_in_plans_title, plans.size, name, plans.size),
            deleteBlockedText =
                context.resources.getQuantityString(
                    R.plurals.friends_in_plans_body,
                    plans.size,
                    plans.joinToString { it.name },
                    name,
                ),
        )
    }
