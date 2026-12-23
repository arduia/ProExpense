package com.arduia.expense.feature.debt.entry

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.graphics.BitmapFactory
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.AnnotatedString
import com.arduia.expense.data.FriendRepository
import com.arduia.expense.domain.DebtDirection
import com.arduia.expense.domain.Friend
import com.arduia.expense.domain.FriendError
import com.arduia.expense.domain.LedgerItem
import com.arduia.expense.domain.LedgerSource
import com.arduia.expense.domain.Money
import com.arduia.expense.domain.PersonBalance
import com.arduia.expense.domain.PhotoProcessor
import com.arduia.expense.domain.PhotoResult
import com.arduia.expense.domain.PhotoSizing
import com.arduia.expense.feature.debt.AnswerSamePersonUseCase
import com.arduia.expense.feature.debt.FriendFormController
import com.arduia.expense.feature.debt.FriendFormOutcome
import com.arduia.expense.feature.debt.FriendFormSnapshot
import com.arduia.expense.feature.debt.ObservePeopleUseCase
import com.arduia.expense.feature.debt.PeopleData
import com.arduia.expense.feature.debt.PeopleModel
import com.arduia.expense.feature.debt.PeopleRow
import com.arduia.expense.feature.debt.PeopleTab
import com.arduia.expense.feature.debt.PersonSummary
import com.arduia.expense.feature.debt.R
import com.arduia.expense.feature.debt.RecordSettlementUseCase
import com.arduia.expense.feature.debt.SettleOutcome
import com.arduia.expense.feature.debt.photo.AndroidPhotoProcessor
import com.arduia.expense.feature.debt.ui.people.ContactInfoSheet
import com.arduia.expense.feature.debt.ui.people.FriendEditScreen
import com.arduia.expense.feature.debt.ui.people.FriendFormActions
import com.arduia.expense.feature.debt.ui.people.FriendFormUi
import com.arduia.expense.feature.debt.ui.people.FriendPictureSheet
import com.arduia.expense.feature.debt.ui.people.NewFriendSheet
import com.arduia.expense.feature.debt.ui.people.PeopleScreen
import com.arduia.expense.feature.debt.ui.people.PeopleUiState
import com.arduia.expense.feature.debt.ui.people.PersonDetailScreen
import com.arduia.expense.feature.debt.ui.people.PersonDetailUi
import com.arduia.expense.feature.debt.ui.people.PersonItemUi
import com.arduia.expense.feature.debt.ui.people.PersonPlanUi
import com.arduia.expense.feature.debt.ui.people.PersonRowUi
import com.arduia.expense.feature.debt.ui.people.SamePersonSheet
import com.arduia.expense.feature.debt.ui.people.SettleProblem
import com.arduia.expense.feature.debt.ui.people.SettleUi
import com.arduia.expense.feature.debt.ui.people.SettleUpSheet
import com.arduia.expense.feature.debt.ui.people.ShareSummarySheet
import com.arduia.expense.feature.debt.ui.people.lateLoanUi
import com.arduia.expense.ui.design.AmountInput
import com.arduia.expense.ui.design.DatePickerScreen
import com.arduia.expense.ui.design.PlatformDateFormatter
import com.arduia.expense.ui.design.ProAlertDialog
import com.arduia.expense.ui.design.ProButtonVariant
import com.arduia.expense.ui.design.ProIconGlyph
import com.arduia.expense.ui.design.ProToastAction
import com.arduia.expense.ui.design.ProToastHost
import com.arduia.expense.ui.theme.ProExpenseTheme
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import org.koin.compose.koinInject

private const val SEARCH_THRESHOLD = 10

interface PeopleFeatureEntry {
    /** People list and Person detail in one overlay; [initialPersonKey] opens a person directly (Home's sheets). */
    @Composable
    fun PeopleOverlay(
        onDismiss: () -> Unit,
        onSplitBill: () -> Unit,
        onRecordLoan: () -> Unit,
        modifier: Modifier = Modifier,
        homeCurrencySymbol: String = "$",
        homeCurrencyCode: String = "USD",
        initialPersonKey: String? = null,
        eventNames: Map<String, String> = emptyMap(),
        // The plans a person is in, supplied by the shell; null while they load (REQ-PLN-5 R18).
        plansOf: @Composable (personKey: String) -> List<PersonPlanUi>? = { emptyList() },
        onOpenPlan: (planId: String) -> Unit = {},
    )
}

