package com.arduia.expense.feature.plan.ui

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.OffsetMapping
import androidx.compose.ui.text.input.TransformedText
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.arduia.expense.domain.Plan
import com.arduia.expense.feature.plan.FriendOption
import com.arduia.expense.feature.plan.R
import com.arduia.expense.feature.plan.ui.detail.PREVIEW_ABOUT
import com.arduia.expense.feature.plan.ui.events.EventItemFormState
import com.arduia.expense.feature.plan.ui.events.EventItemSheetContent
import com.arduia.expense.feature.plan.ui.events.ItemCategories
import com.arduia.expense.feature.plan.ui.events.SetupItemsSection
import com.arduia.expense.feature.plan.ui.groupcosts.GroupFriendOption
import com.arduia.expense.feature.plan.ui.preview.DraftPlanItem
import com.arduia.expense.feature.plan.ui.preview.EVENT_NAME_MAX
import com.arduia.expense.feature.plan.ui.preview.EventCreateFormState
import com.arduia.expense.shared.CurrencyCatalog
import com.arduia.expense.ui.design.AmountInput
import com.arduia.expense.ui.design.PlatformDateFormatter
import com.arduia.expense.ui.design.ProAlertDialog
import com.arduia.expense.ui.design.ProAvatar
import com.arduia.expense.ui.design.ProBottomSheetHost
import com.arduia.expense.ui.design.ProButton
import com.arduia.expense.ui.design.ProButtonSize
import com.arduia.expense.ui.design.ProButtonVariant
import com.arduia.expense.ui.design.ProFlatHeader
import com.arduia.expense.ui.design.ProIcon
import com.arduia.expense.ui.design.ProIconGlyph
import com.arduia.expense.ui.design.ProMultilineField
import com.arduia.expense.ui.design.ProTextAction
import com.arduia.expense.ui.design.proClickable
import com.arduia.expense.ui.design.proOptionRowPadding
import com.arduia.expense.ui.design.proToastFloor
import com.arduia.expense.ui.design.rememberAutoFocusRequester
import com.arduia.expense.ui.theme.ProArtboard
import com.arduia.expense.ui.theme.ProExpenseTheme
import androidx.compose.ui.text.AnnotatedString as PlainText

@OptIn(androidx.compose.foundation.layout.ExperimentalLayoutApi::class)
@Composable
fun PlanKindChooser(
    isTrip: Boolean,
    isGroup: Boolean,
    onEvent: () -> Unit,
    onTrip: () -> Unit,
    onGroup: (() -> Unit)?,
) {
    val dimens = ProExpenseTheme.dimensions
    val selected = PlanKind.of(isTrip, isGroup)
    val kinds = if (onGroup != null) PlanKind.entries else listOf(PlanKind.Event, PlanKind.Trip)
    EventFieldGroup(label = stringResource(R.string.plan_type_label)) {
        androidx.compose.foundation.layout.FlowRow(
            horizontalArrangement = Arrangement.spacedBy(dimens.space8),
            verticalArrangement = Arrangement.spacedBy(dimens.space8),
        ) {
            kinds.forEach { kind ->
                val isSelected = kind == selected
                ProButton(
                    text = stringResource(kind.nameRes),
                    onClick = {
                        when (kind) {
                            PlanKind.Event -> onEvent()
                            PlanKind.Trip -> onTrip()
                            PlanKind.Group -> onGroup?.invoke()
                        }
                    },
                    variant = if (isSelected) ProButtonVariant.Primary else ProButtonVariant.Secondary,
                    size = ProButtonSize.Md,
                    leading = {
                        ProIcon(
                            glyph = kind.glyph,
                            contentDescription = null,
                            tint =
                                if (isSelected) {
                                    ProExpenseTheme.colors.onPrimaryWarm
                                } else {
                                    ProExpenseTheme.colors.onSurface
                                },
                            size = dimens.iconInline,
                        )
                    },
                )
            }
        }
    }
}

/** The People list the group setup chooses friends from (S7); [options] is null while it loads. */
data class SetupFriends(
    val options: List<FriendOption>? = emptyList(),
    val recentKeys: Set<String> = emptySet(),
    val onNewFriend: (name: String, onSaved: (FriendOption) -> Unit) -> Unit = { _, _ -> },
    val initialQuery: String = "",
)

