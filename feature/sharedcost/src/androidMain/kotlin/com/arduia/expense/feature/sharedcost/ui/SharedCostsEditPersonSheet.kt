package com.arduia.expense.feature.sharedcost.ui

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.relocation.BringIntoViewRequester
import androidx.compose.foundation.relocation.bringIntoViewRequester
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextRange
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.input.TextFieldValue
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.arduia.expense.domain.PersonKey
import com.arduia.expense.feature.sharedcost.R
import com.arduia.expense.feature.sharedcost.SharedSplitMode
import com.arduia.expense.feature.sharedcost.ui.components.SharedCostPersonBadge
import com.arduia.expense.feature.sharedcost.ui.preview.SharedCostParticipantUi
import com.arduia.expense.feature.sharedcost.ui.preview.previewSplitFriends
import com.arduia.expense.feature.sharedcost.ui.preview.previewSplitPeople
import com.arduia.expense.ui.design.AmountInput
import com.arduia.expense.ui.design.DigitKeypadGrid
import com.arduia.expense.ui.design.FriendOption
import com.arduia.expense.ui.design.ProButton
import com.arduia.expense.ui.design.ProButtonRow
import com.arduia.expense.ui.design.ProButtonSize
import com.arduia.expense.ui.design.ProButtonVariant
import com.arduia.expense.ui.design.ProFriendAvatarRow
import com.arduia.expense.ui.design.proRippleClickable
import com.arduia.expense.ui.design.sameNameHint
import com.arduia.expense.ui.theme.ProArtboard
import com.arduia.expense.ui.theme.ProExpenseTheme

/** Starting scale for the name-text bounce-in on person switch — small enough to read as a
 *  deliberate "pop", not a jarring jump. */
private const val NAME_BOUNCE_START_SCALE = 0.82f

/** Left-edge, vertically-centered pivot — the bounce grows rightward from the text's fixed
 *  start instead of expanding symmetrically from the center. */
private val NAME_BOUNCE_ORIGIN = TransformOrigin(pivotFractionX = 0f, pivotFractionY = 0.5f)

private val RosterRowHeight = 44.dp
private val FieldHeight = 56.dp

/**
 * Everyone in the split, at the top of the Edit person sheet, for context and a quick jump. The person
 * being edited is tinted and kept in view.
 */
@Composable
fun SharedCostPeopleRoster(
    people: List<SharedCostParticipantUi>,
    activeIndex: Int,
    onPick: (Int) -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = ProExpenseTheme.colors
    val dimens = ProExpenseTheme.dimensions

    Column(
        modifier =
            modifier
                .fillMaxWidth()
                .clip(ProExpenseTheme.shapes.card)
                .border(BorderStroke(1.dp, colors.lineStrong), ProExpenseTheme.shapes.card)
                .padding(dimens.space6),
    ) {
        people.forEachIndexed { index, person ->
            RosterRow(index = index, person = person, active = index == activeIndex, onClick = { onPick(index) })
        }
    }
}

@Composable
private fun RosterRow(
    index: Int,
    person: SharedCostParticipantUi,
    active: Boolean,
    onClick: () -> Unit,
) {
    val colors = ProExpenseTheme.colors
    val dimens = ProExpenseTheme.dimensions
    val typography = ProExpenseTheme.typography
    val intoView = remember { BringIntoViewRequester() }
    LaunchedEffect(active) { if (active) intoView.bringIntoView() }
    Row(
        modifier =
            Modifier
                .fillMaxWidth()
                .bringIntoViewRequester(intoView)
                .clip(ProExpenseTheme.shapes.keypadKey)
                .background(if (active) colors.primaryTint else Color.Transparent)
                .proRippleClickable(onClick = onClick)
                .semantics { selected = active }
                .heightIn(min = RosterRowHeight)
                .padding(horizontal = dimens.space10),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(dimens.space8),
    ) {
        SharedCostPersonBadge(number = index + 1, person = person, size = dimens.space26, active = active)
        Text(
            text = person.name,
            style = if (active) typography.rowLabel else typography.rowLabel.copy(fontWeight = FontWeight.Medium),
            color = if (person.named || active) colors.onSurface else colors.onSurfaceMuted,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.weight(1f),
        )
        Text(
            text = person.shareLabel,
            style = typography.rowLabel.copy(fontWeight = FontWeight.Normal),
            color = colors.onSurface,
            maxLines = 1,
        )
    }
}

