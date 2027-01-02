package com.arduia.expense.feature.sharedcost.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.wrapContentSize
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.text.BasicText
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.text.TextAutoSize
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.semantics.text
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.arduia.expense.feature.sharedcost.R
import com.arduia.expense.feature.sharedcost.SharedCostSplitLogic
import com.arduia.expense.feature.sharedcost.ui.preview.SharedCostHistoryItemUi
import com.arduia.expense.feature.sharedcost.ui.preview.SharedCostParticipantUi
import com.arduia.expense.ui.design.FriendOption
import com.arduia.expense.ui.design.ProAvatar
import com.arduia.expense.ui.design.ProAvatarSize
import com.arduia.expense.ui.design.ProAvatarStack
import com.arduia.expense.ui.design.ProDuoGlyph
import com.arduia.expense.ui.design.ProIcon
import com.arduia.expense.ui.design.ProIconGlyph
import com.arduia.expense.ui.design.ProPersonFriendIcon
import com.arduia.expense.ui.design.ProToolBadge
import com.arduia.expense.ui.design.proCircularRippleClickable
import com.arduia.expense.ui.design.proClickable
import com.arduia.expense.ui.design.proIconClickable
import com.arduia.expense.ui.design.proListRowPadding
import com.arduia.expense.ui.design.proOverflowTarget
import com.arduia.expense.ui.design.proPressScale
import com.arduia.expense.ui.design.proRippleClickable
import com.arduia.expense.ui.theme.ProArtboard
import com.arduia.expense.ui.theme.ProExpenseTheme
import com.arduia.expense.ui.theme.centeredGlyph

private val PersonRowHeight = 56.dp

/** What is always left of a name beside a share. */
private val NameRoom = 112.dp
private val SharesAmountMaxWidth = 200.dp
private val MinSharesAmountSize = 14.sp

@Composable
fun SharedCostPeopleCard(
    count: Int,
    onDecrement: () -> Unit,
    onIncrement: () -> Unit,
    modifier: Modifier = Modifier,
    min: Int = SharedCostSplitLogic.MIN_PEOPLE,
    max: Int = SharedCostSplitLogic.MAX_PEOPLE,
) {
    val colors = ProExpenseTheme.colors
    val dimens = ProExpenseTheme.dimensions
    val typography = ProExpenseTheme.typography
    val shape = ProExpenseTheme.shapes.card
    val canDecrement = count > min
    val canIncrement = count < max
    val countDescription = stringResource(R.string.shared_people_count_state, count)

    Column(
        modifier = modifier.fillMaxWidth(),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(dimens.space8),
    ) {
        Row(
            modifier =
                Modifier
                    .fillMaxWidth()
                    .clip(shape)
                    .border(BorderStroke(1.dp, colors.line), shape)
                    .background(colors.surface)
                    .proListRowPadding(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            SharedCostStepperButton(
                glyph = ProIconGlyph.Minus,
                enabled = canDecrement,
                onClick = onDecrement,
                filled = false,
                contentDescription = stringResource(R.string.shared_remove_person_cd),
            )
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                // Merged so TalkBack reads "N people" as one node, and liveRegion announces the
                // new count automatically on +/- without the user needing to move focus back here.
                modifier =
                    Modifier.semantics(mergeDescendants = true) {
                        stateDescription = countDescription
                        liveRegion = LiveRegionMode.Polite
                    },
            ) {
                Text(
                    text = count.toString(),
                    style = typography.summaryAmount,
                    color = colors.onSurface,
                    textAlign = TextAlign.Center,
                )
                Text(
                    text = stringResource(R.string.shared_people_word),
                    style = typography.eyebrow,
                    color = colors.onSurfaceMuted,
                )
            }
            SharedCostStepperButton(
                glyph = ProIconGlyph.Plus,
                enabled = canIncrement,
                onClick = onIncrement,
                filled = true,
                contentDescription = stringResource(R.string.shared_add_person_cd),
            )
        }
        if (!canIncrement) {
            Text(
                text = stringResource(R.string.shared_max_people),
                style = typography.caption,
                color = colors.onSurfaceMuted,
                textAlign = TextAlign.Center,
            )
        }
    }
}