/** REQ-PLN-4 S1, S2 — a plan is set up on its own screen: the chosen type's fields, the action pinned at the bottom. */
@Composable
fun PlanSetupScreen(
    form: EventCreateFormState,
    dirty: Boolean,
    onBack: () -> Unit,
    onNameChange: (String) -> Unit,
    onBudgetChange: (String) -> Unit,
    onPickDates: () -> Unit,
    onSave: () -> Unit,
    modifier: Modifier = Modifier,
    onTypeChange: (isTrip: Boolean, isGroup: Boolean) -> Unit = { _, _ -> },
    onPickCurrency: () -> Unit = {},
    onFriendsChange: (List<GroupFriendOption>) -> Unit = {},
    onFundChange: (key: String, raw: String) -> Unit = { _, _ -> },
    onItemsChange: (List<DraftPlanItem>) -> Unit = {},
    itemCategories: ItemCategories = ItemCategories(),
    friends: SetupFriends = SetupFriends(),
    youLabel: String = stringResource(R.string.group_you_label),
    startDiscardOpen: Boolean = false,
    startNewFriendName: String? = null,
    focusBudget: Boolean = false,
    onClearDates: () -> Unit = {},
    onShowArchived: () -> Unit = {},
    onDescriptionChange: (String) -> Unit = {},
) {
    val colors = ProExpenseTheme.colors
    val dimens = ProExpenseTheme.dimensions
    var showDiscard by rememberSaveable { mutableStateOf(startDiscardOpen) }
    val leave = { if (dirty) showDiscard = true else onBack() }
    // S6: New friend asks for the name in a sheet; null = closed. The section's pick-up callback is kept while it is open.
    var newFriendName by rememberSaveable { mutableStateOf(startNewFriendName) }
    var onFriendAdded by remember { mutableStateOf<((FriendOption) -> Unit)?>(null) }
    // REQ-PLN-1 E1: the item sheet for the Must-have / Nice-to-have items listed while setting an event up.
    var itemForm by remember { mutableStateOf<EventItemFormState?>(null) }
    val sheetFriends =
        friends.copy(
            onNewFriend = { prefill, onAdded ->
                newFriendName = prefill
                onFriendAdded = onAdded
            },
        )

    Box(modifier = modifier.fillMaxSize().background(colors.paper)) {
        // imePadding keeps the pinned button above the keyboard; the fields above it scroll in what is left.
        Column(
            Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .navigationBarsPadding()
                .imePadding(),
        ) {
            ProFlatHeader(
                title = "",
                onBack = leave,
                backContentDescription = stringResource(R.string.events_back),
                systemBack = !showDiscard && newFriendName == null,
            )
            Column(
                modifier =
                    Modifier
                        .weight(1f)
                        .fillMaxWidth()
                        .verticalScroll(rememberScrollState())
                        .padding(horizontal = dimens.screenPadding)
                        .padding(top = dimens.space8, bottom = dimens.space18),
                verticalArrangement = Arrangement.spacedBy(dimens.space16),
            ) {
                if (form.saveFailed) SetupBanner(stringResource(R.string.plan_save_failed))
                Text(
                    text = stringResource(form.titleRes()),
                    style = ProExpenseTheme.typography.heroGreeting,
                    color = colors.onSurface,
                )
                PlanSetupFields(
                    form = form,
                    focusBudget = focusBudget,
                    onClearDates = onClearDates,
                    onShowArchived = onShowArchived,
                    onNameChange = onNameChange,
                    onBudgetChange = onBudgetChange,
                    onPickDates = onPickDates,
                    onTypeChange = onTypeChange,
                    onPickCurrency = onPickCurrency,
                    onFriendsChange = onFriendsChange,
                    onFundChange = onFundChange,
                    onDescriptionChange = onDescriptionChange,
                    friends = sheetFriends,
                    youLabel = youLabel,
                    onAddItem = { mustHave ->
                        itemForm =
                            EventItemFormState(mustHave = mustHave, capReached = form.items.size >= MAX_SETUP_ITEMS)
                    },
                    onEditItem = { index ->
                        form.items.getOrNull(index)?.let {
                            itemForm =
                                EventItemFormState(
                                    itemId = index.toString(),
                                    title = it.title,
                                    costRaw = it.costRaw,
                                    mustHave = it.mustHave,
                                    categoryId = it.categoryId,
                                )
                        }
                    },
                )
            }
            ProButton(
                text = stringResource(form.ctaRes()),
                onClick = onSave,
                variant = ProButtonVariant.Primary,
                size = ProButtonSize.Lg,
                fillMaxWidth = true,
                enabled = form.canSave,
                modifier =
                    Modifier
                        .proToastFloor()
                        .padding(horizontal = dimens.screenPadding)
                        .padding(bottom = dimens.space18),
            )
        }
        ProBottomSheetHost(
            visible = itemForm != null,
            title = stringResource(if (itemForm?.itemId != null) R.string.plan_items_edit else R.string.plan_items_new),
            onClose = { itemForm = null },
        ) {
            val f0 = itemForm
            if (f0 != null) {
                EventItemSheetContent(
                    form = f0,
                    onTitleChange = { itemForm = f0.copy(title = it) },
                    onCostChange = { itemForm = f0.copy(costRaw = it) },
                    onPriorityChange = { itemForm = f0.copy(mustHave = it) },
                    categories = itemCategories,
                    onCategoryChange = { itemForm = f0.copy(categoryId = it) },
                    currencyCode = form.currencyCode,
                    onSave = {
                        val draft =
                            DraftPlanItem(
                                f0.title.trim(),
                                f0.costRaw,
                                f0.mustHave,
                                itemCategories.resolve(f0.categoryId),
                            )
                        val at = f0.itemId?.toIntOrNull()
                        onItemsChange(
                            if (at != null && at in form.items.indices) {
                                form.items.toMutableList().apply { this[at] = draft }
                            } else {
                                form.items + draft
                            },
                        )
                        itemForm = null
                    },
                    onDelete = {
                        f0.itemId?.toIntOrNull()?.let { at ->
                            onItemsChange(form.items.filterIndexed { i, _ -> i != at })
                        }
                        itemForm = null
                    },
                )
            }
        }
        ProAlertDialog(
            visible = showDiscard,
            icon = ProIconGlyph.Trash,
            iconTint = colors.danger,
            iconBackground = colors.dangerTint,
            title = stringResource(R.string.plan_discard_title),
            body = PlainText(stringResource(R.string.plan_discard_body)),
            confirmLabel = stringResource(R.string.plan_discard_confirm),
            onConfirm = {
                showDiscard = false
                onBack()
            },
            dismissLabel = stringResource(R.string.plan_discard_keep),
            onDismiss = { showDiscard = false },
            confirmVariant = ProButtonVariant.Danger,
        )
        NewFriendNameSheet(
            visible = newFriendName != null,
            name = newFriendName.orEmpty(),
            friends = friends.options.orEmpty(),
            onNameChange = { newFriendName = it },
            onSave = { name, existing ->
                // After a rotation the section's callback is gone; choosing straight into the form does the same.
                val pick =
                    onFriendAdded ?: { f: FriendOption ->
                        if (form.friends.none { it.key == f.key }) {
                            onFriendsChange(
                                form.friends + GroupFriendOption(f.key, f.name),
                            )
                        }
                    }
                if (existing != null) pick(existing) else friends.onNewFriend(name, pick)
                newFriendName = null
                onFriendAdded = null
            },
            onClose = {
                newFriendName = null
                onFriendAdded = null
            },
        )
    }
}