/**
 * Name and amount of one person. The amount can be typed only in a custom split. [friendOffers] gives the
 * friends to show for a typed text, and everyone who can still be added for an empty one.
 */
@Composable
fun SharedCostsEditPersonSheetContent(
    people: List<SharedCostParticipantUi>,
    activeIndex: Int,
    mode: SharedSplitMode,
    activeAmountRaw: String,
    equalShareLabel: String,
    onPickPerson: (Int) -> Unit,
    onNameChange: (String) -> Unit,
    // `freshEntry` is true for the first key after the amount is tapped: it replaces the amount.
    onAmountKey: (key: String, freshEntry: Boolean) -> Unit,
    onAmountBackspace: (freshEntry: Boolean) -> Unit,
    onDone: () -> Unit,
    onNext: () -> Unit,
    modifier: Modifier = Modifier,
    homeCurrencySymbol: String = "$",
    friendOffers: (typed: String) -> List<FriendOption> = { emptyList() },
    onPickFriend: (FriendOption) -> Unit = { onNameChange(it.name) },
    isNameTaken: (typed: String) -> Boolean = { false },
) {
    val dimens = ProExpenseTheme.dimensions
    val focusManager = LocalFocusManager.current
    val keyboardController = LocalSoftwareKeyboardController.current
    val person = people.getOrNull(activeIndex)
    val nameFocus = remember(activeIndex) { FocusRequester() }
    var showAmountKeypad by remember(activeIndex) { mutableStateOf(false) }
    var amountFreshEntry by remember(activeIndex) { mutableStateOf(true) }
    var nameTyped by remember(activeIndex) { mutableStateOf(false) }
    var nameFocused by remember(activeIndex) { mutableStateOf(false) }
    var name by remember(activeIndex) {
        mutableStateOf(person?.name.orEmpty().let { TextFieldValue(it, TextRange(it.length)) })
    }
    // What a name that is taken falls back to, so closing the sheet keeps it (REQ-SHC-3 R6).
    val nameBefore = remember(activeIndex) { person?.name.orEmpty() }
    val taken = nameTyped && isNameTaken(name.text)
    val shown = if (taken) people.withNameAt(activeIndex, name.text) else people
    // The first person is always the user, never a friend.
    val typedName =
        when {
            nameTyped -> name.text
            person?.isOpen == true -> person.name
            else -> ""
        }
    val offers = if (activeIndex == 0 || showAmountKeypad) emptyList() else friendOffers(typedName)

    // Selected once typing can start, so the first letter replaces "Person 3".
    LaunchedEffect(nameFocused) {
        if (nameFocused && !nameTyped) name = name.copy(selection = TextRange(0, name.text.length))
    }

    // Friends to tap come before typing, so the keyboard stays closed while there are any.
    LaunchedEffect(activeIndex) {
        if (offers.isEmpty() && activeIndex > 0) {
            nameFocus.requestFocus()
            keyboardController?.show()
        } else {
            focusManager.clearFocus()
        }
    }

    Column(modifier = modifier.fillMaxWidth().fillMaxHeight()) {
        // The editor below takes the height it needs first and scrolls when even that is short.
        Column(Modifier.weight(1f)) {
            Column(Modifier.weight(1f).verticalScroll(rememberScrollState())) {
                SharedCostPeopleRoster(
                    people = shown,
                    activeIndex = activeIndex,
                    onPick = onPickPerson,
                )
            }
            Column(Modifier.verticalScroll(rememberScrollState()).padding(top = dimens.space14)) {
                if (offers.isNotEmpty()) {
                    val sameName = person?.takeIf { it.isOpen }?.let { sameNameHint(it.name, offers.size) }
                    FriendsToPick(offers, sameName) { friend ->
                        name = TextFieldValue(friend.name, TextRange(friend.name.length))
                        nameTyped = false
                        onPickFriend(friend)
                        focusManager.clearFocus()
                    }
                }
                PersonFields(
                    number = activeIndex + 1,
                    person = shown.getOrNull(activeIndex),
                    name = name,
                    onNameChange = {
                        if (it.text != name.text) {
                            nameTyped = true
                            onNameChange(if (isNameTaken(it.text)) nameBefore else it.text)
                        }
                        name = it
                    },
                    nameFocus = nameFocus,
                    onNameFocused = {
                        showAmountKeypad = false
                        nameFocused = true
                    },
                    amount =
                        if (mode == SharedSplitMode.Custom) {
                            homeCurrencySymbol + AmountInput.formatDisplay(activeAmountRaw.ifEmpty { "0" })
                        } else {
                            equalShareLabel
                        },
                    amountActive = showAmountKeypad,
                    onAmountClick =
                        if (mode == SharedSplitMode.Custom) {
                            {
                                showAmountKeypad = true
                                focusManager.clearFocus()
                            }
                        } else {
                            null
                        },
                    caption =
                        when {
                            taken -> stringResource(R.string.shared_name_taken, name.text.trim())
                            nameTyped && person?.isFriend == true ->
                                stringResource(R.string.shared_name_is_friend, person.name)
                            mode == SharedSplitMode.Custom ->
                                stringResource(R.string.shared_equal_share_would_be, equalShareLabel)
                            else -> stringResource(R.string.shared_switch_to_custom_hint)
                        },
                    hasError = taken,
                )
                if (showAmountKeypad) {
                    DigitKeypadGrid(
                        onKey = { key ->
                            onAmountKey(key, amountFreshEntry)
                            amountFreshEntry = false
                        },
                        onBackspace = {
                            onAmountBackspace(amountFreshEntry)
                            amountFreshEntry = false
                        },
                        modifier = Modifier.padding(top = dimens.space16),
                    )
                }
            }
        }
        EditPersonButtons(
            isLast = activeIndex >= people.lastIndex,
            enabled = !taken,
            onDone = onDone,
            onNext = onNext,
        )
    }
}