internal class PeopleFeatureEntryImpl : PeopleFeatureEntry {
    @Composable
    override fun PeopleOverlay(
        onDismiss: () -> Unit,
        onSplitBill: () -> Unit,
        onRecordLoan: () -> Unit,
        modifier: Modifier,
        homeCurrencySymbol: String,
        homeCurrencyCode: String,
        initialPersonKey: String?,
        eventNames: Map<String, String>,
        plansOf: @Composable (personKey: String) -> List<PersonPlanUi>?,
        onOpenPlan: (planId: String) -> Unit,
    ) {
        val context = LocalContext.current
        val scope = rememberCoroutineScope()
        val observe: ObservePeopleUseCase = koinInject()
        val recordSettlement: RecordSettlementUseCase = koinInject()
        val answerSame: AnswerSamePersonUseCase = koinInject()
        val friendRepo: FriendRepository = koinInject()
        val processor: PhotoProcessor = remember { AndroidPhotoProcessor() }
        val dataOrNull by remember(observe) { observe() }.collectAsState(initial = null)
        var addSession by rememberSaveable { mutableStateOf(0) }
        var addOpen by rememberSaveable { mutableStateOf(false) }
        var editing by rememberSaveable { mutableStateOf(false) }
        var infoOpen by rememberSaveable { mutableStateOf(false) }
        var pickerFor by rememberSaveable { mutableStateOf(PICKER_NONE) }
        var deleteAsk by rememberSaveable { mutableStateOf(false) }
        var highlightKey by rememberSaveable { mutableStateOf<String?>(null) }
        var toast by remember { mutableStateOf<Pair<String, ProToastAction?>?>(null) }
        val addController = remember(addSession) { FriendFormController(friendRepo) }

        var openTab by rememberSaveable { mutableStateOf(true) }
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
        var shareRequested by rememberSaveable { mutableStateOf(false) }
        val detailBalance =
            data?.let { d ->
                selected?.let { k ->
                    d.ledger.balancesFor(k).firstOrNull {
                        selectedCurrency == null ||
                            it.currency.code == selectedCurrency
                    }
                }
            }
        val selectedFriend = data?.friends?.firstOrNull { it.key == selected }
        // A person who disappears (their last item removed and no saved friend) leaves the detail rather than showing a blank one.
        LaunchedEffect(data, selected) {
            if (data != null && selected != null && detailBalance == null && selectedFriend == null) selected = null
        }
        LaunchedEffect(data?.friends) { data?.friends?.let { addController.updateFriends(it) } }
        val editController =
            remember(selectedFriend?.id, editing) {
                if (editing && selectedFriend != null) FriendFormController(friendRepo, selectedFriend) else null
            }
        LaunchedEffect(data?.friends, editController) { data?.friends?.let { editController?.updateFriends(it) } }

        val photoPicker =
            rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri: Uri? ->
                val target = if (pickerFor == PICKER_ADD) addController else editController
                if (uri != null && target != null) {
                    target.beginPhoto()
                    scope.launch {
                        val bytes = withContext(Dispatchers.IO) { readCapped(context, uri) }
                        when (val r = bytes?.let { processor.squareJpeg(it) } ?: PhotoResult.Refused) {
                            is PhotoResult.Ready -> target.photoReady(r.jpeg)
                            PhotoResult.Refused -> target.photoRefused()
                        }
                    }
                }
            }
        val pickerController = if (pickerFor == PICKER_ADD) addController else editController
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
        // Remind (REQ-PRD-2 R3) lands on the person with the editable summary already open, once.
        LaunchedEffect(sheetBalance, shareRequested) {
            if (shareRequested && sheetBalance != null) {
                shareRequested = false
                shareText =
                    buildSummaryText(
                        context,
                        sheetBalance,
                        symbolFor(sheetBalance, homeCurrencySymbol, homeCurrencyCode),
                    )
            }
        }
        val personPlans = selected?.let { plansOf(it) }.orEmpty()
        if (sheetBalance != null) {
            val symbol = symbolFor(sheetBalance, homeCurrencySymbol, homeCurrencyCode)
            val detailUi = sheetBalance.toDetailUi(context, symbol, eventNames, selectedFriend)
            val onPhone: (String) -> Unit = { number ->
                startSafely(context, Intent(Intent.ACTION_DIAL, Uri.parse("tel:" + Uri.encode(number))))
            }
            val onEmail: (String) -> Unit = { address ->
                startSafely(context, Intent(Intent.ACTION_SENDTO, Uri.parse("mailto:" + Uri.encode(address))))
            }
            val onCopy: (String) -> Unit = { text ->
                copyToClipboard(context, text)
                toast = context.getString(R.string.friends_copied) to null
            }
            PersonDetailScreen(
                detail = detailUi,
                onEdit = if (selectedFriend != null) ({ editing = true }) else null,
                onInfo = if (selectedFriend != null) ({ infoOpen = true }) else null,
                onSettleUp = {
                    paidOnMillis = null
                    settleRaw = plainAmount(sheetBalance.net.amount.valueInCents)
                },
                onBack = { if (startedOnDetail) onDismiss() else selected = null },
                modifier = modifier,
                plans = personPlans,
                onOpenPlan = onOpenPlan,
            )
            ContactInfoSheet(
                visible = infoOpen && selectedFriend != null && !editing,
                detail = detailUi,
                onPhone = onPhone,
                onEmail = onEmail,
                onCopy = onCopy,
                onEdit = {
                    infoOpen = false
                    editing = true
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
        } else {
            val state =
                peopleState(
                    context,
                    data,
                    openTab,
                    query,
                    homeCurrencySymbol,
                    homeCurrencyCode,
                    eventNames,
                    highlightKey,
                )
            PeopleScreen(
                state = state,
                onTabChange = { openTab = it },
                onQueryChange = { query = it },
                onPersonClick = {
                    selected = it.key
                    selectedCurrency = it.currencyCode
                },
                onSplitBill = onSplitBill,
                onRecordLoan = onRecordLoan,
                onReviewPair = { reviewPair = true },
                onBack = onDismiss,
                modifier = modifier,
                onAddFriend = {
                    addSession++
                    addOpen = true
                },
                onRemind = {
                    selected = it.personKey
                    selectedCurrency = it.currencyCode
                    shareRequested = true
                },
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

        val addForm by addController.state.collectAsState()
        val editForm = editController?.state?.collectAsState()?.value
        val addUi = addForm.toUi(context, null, null)
        val editUi =
            editForm
                ?.toUi(context, selectedFriend, selectedFriend?.id)
                ?.blockedByPlans(context, selectedFriend?.name.orEmpty(), personPlans)
        val addPhoto = remember(addForm.newPhoto) { addForm.newPhoto?.toBitmap() }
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
                        onPicture = { pickerFor = PICKER_EDIT },
                        onSave = {
                            scope.launch {
                                val out = editController.save()
                                if (out is FriendFormOutcome.Saved) {
                                    selected = out.friend.key
                                    editing = false
                                }
                            }
                        },
                        onDelete = { deleteAsk = true },
                    ),
                onBack = { editing = false },
                modifier = modifier,
            )
        }
        NewFriendSheet(
            visible = addOpen,
            form = addUi.copy(photo = addPhoto),
            actions =
                FriendFormActions(
                    onName = addController::setName,
                    onPhone = addController::setPhone,
                    onEmail = addController::setEmail,
                    onNote = addController::setNote,
                    onExpand = addController::expand,
                    onPicture = { pickerFor = PICKER_ADD },
                    onSave = {
                        scope.launch {
                            val out = addController.save()
                            if (out is FriendFormOutcome.Saved) {
                                val friend = out.friend
                                val hasOpen =
                                    data?.ledger?.people()?.any {
                                        it.personKey == friend.key &&
                                            it.openItems.isNotEmpty()
                                    } ==
                                        true
                                openTab = hasOpen
                                query = ""
                                highlightKey = friend.key
                                addOpen = false
                                toast =
                                    context.getString(R.string.friends_added_toast, friend.name) to
                                    ProToastAction(context.getString(R.string.friends_added_view)) {
                                        selected = friend.key
                                        selectedCurrency = null
                                        toast = null
                                    }
                            }
                        }
                    },
                ),
            onClose = { addOpen = false },
        )
        val pickerForm = if (pickerFor == PICKER_ADD) addForm else editForm
        val pickerPhoto = if (pickerFor == PICKER_ADD) addPhoto else editPhoto
        FriendPictureSheet(
            visible = pickerFor != PICKER_NONE && pickerController != null,
            initial =
                pickerForm
                    ?.name
                    ?.trim()
                    ?.firstOrNull()
                    ?.uppercase()
                    .orEmpty(),
            selectedAvatar = pickerForm?.avatarIndex,
            photo = pickerPhoto,
            refused = pickerForm?.photoRefused == true,
            onPickPhoto = {
                photoPicker.launch(
                    PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly),
                )
            },
            onPickAvatar = {
                pickerController?.chooseAvatar(it)
                pickerFor = PICKER_NONE
            },
            onRemove = {
                pickerController?.removePicture()
                pickerFor = PICKER_NONE
            },
            onClose = { pickerFor = PICKER_NONE },
        )
        val friendName = selectedFriend?.name.orEmpty()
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
                        editing = false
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
        ProToastHost(message = toast?.first, onDismiss = { toast = null }, action = toast?.second)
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
        ?.displayName ?: key

private fun symbolFor(
    balance: PersonBalance,
    homeSymbol: String,
    homeCurrencyCode: String,
): String = if (balance.currency.code == homeCurrencyCode) homeSymbol else "${balance.currency.code} "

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
    openTab: Boolean,
    query: String,
    homeSymbol: String,
    homeCode: String,
    eventNames: Map<String, String>,
    highlightKey: String? = null,
): PeopleUiState {
    if (data == null) return PeopleUiState(isLoading = true, openTab = openTab)
    val now = System.currentTimeMillis()
    val all =
        PeopleModel.rows(
            data.ledger,
            if (openTab) PeopleTab.OPEN else PeopleTab.SETTLED,
            now,
            friends = data.friends,
            emptyCurrency =
                com.arduia.expense.domain
                    .CurrencyCode(homeCode),
        )
    val shown = PeopleModel.filterByName(all, query)
    val totals =
        data.ledger.totals(
            com.arduia.expense.domain
                .CurrencyCode(homeCode),
        )
    return PeopleUiState(
        openTab = openTab,
        owedToYouLabel = money(totals.owedToYou, homeSymbol),
        youOweLabel = money(totals.youOwe, homeSymbol),
        rows = shown.map { it.toRowUi(context, homeSymbol, homeCode, eventNames) },
        totalInTab = all.size,
        query = query,
        showSearch = all.size > SEARCH_THRESHOLD,
        pendingPair = data.pendingPairs.firstOrNull()?.let { (a, b) -> displayName(data, a) to displayName(data, b) },
        highlightKey = highlightKey,
        lateLoan = if (openTab) lateLoanUi(context.resources, data.ledger, now) else null,
    )
}