private fun EventCreateFormState.titleRes(): Int =
    when {
        isEdit && isGroup -> R.string.group_edit_title
        isEdit && isTrip -> R.string.trip_edit_title
        isEdit -> R.string.event_edit_title
        isGroup -> R.string.group_create_title
        isTrip -> R.string.trip_new_title
        else -> R.string.event_new_title
    }

private fun EventCreateFormState.ctaRes(): Int =
    when {
        isEdit -> R.string.plan_save_changes
        isGroup -> R.string.group_create_cta
        isTrip -> R.string.trip_create_cta
        else -> R.string.event_create_cta
    }

@Composable
private fun PlanSetupFields(
    form: EventCreateFormState,
    focusBudget: Boolean,
    onClearDates: () -> Unit,
    onShowArchived: () -> Unit,
    onNameChange: (String) -> Unit,
    onBudgetChange: (String) -> Unit,
    onPickDates: () -> Unit,
    onTypeChange: (isTrip: Boolean, isGroup: Boolean) -> Unit,
    onPickCurrency: () -> Unit,
    onFriendsChange: (List<GroupFriendOption>) -> Unit,
    onFundChange: (key: String, raw: String) -> Unit,
    onDescriptionChange: (String) -> Unit,
    friends: SetupFriends,
    youLabel: String,
    onAddItem: (mustHave: Boolean) -> Unit,
    onEditItem: (index: Int) -> Unit,
) {
    val colors = ProExpenseTheme.colors
    val dimens = ProExpenseTheme.dimensions
    val typography = ProExpenseTheme.typography
    // Raise limit opens on the limit; every other way in opens on the name.
    val autoFocus = rememberAutoFocusRequester()
    val otherFocus = remember { FocusRequester() }
    val nameFocusRequester = if (focusBudget) otherFocus else autoFocus
    val budgetFocusRequester = if (focusBudget) autoFocus else otherFocus
    val symbol = CurrencyCatalog.symbolFor(form.currencyCode)

    if (form.canChooseType) {
        PlanKindChooser(
            isTrip = form.isTrip,
            isGroup = form.isGroup,
            onEvent = { onTypeChange(false, false) },
            onTrip = { onTypeChange(true, false) },
            onGroup = { onTypeChange(false, true) },
        )
    }
    EventFieldGroup(
        label =
            stringResource(
                when {
                    form.isGroup -> R.string.group_name_label
                    form.isTrip -> R.string.trip_name_label
                    else -> R.string.event_name_label
                },
            ),
    ) {
        EventNameField(
            value = form.name,
            counter = stringResource(R.string.event_name_counter, form.name.length, EVENT_NAME_MAX),
            isError = form.isDuplicateName || form.isArchivedName,
            onValueChange = { onNameChange(it.take(EVENT_NAME_MAX)) },
            focusRequester = nameFocusRequester,
            placeholder =
                stringResource(
                    if (form.isTrip || form.isGroup) {
                        R.string.event_name_placeholder
                    } else {
                        R.string.plan_name_placeholder_event
                    },
                ),
        )
        when {
            form.isArchivedName ->
                SetupBanner(
                    message = stringResource(R.string.plan_name_archived),
                    action = stringResource(R.string.plan_name_show_it),
                    onAction = onShowArchived,
                )
            form.isDuplicateName -> EventFieldError(message = stringResource(R.string.event_name_duplicate))
        }
    }
    EventFieldGroup(label = stringResource(R.string.event_dates_label)) {
        SetupDatesField(form = form, onPick = onPickDates, onClear = onClearDates)
    }
    EventFieldGroup(
        label =
            stringResource(
                when {
                    form.isGroup -> R.string.group_budget_label
                    form.isTrip -> R.string.trip_budget_optional
                    else -> R.string.event_total_budget_label
                },
            ),
    ) {
        val showError = form.showBudgetError && !form.budgetIsValid
        EventBudgetField(
            symbol = symbol,
            code = form.currencyCode,
            rawValue = form.budgetRaw,
            isError = showError,
            onValueChange = onBudgetChange,
            modifier = Modifier.focusRequester(budgetFocusRequester),
        )
        if (showError) EventFieldError(message = stringResource(R.string.event_budget_positive_error))
    }
    val currencyLabel = stringResource(if (form.isTrip) R.string.trip_currency_label else R.string.plan_currency_label)
    EventFieldGroup(label = currencyLabel) {
        val currencyName = CurrencyCatalog.ALL.firstOrNull { it.code == form.currencyCode }?.name
        PlanPickerField(
            title = listOfNotNull(form.currencyCode, currencyName).joinToString(" · "),
            caption = stringResource(R.string.plan_currency_locked).takeIf { form.currencyLocked },
            onClick = onPickCurrency,
            enabled = !form.currencyLocked,
        )
    }
    if (!form.isGroup && !form.isTrip && !form.isEdit) {
        SetupItemsSection(items = form.items, symbol = symbol, onAdd = onAddItem, onEdit = onEditItem)
    }
    if (form.isGroup) {
        EventFieldGroup(label = stringResource(R.string.group_friends_label)) {
            FriendsInlineSection(
                friends = friends.options,
                chosen = form.friends.map { FriendOption(it.key, it.name) },
                youLabel = youLabel,
                recentKeys = friends.recentKeys,
                lockedKeys = form.lockedFriendKeys,
                onChange = { list -> onFriendsChange(list.map { GroupFriendOption(it.key, it.name) }) },
                onNewFriend = friends.onNewFriend,
                initialQuery = friends.initialQuery,
            )
        }
        if (!form.isEdit && form.friends.isNotEmpty()) {
            EventFieldGroup(label = stringResource(R.string.group_fund_start_label)) {
                FundRow(
                    stringResource(R.string.group_holds_fund, youLabel),
                    form.fundRaws[ME_FORM_KEY].orEmpty(),
                    symbol,
                ) {
                    onFundChange(ME_FORM_KEY, it)
                }
                form.friends.forEach { f ->
                    FundRow(f.name, form.fundRaws[f.key].orEmpty(), symbol) { onFundChange(f.key, it) }
                }
                Text(
                    text =
                        stringResource(
                            R.string.group_fund_total_note,
                            AmountInput.formatMoney(form.fundTotalCents, symbol),
                        ),
                    style = typography.caption,
                    color = colors.onSurfaceMuted,
                )
            }
        }
    }
    EventFieldGroup(label = stringResource(R.string.plan_description_label)) {
        ProMultilineField(
            value = form.description,
            onValueChange = onDescriptionChange,
            placeholder = stringResource(R.string.plan_description_placeholder),
            counter = stringResource(R.string.event_name_counter, form.description.length, Plan.MAX_DESCRIPTION_LENGTH),
            maxLength = Plan.MAX_DESCRIPTION_LENGTH,
        )
    }
}