// A name that is taken is nobody yet: the place keeps its number until the two can be told apart.
private fun List<SharedCostParticipantUi>.withNameAt(
    index: Int,
    name: String,
) = mapIndexed { i, person -> if (i == index) person.copy(name = name, named = false, friend = null) else person }

@Composable
private fun FriendsToPick(
    friends: List<FriendOption>,
    sameName: String?,
    onPick: (FriendOption) -> Unit,
) {
    val dimens = ProExpenseTheme.dimensions
    Column(
        modifier = Modifier.padding(bottom = dimens.space14),
        verticalArrangement = Arrangement.spacedBy(dimens.space8),
    ) {
        Text(
            text = stringResource(R.string.shared_friends_label),
            style = ProExpenseTheme.typography.eyebrow,
            color = ProExpenseTheme.colors.onSurfaceMuted,
        )
        if (sameName != null) {
            Text(
                text = sameName,
                style = ProExpenseTheme.typography.caption,
                color = ProExpenseTheme.colors.onSurfaceMuted,
                modifier = Modifier.semantics { liveRegion = LiveRegionMode.Polite }.testTag("same-name"),
            )
        }
        ProFriendAvatarRow(friends = friends, onPick = onPick, edgeInset = dimens.screenPadding)
    }
}

@Composable
private fun EditPersonButtons(
    isLast: Boolean,
    enabled: Boolean,
    onDone: () -> Unit,
    onNext: () -> Unit,
) {
    ProButtonRow(modifier = Modifier.fillMaxWidth().padding(top = ProExpenseTheme.dimensions.space16)) {
        ProButton(
            text = stringResource(R.string.shared_done),
            onClick = onDone,
            enabled = enabled,
            variant = if (isLast) ProButtonVariant.Primary else ProButtonVariant.Secondary,
            size = ProButtonSize.Lg,
            fillMaxWidth = true,
        )
        if (!isLast) {
            ProButton(
                text = stringResource(R.string.shared_next),
                onClick = onNext,
                enabled = enabled,
                size = ProButtonSize.Lg,
                fillMaxWidth = true,
            )
        }
    }
}