private fun PeopleRow.toRowUi(
    context: Context,
    homeSymbol: String,
    homeCode: String,
    eventNames: Map<String, String>,
): PersonRowUi {
    val res = context.resources
    val parts = mutableListOf<String>()
    if (openSplits > 0) parts += res.getQuantityString(R.plurals.people_row_splits, openSplits, openSplits)
    if (openLoans > 0) parts += res.getQuantityString(R.plurals.people_row_loans, openLoans, openLoans)
    eventId?.let { eventNames[it.value] }?.let { parts += it }
    val warn = (oldestOpenLoanAgeDays ?: 0) >= LOAN_AGE_WARN_DAYS
    if (warn && oldestOpenLoanAgeDays != null) {
        parts += res.getQuantityString(R.plurals.people_age_days, oldestOpenLoanAgeDays, oldestOpenLoanAgeDays)
    }
    val symbol = symbolFor(balance, homeSymbol, homeCode)
    val amount = money(balance.net, symbol)
    val settled = balance.openItems.isEmpty()
    val noRecords = balance.items.isEmpty()
    return PersonRowUi(
        key = balance.personKey,
        currencyCode = balance.currency.code,
        name = friend?.name ?: balance.displayName,
        friendId = friend?.id,
        initial = friend?.initial.orEmpty(),
        avatarIndex = friend?.avatarIndex,
        hasPhoto = friend?.hasPhoto == true,
        noRecords = noRecords,
        subtitle =
            when {
                noRecords -> context.getString(R.string.friends_no_records)
                settled -> ""
                else -> parts.joinToString(" · ")
            },
        subtitleWarn = warn,
        amountText =
            when {
                noRecords -> ""
                settled -> context.getString(R.string.people_settled_label)
                balance.isOwedToYou -> context.getString(R.string.people_owes_you, amount)
                else -> context.getString(R.string.people_you_owe_amount, amount)
            },
        owedToYou = balance.isOwedToYou,
    )
}