@Composable
private fun FundRow(
    name: String,
    raw: String,
    symbol: String,
    onChange: (String) -> Unit,
) {
    val colors = ProExpenseTheme.colors
    val dimens = ProExpenseTheme.dimensions
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(dimens.space12)) {
        ProAvatar(initial = name.take(1).uppercase())
        Text(
            text = name,
            style = ProExpenseTheme.typography.bodyMedium,
            color = colors.onSurface,
            modifier = Modifier.weight(1f),
        )
        Box(Modifier.weight(1f)) {
            EventBudgetField(raw, isError = false, onValueChange = onChange, symbol = symbol, code = "")
        }
    }
}

/** A bordered row that opens a picker; the name field's border, shape and padding with an avatar and a chevron. */
@Composable
internal fun PlanPickerField(
    title: String,
    caption: String?,
    onClick: () -> Unit,
    enabled: Boolean = true,
) {
    val colors = ProExpenseTheme.colors
    val dimens = ProExpenseTheme.dimensions
    val typography = ProExpenseTheme.typography
    val shape = ProExpenseTheme.shapes.searchField
    Row(
        modifier =
            Modifier
                .fillMaxWidth()
                .clip(shape)
                .border(BorderStroke(1.dp, colors.lineStrong), shape)
                .background(colors.surface)
                .heightIn(min = dimens.touchTargetMin)
                .proClickable(onClick = onClick, shape = shape, enabled = enabled)
                .proOptionRowPadding(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(dimens.space12),
    ) {
        Column(Modifier.weight(1f)) {
            Text(text = title, style = typography.bodySemiBold, color = colors.onSurface)
            caption?.let { Text(text = it, style = typography.caption, color = colors.onSurfaceMuted) }
        }
        if (enabled) {
            ProIcon(
                glyph = ProIconGlyph.ChevronRight,
                contentDescription = null,
                tint = colors.muted,
                size = dimens.iconInline,
            )
        }
    }
}

const val ME_FORM_KEY = "me"

@Composable
fun EventFieldGroup(
    label: String,
    content: @Composable () -> Unit,
) {
    val colors = ProExpenseTheme.colors
    val dimens = ProExpenseTheme.dimensions
    val typography = ProExpenseTheme.typography

    Column(verticalArrangement = Arrangement.spacedBy(dimens.space8)) {
        Text(text = label, style = typography.bodyMedium, color = colors.onSurface)
        content()
    }
}

@Composable
internal fun EventFieldError(message: String) {
    val colors = ProExpenseTheme.colors
    val dimens = ProExpenseTheme.dimensions
    val typography = ProExpenseTheme.typography

    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(dimens.space6),
    ) {
        ProIcon(
            glyph = ProIconGlyph.Close,
            contentDescription = null,
            tint = colors.danger,
            size = dimens.iconClear,
        )
        Text(text = message, style = typography.caption, color = colors.danger)
    }
}