@Composable
private fun PersonFields(
    number: Int,
    person: SharedCostParticipantUi?,
    name: TextFieldValue,
    onNameChange: (TextFieldValue) -> Unit,
    nameFocus: FocusRequester,
    onNameFocused: () -> Unit,
    amount: String,
    amountActive: Boolean,
    onAmountClick: (() -> Unit)?,
    caption: String,
    hasError: Boolean = false,
) {
    val colors = ProExpenseTheme.colors
    val dimens = ProExpenseTheme.dimensions
    val typography = ProExpenseTheme.typography
    var nameHasFocus by remember { mutableStateOf(false) }
    val active = nameHasFocus || amountActive
    val shape = ProExpenseTheme.shapes.tile

    Column(verticalArrangement = Arrangement.spacedBy(dimens.space8)) {
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            Text(
                text = stringResource(R.string.shared_field_name),
                style = typography.eyebrow,
                color = colors.onSurfaceMuted,
            )
            Text(
                text =
                    stringResource(
                        if (onAmountClick != null) R.string.shared_field_amount else R.string.shared_field_equal_share,
                    ),
                style = typography.eyebrow,
                color = colors.onSurfaceMuted,
            )
        }
        Row(
            modifier =
                Modifier
                    .fillMaxWidth()
                    .clip(shape)
                    .background(colors.surface)
                    .border(
                        BorderStroke(
                            if (active || hasError) 1.4.dp else 1.dp,
                            when {
                                hasError -> colors.danger
                                active -> colors.primary
                                else -> colors.line
                            },
                        ),
                        shape,
                    ),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            NameField(
                number = number,
                person = person,
                isPlaceholder = !hasError && person?.named == false && name.text == person.name,
                name = name,
                onNameChange = onNameChange,
                onFocusChange = {
                    nameHasFocus = it
                    if (it) onNameFocused()
                },
                modifier = Modifier.weight(1f).focusRequester(nameFocus),
            )
            AmountValue(amount, onAmountClick)
        }
        Text(
            text = caption,
            style = typography.caption,
            color = if (hasError) colors.danger else colors.onSurfaceMuted,
            modifier = Modifier.semantics { if (hasError) liveRegion = LiveRegionMode.Polite },
        )
    }
}

// The picture and padding are inside the field, so a tap anywhere left of the amount starts typing.
@Composable
private fun NameField(
    number: Int,
    person: SharedCostParticipantUi?,
    name: TextFieldValue,
    onNameChange: (TextFieldValue) -> Unit,
    onFocusChange: (Boolean) -> Unit,
    isPlaceholder: Boolean,
    modifier: Modifier = Modifier,
) {
    val colors = ProExpenseTheme.colors
    val dimens = ProExpenseTheme.dimensions
    val nameBounce = remember(number) { Animatable(NAME_BOUNCE_START_SCALE) }
    LaunchedEffect(number) {
        nameBounce.animateTo(
            targetValue = 1f,
            animationSpec = spring(dampingRatio = Spring.DampingRatioMediumBouncy, stiffness = Spring.StiffnessMedium),
        )
    }
    BasicTextField(
        // The first one is always the user, on every phone and in every language, so there is no name to type.
        enabled = number > 1,
        value = name,
        onValueChange = onNameChange,
        textStyle =
            ProExpenseTheme.typography.body.copy(
                color = if (isPlaceholder) colors.onSurfaceMuted else colors.onSurface,
            ),
        cursorBrush = SolidColor(colors.primary),
        singleLine = true,
        keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Words),
        modifier = modifier.onFocusChanged { onFocusChange(it.isFocused) },
        decorationBox = { inner ->
            Row(
                modifier = Modifier.heightIn(min = FieldHeight).padding(start = dimens.space14, end = dimens.space8),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(dimens.space10),
            ) {
                SharedCostPersonBadge(number = number, person = person)
                Box(
                    Modifier.weight(1f).graphicsLayer {
                        transformOrigin = NAME_BOUNCE_ORIGIN
                        scaleX = nameBounce.value
                        scaleY = nameBounce.value
                    },
                ) {
                    inner()
                }
            }
        },
    )
}

@Composable
private fun AmountValue(
    amount: String,
    onClick: (() -> Unit)?,
) {
    val dimens = ProExpenseTheme.dimensions
    val description = stringResource(R.string.shared_field_amount)
    Box(
        modifier =
            Modifier
                .then(
                    if (onClick != null) {
                        Modifier
                            .semantics { contentDescription = description }
                            .proRippleClickable(onClick = onClick, role = Role.Button)
                    } else {
                        Modifier
                    },
                ).heightIn(min = FieldHeight)
                .widthIn(min = dimens.touchTargetMin)
                .padding(start = dimens.space8, end = dimens.space14),
        contentAlignment = Alignment.CenterEnd,
    ) {
        Text(
            text = amount,
            style = ProExpenseTheme.typography.listAmount,
            color = if (onClick != null) ProExpenseTheme.colors.onSurface else ProExpenseTheme.colors.onSurfaceVariant,
            maxLines = 1,
        )
    }
}