@Composable
private fun SharedCostStepperButton(
    glyph: ProIconGlyph,
    enabled: Boolean,
    onClick: () -> Unit,
    filled: Boolean,
    contentDescription: String,
    modifier: Modifier = Modifier,
) {
    val colors = ProExpenseTheme.colors
    val dimens = ProExpenseTheme.dimensions
    val motion = ProExpenseTheme.motion
    val shape = CircleShape
    val alpha = if (enabled) 1f else motion.keypadDisabledOpacity
    val background =
        when {
            filled && enabled -> colors.primary
            filled -> colors.primary.copy(alpha = alpha)
            else -> colors.surface
        }
    val tint =
        when {
            filled && enabled -> colors.onPrimaryWarm
            filled -> colors.onPrimaryWarm.copy(alpha = alpha)
            enabled -> colors.onSurface
            else -> colors.muted2
        }

    val interactionSource = remember { MutableInteractionSource() }

    Box(
        modifier =
            modifier
                .size(dimens.touchTargetMin)
                .proPressScale(interactionSource, enabled = enabled)
                .clip(shape)
                .then(
                    if (!filled) {
                        Modifier.border(BorderStroke(1.dp, colors.lineStrong), shape)
                    } else {
                        Modifier
                    },
                ).background(background)
                .then(
                    if (filled) {
                        Modifier.proRippleClickable(
                            onClick = onClick,
                            enabled = enabled,
                            interactionSource = interactionSource,
                            role = Role.Button,
                        )
                    } else {
                        Modifier.proIconClickable(
                            onClick = onClick,
                            enabled = enabled,
                            interactionSource = interactionSource,
                        )
                    },
                ),
        contentAlignment = Alignment.Center,
    ) {
        ProIcon(
            glyph = glyph,
            contentDescription = contentDescription,
            tint = tint,
            size = dimens.iconInline,
        )
    }
}

/** A person's mark: the friend's picture, the first letter of a name, or the number of somebody without one. */
@Composable
internal fun SharedCostPersonBadge(
    number: Int,
    person: SharedCostParticipantUi?,
    modifier: Modifier = Modifier,
    size: Dp = ProExpenseTheme.dimensions.space32,
    active: Boolean = false,
) {
    val colors = ProExpenseTheme.colors
    val friend = person?.friend
    val isLarge = size >= ProExpenseTheme.dimensions.cardIconTile
    val style = ProExpenseTheme.typography.run { if (isLarge) sheetTitle else bodySemiBold }
    if (friend != null) {
        ProAvatar(
            initial = friend.initial,
            modifier = modifier.size(size),
            size = if (isLarge) ProAvatarSize.Row else ProAvatarSize.List,
            avatarIndex = friend.avatarIndex,
            photoFriendId = friend.id.takeIf { friend.hasPhoto },
        )
        return
    }
    Box(
        modifier =
            modifier
                .size(size)
                .clip(CircleShape)
                .background(if (active) colors.primary else colors.primaryTint),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            text =
                if (number > 1 && person?.named == true) {
                    person.name
                        .trim()
                        .take(1)
                        .uppercase()
                } else {
                    number.toString()
                },
            style = style.centeredGlyph(),
            color = if (active) colors.onPrimaryWarm else colors.onPrimaryTint,
            textAlign = TextAlign.Center,
        )
    }
}

/**
 * One person and their share. With [onClick] the whole row is one button; the pencil only shows that.
 * [amountBelow] puts the share under the name, for every row of a card alike.
 */
@Composable
fun SharedCostParticipantRow(
    index: Int,
    person: SharedCostParticipantUi,
    modifier: Modifier = Modifier,
    onClick: (() -> Unit)? = null,
    onAddToFriends: (() -> Unit)? = null,
    amountBelow: Boolean = false,
) {
    val colors = ProExpenseTheme.colors
    val dimens = ProExpenseTheme.dimensions
    val typography = ProExpenseTheme.typography
    val amount = @Composable {
        Text(text = person.shareLabel, style = typography.listAmount, color = colors.onSurface, maxLines = 1)
    }

    Row(
        modifier =
            modifier
                .fillMaxWidth()
                .then(
                    if (onClick != null) {
                        Modifier.proRippleClickable(onClick = onClick, role = Role.Button)
                    } else {
                        Modifier
                    },
                ).padding(horizontal = dimens.cardPadding, vertical = dimens.space8),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(dimens.space12),
    ) {
        SharedCostPersonBadge(number = index + 1, person = person, size = dimens.cardIconTile)
        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(dimens.space2)) {
            Text(
                text = person.name,
                style = typography.bodyMedium,
                color = if (person.named) colors.onSurface else colors.onSurfaceMuted,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            if (amountBelow) amount()
        }
        if (person.isFriend != null) {
            ProPersonFriendIcon(
                name = person.name,
                isFriend = person.isFriend,
                onAdd = { onAddToFriends?.invoke() },
                enabled = onAddToFriends != null,
                modifier = Modifier.padding(horizontal = dimens.space6),
            )
        }
        if (!amountBelow) amount()
        if (onClick != null) {
            ProIcon(
                glyph = ProIconGlyph.Edit,
                contentDescription = stringResource(R.string.shared_edit_person_cd, person.name),
                tint = colors.muted,
                size = dimens.iconChipLeading,
            )
        }
    }
}