@Composable
internal fun EventNameField(
    value: String,
    counter: String,
    isError: Boolean,
    onValueChange: (String) -> Unit,
    focusRequester: FocusRequester,
    placeholder: String = stringResource(R.string.event_name_placeholder),
    onDone: (() -> Unit)? = null,
) {
    val focusManager = LocalFocusManager.current
    val colors = ProExpenseTheme.colors
    val dimens = ProExpenseTheme.dimensions
    val typography = ProExpenseTheme.typography
    val shape = ProExpenseTheme.shapes.searchField
    val borderColor = if (isError) colors.danger else colors.lineStrong
    var field by rememberEndCursorValue(value)

    BasicTextField(
        value = field,
        onValueChange = {
            field = it
            onValueChange(it.text)
        },
        modifier =
            Modifier
                .fillMaxWidth()
                .focusRequester(focusRequester),
        textStyle = typography.body.copy(color = colors.onSurface),
        cursorBrush = SolidColor(colors.primary),
        maxLines = 2,
        // The keyboard's action key does the next step: hides the keyboard by default, or [onDone] (e.g. save).
        keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Words, imeAction = ImeAction.Done),
        keyboardActions = KeyboardActions(onDone = { onDone?.invoke() ?: focusManager.clearFocus() }),
        decorationBox = { inner ->
            // The box is drawn inside the field, so a tap anywhere in it starts typing.
            Row(
                modifier =
                    Modifier
                        .clip(shape)
                        .border(BorderStroke(1.dp, borderColor), shape)
                        .background(colors.surface)
                        .heightIn(min = dimens.touchTargetMin)
                        .proOptionRowPadding(),
                verticalAlignment = Alignment.Top,
            ) {
                Box(modifier = Modifier.weight(1f)) {
                    if (value.isEmpty()) {
                        Text(
                            text = placeholder,
                            style = typography.body,
                            color = colors.muted,
                        )
                    }
                    inner()
                }
                Text(
                    text = counter,
                    style = typography.caption,
                    color = colors.onSurfaceMuted,
                    modifier = Modifier.padding(start = dimens.space8),
                )
            }
        },
    )
}