@Composable
private fun EditPersonPreview(
    names: List<String>,
    activeIndex: Int,
    mode: SharedSplitMode = SharedSplitMode.Equal,
    offers: List<FriendOption> = previewSplitFriends.filter { it.name !in names },
    people: List<SharedCostParticipantUi> = previewSplitPeople(names, List(names.size) { "30" }),
) {
    ProExpenseTheme {
        SharedCostsEditPersonSheetContent(
            people = people,
            activeIndex = activeIndex,
            mode = mode,
            activeAmountRaw = "30",
            equalShareLabel = "$30",
            onPickPerson = {},
            onNameChange = {},
            onAmountKey = { _, _ -> },
            onAmountBackspace = {},
            onDone = {},
            onNext = {},
            friendOffers = { offers },
            modifier =
                Modifier
                    .background(ProExpenseTheme.colors.paper)
                    .padding(ProExpenseTheme.dimensions.screenPadding),
        )
    }
}

@Preview(name = "Edit person — nobody named yet", widthDp = ProArtboard.PIXEL_9_PRO_WIDTH_DP, heightDp = 760)
@Composable
private fun SharedCostsEditPersonFriendsPreview() = EditPersonPreview(listOf("You", "Ben", "Person 3", "Person 4"), 2)

@Preview(name = "Edit person — custom", widthDp = ProArtboard.PIXEL_9_PRO_WIDTH_DP, heightDp = 760)
@Composable
private fun SharedCostsEditPersonCustomPreview() {
    EditPersonPreview(listOf("You", "Ben", "Carlos", "Dee"), 1, SharedSplitMode.Custom)
}

@Preview(name = "Edit person — last person", widthDp = ProArtboard.PIXEL_9_PRO_WIDTH_DP, heightDp = 760)
@Composable
private fun SharedCostsEditPersonLastPreview() = EditPersonPreview(listOf("You", "Ben", "Carlos", "Dee"), 3)

@Preview(name = "Edit person — no friends", widthDp = ProArtboard.PIXEL_9_PRO_WIDTH_DP, heightDp = 760)
@Composable
private fun SharedCostsEditPersonNoFriendsPreview() {
    EditPersonPreview(listOf("You", "Person 2"), 1, offers = emptyList())
}

@Preview(name = "Edit person — two friends of this name", widthDp = ProArtboard.PIXEL_9_PRO_WIDTH_DP, heightDp = 760)
@Composable
private fun SharedCostsEditPersonSameNamePreview() {
    val offers =
        listOf(
            FriendOption("k1", "Ken", "K", 3, caption = "Connected Jan 5"),
            FriendOption("k2", "Ken", "K", caption = "Connected Jan 9"),
        )
    val people =
        listOf(
            SharedCostParticipantUi("You", "$30"),
            SharedCostParticipantUi("Ken", "$30", tag = PersonKey.open("Ken")),
        )
    EditPersonPreview(listOf("You", "Ken"), 1, offers = offers, people = people)
}

@Composable
private fun PersonFieldsPreview(
    name: String,
    caption: String,
    hasError: Boolean,
) {
    ProExpenseTheme {
        Box(Modifier.background(ProExpenseTheme.colors.paper).padding(ProExpenseTheme.dimensions.screenPadding)) {
            PersonFields(
                number = 4,
                person = SharedCostParticipantUi(name, "$30", isFriend = !hasError),
                name = TextFieldValue(name),
                onNameChange = {},
                nameFocus = remember { FocusRequester() },
                onNameFocused = {},
                amount = "$30",
                amountActive = false,
                onAmountClick = null,
                caption = caption,
                hasError = hasError,
            )
        }
    }
}

@Preview(name = "Edit person — a friend's name was typed", widthDp = ProArtboard.PIXEL_9_PRO_WIDTH_DP)
@Composable
private fun PersonFieldsFriendPreview() =
    PersonFieldsPreview("Ben", stringResource(R.string.shared_name_is_friend, "Ben"), hasError = false)

@Preview(name = "Edit person — the name is taken", widthDp = ProArtboard.PIXEL_9_PRO_WIDTH_DP)
@Composable
private fun PersonFieldsTakenPreview() {
    val caption = stringResource(R.string.shared_name_taken, "Mira")
    PersonFieldsPreview("Mira", caption, hasError = true)
}