private const val LOAN_AGE_WARN_DAYS = 30

private fun PersonBalance.toDetailUi(
    context: Context,
    symbol: String,
    eventNames: Map<String, String>,
    friend: Friend? = null,
): PersonDetailUi {
    val even = openItems.isEmpty()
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
                even -> context.getString(R.string.people_net_even)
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
    val owedToMe = direction == DebtDirection.OWED_TO_ME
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

private fun buildSummaryText(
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

private const val PICKER_NONE = 0
private const val PICKER_ADD = 1
private const val PICKER_EDIT = 2
private const val HIGHLIGHT_MILLIS = 2_500L

private fun ByteArray.toBitmap(): ImageBitmap? = BitmapFactory.decodeByteArray(this, 0, size)?.asImageBitmap()

private fun readCapped(
    context: Context,
    uri: Uri,
): ByteArray? =
    runCatching {
        context.contentResolver.openInputStream(uri)?.use { input ->
            val out = java.io.ByteArrayOutputStream()
            val buffer = ByteArray(BUFFER_BYTES)
            var total = 0L
            while (true) {
                val n = input.read(buffer)
                if (n < 0) break
                total += n
                if (total > PhotoSizing.MAX_INPUT_BYTES) return@use null
                out.write(buffer, 0, n)
            }
            out.toByteArray()
        }
    }.getOrNull()

private const val BUFFER_BYTES = 64 * 1024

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

private fun FriendFormSnapshot.toUi(
    context: Context,
    friend: Friend?,
    friendId: String?,
): FriendFormUi {
    fun message(error: FriendError): String =
        when (error) {
            FriendError.NAME_EMPTY -> context.getString(R.string.friends_error_name_empty)
            FriendError.NAME_TOO_LONG -> context.getString(R.string.friends_error_name_long)
            FriendError.NAME_TAKEN -> context.getString(R.string.friends_error_name_taken, name.trim())
            FriendError.PHONE_INVALID -> context.getString(R.string.friends_error_phone)
            FriendError.EMAIL_INVALID -> context.getString(R.string.friends_error_email)
            FriendError.NOTE_TOO_LONG -> context.getString(R.string.friends_error_note)
        }
    return FriendFormUi(
        name = name,
        phone = phone,
        email = email,
        note = note,
        avatarIndex = avatarIndex,
        friendId = friendId,
        hasStoredPhoto = hasStoredPhoto && !photoRemoved,
        expanded = expanded,
        processing = processing,
        saving = saving,
        canSave = canSave,
        errors = errors.mapValues { (_, error) -> message(error) },
        deleteBlockedText =
            if (friend != null &&
                recordCount > 0
            ) {
                context.getString(R.string.friends_delete_blocked, friend.name)
            } else {
                null
            },
        canDelete = friend != null && recordCount == 0,
    )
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