@Composable
private fun SetupDatesField(
    form: EventCreateFormState,
    onPick: () -> Unit,
    onClear: () -> Unit,
) {
    val colors = ProExpenseTheme.colors
    val dimens = ProExpenseTheme.dimensions
    val typography = ProExpenseTheme.typography
    val shape = ProExpenseTheme.shapes.searchField
    Row(
        modifier =
            Modifier
                .fillMaxWidth()
                .clip(shape)
                .border(BorderStroke(1.dp, colors.lineStrong), shape)
                .background(colors.surface)
                .heightIn(min = dimens.touchTargetMin)
                .proClickable(onClick = onPick, shape = shape)
                .proOptionRowPadding(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(dimens.space8),
    ) {
        ProIcon(ProIconGlyph.Calendar, contentDescription = null, tint = colors.primaryText, size = dimens.iconInline)
        Text(
            text =
                when {
                    !form.hasDates -> stringResource(R.string.plan_add_dates)
                    form.startLabel == form.endLabel -> form.startLabel
                    else -> "${form.startLabel} – ${form.endLabel}"
                },
            style = typography.bodySemiBold,
            color = colors.primaryText,
            modifier = Modifier.weight(1f),
        )
        if (form.hasDates) {
            ProTextAction(
                text = stringResource(R.string.plan_clear_dates),
                onClick = onClear,
                style = typography.bodyMedium,
                color = colors.primaryText,
            )
        }
    }
}

/** A problem the whole form has to be read with: a failed save, or a name an archived plan holds. */
@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun SetupBanner(
    message: String,
    action: String? = null,
    onAction: () -> Unit = {},
) {
    val colors = ProExpenseTheme.colors
    val dimens = ProExpenseTheme.dimensions
    FlowRow(
        modifier =
            Modifier
                .fillMaxWidth()
                .clip(ProExpenseTheme.shapes.tile)
                .background(colors.dangerTint)
                .padding(horizontal = dimens.space12, vertical = dimens.space10),
        horizontalArrangement = Arrangement.SpaceBetween,
        itemVerticalAlignment = Alignment.CenterVertically,
    ) {
        Text(text = message, style = ProExpenseTheme.typography.body, color = colors.danger)
        action?.let {
            ProTextAction(
                text = it,
                onClick = onAction,
                style = ProExpenseTheme.typography.bodySemiBold,
                color = colors.danger,
            )
        }
    }
}

@Composable
internal fun EventBudgetField(
    rawValue: String,
    isError: Boolean,
    onValueChange: (String) -> Unit,
    symbol: String = "$",
    code: String = "USD",
    modifier: Modifier = Modifier,
    readOnly: Boolean = false,
) {
    val colors = ProExpenseTheme.colors
    val dimens = ProExpenseTheme.dimensions
    val typography = ProExpenseTheme.typography
    val shape = ProExpenseTheme.shapes.searchField
    val borderColor = if (isError) colors.danger else colors.lineStrong

    var field by rememberEndCursorValue(rawValue)

    BasicTextField(
        value = field,
        onValueChange = { input ->
            if (AMOUNT_TEXT.matches(input.text)) {
                field = input
                onValueChange(input.text)
            }
        },
        modifier = modifier.fillMaxWidth(),
        readOnly = readOnly,
        textStyle = typography.detailsAmount.copy(color = colors.onSurface),
        cursorBrush = SolidColor(colors.primary),
        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
        visualTransformation = remember(symbol) { CurrencyVisualTransformation(symbol) },
        singleLine = true,
        decorationBox = { inner ->
            Row(
                modifier =
                    Modifier
                        .clip(shape)
                        .border(BorderStroke(1.dp, borderColor), shape)
                        .background(colors.surface)
                        .heightIn(min = dimens.touchTargetMin)
                        .proOptionRowPadding(),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Box(modifier = Modifier.weight(1f)) {
                    if (rawValue.isEmpty()) {
                        Text(
                            text = symbol + "0",
                            style = typography.detailsAmount,
                            color = colors.muted,
                        )
                    }
                    inner()
                }
                Text(
                    text = code,
                    style = typography.caption,
                    color = colors.onSurfaceMuted,
                )
            }
        },
    )
}

/** Renders raw budget digits as a grouped "$" amount; cursor is kept at the field end. */
private class CurrencyVisualTransformation(
    private val symbol: String,
) : VisualTransformation {
    override fun filter(text: AnnotatedString): TransformedText {
        val digits = text.text
        val grouped = if (digits.isEmpty()) "" else AmountInput.formatDisplay(digits)
        val display = symbol + grouped
        val mapping =
            object : OffsetMapping {
                override fun originalToTransformed(offset: Int): Int =
                    if (offset <=
                        0
                    ) {
                        symbol.length
                    } else {
                        display.length
                    }

                override fun transformedToOriginal(offset: Int): Int = if (offset <= symbol.length) 0 else digits.length
            }
        return TransformedText(AnnotatedString(display), mapping)
    }
}

private val previewSetupDates = EventCreateFormState(startLabel = "Jun 06", endLabel = "Jun 08")

@Preview(
    name = "Plan setup — new event",
    widthDp = ProArtboard.PIXEL_9_PRO_WIDTH_DP,
    heightDp = ProArtboard.PIXEL_9_PRO_HEIGHT_DP,
    showBackground = true,
)
@Composable
private fun PlanSetupEventPreview() {
    ProExpenseTheme {
        PlanSetupScreen(
            form =
                previewSetupDates.copy(
                    name = "Su & Min wedding",
                    budgetRaw = "8000",
                    canChooseType = true,
                    description = PREVIEW_ABOUT,
                ),
            dirty = true,
            onBack = {},
            onNameChange = {},
            onBudgetChange = {},
            onPickDates = {},
            onSave = {},
        )
    }
}

@Preview(
    name = "Plan setup — new trip",
    widthDp = ProArtboard.PIXEL_9_PRO_WIDTH_DP,
    heightDp = ProArtboard.PIXEL_9_PRO_HEIGHT_DP,
    showBackground = true,
)
@Composable
private fun PlanSetupTripPreview() {
    ProExpenseTheme {
        PlanSetupScreen(
            form =
                previewSetupDates.copy(
                    name = "Bali",
                    budgetRaw = "60000",
                    isTrip = true,
                    currencyCode = "THB",
                    canChooseType = true,
                ),
            dirty = true,
            onBack = {},
            onNameChange = {},
            onBudgetChange = {},
            onPickDates = {},
            onSave = {},
        )
    }
}

@Preview(
    name = "Plan setup — new group cost",
    widthDp = ProArtboard.PIXEL_9_PRO_WIDTH_DP,
    heightDp = ProArtboard.PIXEL_9_PRO_HEIGHT_DP,
    showBackground = true,
)
@Composable
private fun PlanSetupGroupPreview() {
    ProExpenseTheme {
        PlanSetupScreen(
            form = previewGroupSetupForm,
            dirty = true,
            onBack = {},
            onNameChange = {},
            onBudgetChange = {},
            onPickDates = {},
            onSave = {},
            friends = SetupFriends(options = previewFriendOptions, recentKeys = setOf("f3")),
        )
    }
}

@Preview(
    name = "Plan setup — discard",
    widthDp = ProArtboard.PIXEL_9_PRO_WIDTH_DP,
    heightDp = ProArtboard.PIXEL_9_PRO_HEIGHT_DP,
    showBackground = true,
)
@Composable
private fun PlanSetupDiscardPreview() {
    ProExpenseTheme {
        PlanSetupScreen(
            form = previewSetupDates.copy(name = "Bali", isTrip = true),
            dirty = true,
            onBack = {},
            onNameChange = {},
            onBudgetChange = {},
            onPickDates = {},
            onSave = {},
            startDiscardOpen = true,
        )
    }
}

@Preview(
    name = "Plan setup — New friend sheet",
    widthDp = ProArtboard.PIXEL_9_PRO_WIDTH_DP,
    heightDp = ProArtboard.PIXEL_9_PRO_HEIGHT_DP,
    showBackground = true,
)
@Composable
private fun PlanSetupNewFriendPreview() {
    ProExpenseTheme {
        PlanSetupScreen(
            form = previewGroupSetupForm,
            dirty = true,
            onBack = {},
            onNameChange = {},
            onBudgetChange = {},
            onPickDates = {},
            onSave = {},
            friends = SetupFriends(options = previewFriendOptions),
            startNewFriendName = "Aye Aye",
        )
    }
}

@Preview(
    name = "Plan setup — edit group, currency locked",
    widthDp = ProArtboard.PIXEL_9_PRO_WIDTH_DP,
    heightDp = ProArtboard.PIXEL_9_PRO_HEIGHT_DP,
    showBackground = true,
)
@Composable
private fun PlanSetupEditLockedPreview() {
    ProExpenseTheme {
        PlanSetupScreen(
            form = previewGroupSetupForm.copy(isEdit = true, canChooseType = false, currencyLocked = true),
            dirty = false,
            onBack = {},
            onNameChange = {},
            onBudgetChange = {},
            onPickDates = {},
            onSave = {},
        )
    }
}

val previewGroupSetupForm =
    EventCreateFormState(
        name = "Penang weekend",
        budgetRaw = "2000",
        startLabel = "Jun 06",
        endLabel = "Jun 08",
        isGroup = true,
        canChooseType = true,
        friends = listOf(GroupFriendOption("f3", "Min"), GroupFriendOption("f5", "Su")),
        fundRaws = mapOf(ME_FORM_KEY to "100", "f3" to "100", "f5" to "100"),
    )

private const val SEP = "\u0000"

/** Keeps the setup form through rotation and process death (S1); labels are derived again on restore. */
val EventCreateFormSaver =
    androidx.compose.runtime.saveable.listSaver<EventCreateFormState, Any>(
        save = { f ->
            listOf(
                f.name,
                f.budgetRaw,
                f.startEpochMillis,
                f.endEpochMillis,
                f.isTrip,
                f.isGroup,
                f.canChooseType,
                f.currencyCode,
                f.isEdit,
                ArrayList(f.friends.map { it.key + SEP + it.name }),
                ArrayList(f.fundRaws.map { (k, v) -> k + SEP + v }),
                ArrayList(f.lockedFriendKeys.toList()),
                f.currencyLocked,
                f.hasDates,
                f.isDuplicateName,
                f.isArchivedName,
                f.saveFailed,
                ArrayList(
                    f.items.map {
                        listOf(it.title, it.costRaw, if (it.mustHave) "1" else "0", it.categoryId.orEmpty())
                            .joinToString(SEP)
                    },
                ),
                f.description,
            )
        },
        restore = { v ->
            fun strings(i: Int) = (v[i] as List<*>).map { it as String }
            val start = v[2] as Long
            val end = v[3] as Long
            EventCreateFormState(
                name = v[0] as String,
                budgetRaw = v[1] as String,
                startEpochMillis = start,
                endEpochMillis = end,
                startLabel = PlatformDateFormatter.shortDateLabel(start),
                endLabel = PlatformDateFormatter.shortDateLabel(end),
                isTrip = v[4] as Boolean,
                isGroup = v[5] as Boolean,
                canChooseType = v[6] as Boolean,
                currencyCode = v[7] as String,
                isEdit = v[8] as Boolean,
                friends =
                    strings(9).map {
                        it.split(SEP, limit = 2).let { p ->
                            GroupFriendOption(p[0], p.getOrElse(1) { "" })
                        }
                    },
                fundRaws =
                    strings(10).associate { it.split(SEP, limit = 2).let { p -> p[0] to p.getOrElse(1) { "" } } },
                lockedFriendKeys = strings(11).toSet(),
                currencyLocked = v[12] as Boolean,
                hasDates = v[13] as Boolean,
                isDuplicateName = v[14] as Boolean,
                isArchivedName = v[15] as Boolean,
                saveFailed = v[16] as Boolean,
                items =
                    strings(17).map {
                        it.split(SEP, limit = 4).let { p ->
                            DraftPlanItem(
                                title = p[0],
                                costRaw = p.getOrElse(1) { "" },
                                mustHave = p.getOrElse(2) { "1" } == "1",
                                categoryId = p.getOrNull(3)?.ifEmpty { null },
                            )
                        }
                    },
                description = v[18] as String,
            )
        },
    )

private const val MAX_SETUP_ITEMS = 50
private val AMOUNT_TEXT = Regex("""\d{0,9}(\.\d{0,2})?""")