/** True when a share beside a name would leave too little of the name to read. */
@Composable
private fun amountsGoBelow(
    people: List<SharedCostParticipantUi>,
    cardWidth: Dp,
    hasPencil: Boolean,
): Boolean {
    val dimens = ProExpenseTheme.dimensions
    val typography = ProExpenseTheme.typography
    val measurer = rememberTextMeasurer()
    val density = LocalDensity.current
    return remember<Boolean>(people, cardWidth, hasPencil, density, typography) {
        with(density) {
            val widestAmount = people.maxOf { measurer.measure(it.shareLabel, typography.listAmount).size.width }.toDp()
            val widestName =
                people.maxOf { measurer.measure(it.name, typography.bodyMedium, maxLines = 1).size.width }.toDp()
            val icon = if (people.any { it.isFriend != null }) dimens.iconNav + dimens.space12 * 2 else 0.dp
            val pencil = if (hasPencil) dimens.iconChipLeading + dimens.space12 else 0.dp
            val room =
                cardWidth - dimens.cardPadding * 2 - dimens.cardIconTile - dimens.space12 * 2 -
                    icon - pencil - widestAmount
            room < minOf(widestName, NameRoom * fontScale)
        }
    }
}

/** Round pencil beside the total; opens the total step again. */
@Composable
fun SharedCostEditTotalButton(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = ProExpenseTheme.colors
    val dimens = ProExpenseTheme.dimensions
    val interactionSource = remember { MutableInteractionSource() }

    Box(
        modifier =
            modifier
                .size(dimens.touchTargetMin)
                .proPressScale(interactionSource)
                .clip(CircleShape)
                .background(colors.surface)
                .border(BorderStroke(1.dp, colors.line), CircleShape)
                .proCircularRippleClickable(
                    onClick = onClick,
                    interactionSource = interactionSource,
                    role = Role.Button,
                ),
        contentAlignment = Alignment.Center,
    ) {
        ProIcon(
            glyph = ProIconGlyph.Edit,
            contentDescription = stringResource(R.string.shared_edit_amount_cd),
            tint = colors.onSurfaceVariant,
            size = dimens.iconInline,
        )
    }
}

/** A split in Recent splits and Archived: what it is called, its figures and who is in it (REQ-SHC-4). */
@Composable
fun SharedCostHistoryRow(
    item: SharedCostHistoryItemUi,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = ProExpenseTheme.colors
    val dimens = ProExpenseTheme.dimensions
    val typography = ProExpenseTheme.typography
    val shape = ProExpenseTheme.shapes.card
    val names = item.faces.joinToString { it.name }

    Row(
        modifier =
            modifier
                .fillMaxWidth()
                .defaultMinSize(minHeight = dimens.touchTargetMin)
                .clip(shape)
                .border(BorderStroke(1.dp, colors.line), shape)
                .background(colors.surface)
                .proClickable(onClick = onClick, shape = shape)
                .padding(dimens.cardPadding),
        horizontalArrangement = Arrangement.spacedBy(dimens.space12),
    ) {
        ProToolBadge(ProDuoGlyph.Split)
        Column(modifier = Modifier.weight(1f)) {
            Row(horizontalArrangement = Arrangement.spacedBy(dimens.space12)) {
                Box(modifier = Modifier.weight(1f)) {
                    HistoryRowTitle(item, spoken = if (item.isNamed || item.more == 0) item.title else names)
                }
                Text(text = item.totalLabel, style = typography.listAmount, color = colors.onSurface)
            }
            // Under the amount as well, so a long amount never squeezes it.
            Text(
                text =
                    stringResource(
                        R.string.shared_history_meta,
                        item.peopleCount,
                        item.perPersonLabel,
                        item.dateLabel,
                    ),
                style = typography.caption,
                color = colors.onSurfaceMuted,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
            )
            if (item.faces.isNotEmpty()) {
                // The names are said once: here only when the title is not made of them.
                Box(
                    Modifier
                        .padding(top = dimens.space8)
                        .semantics { if (item.isNamed) contentDescription = names },
                ) {
                    ProAvatarStack(item.faces)
                }
            }
        }
    }
}

@Composable
private fun HistoryRowTitle(
    item: SharedCostHistoryItemUi,
    spoken: String,
) {
    val style = ProExpenseTheme.typography.bodySemiBold
    val color = ProExpenseTheme.colors.onSurface
    if (item.more == 0) {
        Text(item.title, style = style, color = color, maxLines = 1, overflow = TextOverflow.Ellipsis)
        return
    }
    Row(Modifier.clearAndSetSemantics { text = AnnotatedString(spoken) }) {
        // Long names give way, never the count.
        Text(
            text = item.title,
            style = style,
            color = color,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.weight(1f, fill = false),
        )
        Text(text = " +${item.more}", style = style, color = color, maxLines = 1)
    }
}

// The box is inside the field, so a tap anywhere in it starts typing.
@Composable
fun SharedCostNoteField(
    value: String,
    onValueChange: (String) -> Unit,
    placeholder: String,
    modifier: Modifier = Modifier,
) {
    val colors = ProExpenseTheme.colors
    val dimens = ProExpenseTheme.dimensions
    val typography = ProExpenseTheme.typography
    val shape = ProExpenseTheme.shapes.card
    val focusManager = LocalFocusManager.current

    BasicTextField(
        value = value,
        onValueChange = onValueChange,
        textStyle = typography.body.copy(color = colors.onSurface),
        cursorBrush = SolidColor(colors.primary),
        singleLine = true,
        keyboardOptions = KeyboardOptions(imeAction = ImeAction.Done),
        keyboardActions = KeyboardActions(onDone = { focusManager.clearFocus() }),
        modifier = modifier.fillMaxWidth(),
        decorationBox = { inner ->
            Row(
                modifier =
                    Modifier
                        .heightIn(min = PersonRowHeight)
                        .clip(shape)
                        .border(BorderStroke(1.dp, colors.line), shape)
                        .background(colors.surface)
                        .padding(horizontal = dimens.space16, vertical = dimens.space8),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(dimens.space12),
            ) {
                ProIcon(glyph = ProIconGlyph.Note, contentDescription = null, tint = colors.muted, size = dimens.iconNav)
                Box(modifier = Modifier.weight(1f)) {
                    if (value.isEmpty()) {
                        Text(
                            text = placeholder,
                            style = typography.body.copy(fontStyle = FontStyle.Italic),
                            color = colors.muted,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                    inner()
                }
            }
        },
    )
}

/** What the top of the shares card says. [hint] is null when [onChooseFriends] takes its place. */
data class SharesHeaderUi(
    val eyebrow: String,
    val amount: String,
    val hint: String? = null,
    val caption: String? = null,
    val captionIsGood: Boolean = false,
)

/**
 * The people of a split with their shares, for an even and a custom split alike. [friendRow] shows
 * friends to add; without one, [onChooseFriends] puts a link in the header so a name can still be typed.
 */
@Composable
fun SharedCostSharesCard(
    header: SharesHeaderUi,
    people: List<SharedCostParticipantUi>,
    modifier: Modifier = Modifier,
    onPersonClick: ((Int) -> Unit)? = null,
    onAddToFriends: ((Int) -> Unit)? = null,
    onChooseFriends: (() -> Unit)? = null,
    friendRow: (@Composable () -> Unit)? = null,
) {
    val colors = ProExpenseTheme.colors
    val dimens = ProExpenseTheme.dimensions
    val shape = ProExpenseTheme.shapes.card

    BoxWithConstraints(
        modifier =
            modifier
                .fillMaxWidth()
                .clip(shape)
                .border(BorderStroke(1.dp, colors.line), shape)
                .background(colors.surface),
    ) {
        val amountBelow = amountsGoBelow(people, maxWidth, hasPencil = onPersonClick != null)
        Column {
            SharesHeader(header, onChooseFriends)
            if (friendRow != null) {
                Box(Modifier.padding(horizontal = dimens.cardPadding).padding(bottom = dimens.space10)) { friendRow() }
            }
            people.forEachIndexed { index, person ->
                Box(modifier = Modifier.fillMaxWidth().height(1.dp).background(colors.line))
                SharedCostParticipantRow(
                    index = index,
                    person = person,
                    onClick = onPersonClick?.let { callback -> { callback(index) } },
                    onAddToFriends = onAddToFriends?.let { callback -> { callback(index) } },
                    amountBelow = amountBelow,
                )
            }
        }
    }
}

@Composable
private fun SharesHeader(
    header: SharesHeaderUi,
    onChooseFriends: (() -> Unit)?,
) {
    val colors = ProExpenseTheme.colors
    val dimens = ProExpenseTheme.dimensions
    val typography = ProExpenseTheme.typography
    Row(
        modifier =
            Modifier
                .fillMaxWidth()
                .padding(horizontal = dimens.cardPadding, vertical = dimens.space8),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(dimens.space12),
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(text = header.eyebrow, style = typography.eyebrow, color = colors.onSurfaceMuted)
            if (onChooseFriends != null) {
                ChooseFriendsLink(onChooseFriends)
            } else if (header.hint != null) {
                Text(
                    text = header.hint,
                    style = typography.caption,
                    color = colors.onSurfaceMuted,
                    modifier = Modifier.padding(top = dimens.space2),
                )
            }
        }
        Column(horizontalAlignment = Alignment.End, modifier = Modifier.widthIn(max = SharesAmountMaxWidth)) {
            BasicText(
                text = header.amount,
                style = typography.detailsAmount.copy(color = colors.primaryText),
                autoSize =
                    TextAutoSize.StepBased(
                        minFontSize = MinSharesAmountSize,
                        maxFontSize = typography.detailsAmount.fontSize,
                        stepSize = 0.5.sp,
                    ),
                maxLines = 1,
                softWrap = false,
                overflow = TextOverflow.Clip,
            )
            if (header.caption != null) {
                Text(
                    text = header.caption,
                    style = typography.caption,
                    color = if (header.captionIsGood) colors.success else colors.onSurfaceMuted,
                    textAlign = TextAlign.End,
                )
            }
        }
    }
}

// The target reaches past the text, so the header keeps the height it has with a plain hint.
@Composable
private fun ChooseFriendsLink(onClick: () -> Unit) {
    val colors = ProExpenseTheme.colors
    val dimens = ProExpenseTheme.dimensions
    Row(
        modifier =
            Modifier
                .padding(top = dimens.space2)
                .proOverflowTarget()
                .proClickable(onClick = onClick, shape = ProExpenseTheme.shapes.searchField, role = Role.Button)
                .wrapContentSize(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(dimens.space6),
    ) {
        ProIcon(
            glyph = ProIconGlyph.UserPlus,
            contentDescription = null,
            tint = colors.primaryText,
            size = dimens.iconInline,
        )
        Text(
            text = stringResource(R.string.shared_choose_friends),
            style = ProExpenseTheme.typography.bodySemiBold,
            color = colors.primaryText,
        )
    }
}

@Preview(showBackground = true, widthDp = ProArtboard.PIXEL_9_PRO_WIDTH_DP)
@Composable
private fun SharedCostPeopleCardPreview() {
    ProExpenseTheme {
        Column(
            modifier = Modifier.padding(ProExpenseTheme.dimensions.space16),
            verticalArrangement = Arrangement.spacedBy(ProExpenseTheme.dimensions.space16),
        ) {
            listOf(2, 4, 20).forEach { SharedCostPeopleCard(count = it, onDecrement = {}, onIncrement = {}) }
        }
    }
}

@Preview(showBackground = true, widthDp = ProArtboard.PIXEL_9_PRO_WIDTH_DP)
@Composable
private fun SharedCostSharesCardPreview() {
    ProExpenseTheme {
        SharedCostSharesCard(
            header = SharesHeaderUi(eyebrow = "Per person", amount = "$30"),
            people =
                listOf(
                    SharedCostParticipantUi("You", "$30"),
                    SharedCostParticipantUi("Ben", "$30", friend = FriendOption("1", "Ben", "B", avatarIndex = 0)),
                    SharedCostParticipantUi("Person 3", "$30", named = false),
                ),
            onPersonClick = {},
            onChooseFriends = {},
            modifier = Modifier.padding(ProExpenseTheme.dimensions.space16),
        )
    }
}

/** A near-limit amount shrinks to stay on one line; names end in an ellipsis, amounts never do. */
@Preview(showBackground = true, widthDp = ProArtboard.PIXEL_9_PRO_WIDTH_DP)
@Composable
private fun SharedCostSharesCardLargeAmountPreview() {
    ProExpenseTheme {
        SharedCostSharesCard(
            header =
                SharesHeaderUi(
                    eyebrow = "Custom shares",
                    amount = "$999,999,999.99",
                    hint = "2 people, custom split",
                    caption = "Matches total",
                    captionIsGood = true,
                ),
            people =
                listOf(
                    SharedCostParticipantUi("You", "$500,000,000.00"),
                    SharedCostParticipantUi("Alexandria Montgomery-Fairweather", "$499,999,999.99"),
                ),
            modifier = Modifier.padding(ProExpenseTheme.dimensions.space16),
        )
    }
}
