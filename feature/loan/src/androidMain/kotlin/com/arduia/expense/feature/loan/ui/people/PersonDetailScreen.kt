package com.arduia.expense.feature.loan.ui.people

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.arduia.expense.feature.loan.R
import com.arduia.expense.feature.loan.ui.LoanDatePill
import com.arduia.expense.ui.design.PlanTypeTile
import com.arduia.expense.ui.design.ProAvatar
import com.arduia.expense.ui.design.ProAvatarSize
import com.arduia.expense.ui.design.ProBottomSheetHost
import com.arduia.expense.ui.design.ProButton
import com.arduia.expense.ui.design.ProButtonSize
import com.arduia.expense.ui.design.ProButtonVariant
import com.arduia.expense.ui.design.ProCard
import com.arduia.expense.ui.design.ProFlatHeader
import com.arduia.expense.ui.design.ProHeaderIconButton
import com.arduia.expense.ui.design.ProIcon
import com.arduia.expense.ui.design.ProIconGlyph
import com.arduia.expense.ui.design.ProSectionHeader
import com.arduia.expense.ui.design.proClickable
import com.arduia.expense.ui.design.proListRowPadding
import com.arduia.expense.ui.design.proToastFloor
import com.arduia.expense.ui.theme.ProArtboard
import com.arduia.expense.ui.theme.ProExpenseTheme

@Composable
fun PersonDetailScreen(
    detail: PersonDetailUi,
    onSettleUp: () -> Unit,
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
    onShare: (() -> Unit)? = null,
    onEdit: (() -> Unit)? = null,
    onInfo: (() -> Unit)? = null,
    plans: List<PersonPlanUi> = emptyList(),
    onOpenPlan: (planId: String) -> Unit = {},
    connection: FriendConnectionUi? = null,
    connectionActions: FriendConnectionActions = FriendConnectionActions(),
) {
    val colors = ProExpenseTheme.colors
    val dimens = ProExpenseTheme.dimensions
    val typography = ProExpenseTheme.typography
    Column(
        modifier =
            modifier
                .fillMaxSize()
                .background(colors.paper)
                .statusBarsPadding()
                .navigationBarsPadding(),
    ) {
        ProFlatHeader(
            title = detail.name,
            titleMaxLines = 1,
            eyebrow = stringResource(R.string.people_detail_eyebrow),
            onBack = onBack,
            trailing = {
                Row(horizontalArrangement = Arrangement.spacedBy(dimens.space8)) {
                    if (onEdit != null) {
                        ProHeaderIconButton(
                            glyph = ProIconGlyph.Edit,
                            contentDescription = stringResource(R.string.friends_edit_cd),
                            onClick = onEdit,
                            modifier = Modifier.testTag("friend-edit"),
                        )
                    }
                    if (onInfo != null) {
                        ProHeaderIconButton(
                            glyph = ProIconGlyph.Info,
                            contentDescription = stringResource(R.string.friends_info_cd),
                            onClick = onInfo,
                            modifier = Modifier.testTag("friend-info"),
                        )
                    }
                    if (onShare != null) {
                        ProHeaderIconButton(
                            glyph = ProIconGlyph.Share,
                            contentDescription = stringResource(R.string.people_share_cd),
                            onClick = onShare,
                        )
                    }
                }
            },
            titleLeading = {
                ProAvatar(
                    initial =
                        detail.initial.ifEmpty {
                            detail.name
                                .trim()
                                .firstOrNull()
                                ?.uppercase()
                                .orEmpty()
                        },
                    size = ProAvatarSize.Row,
                    avatarIndex = detail.avatarIndex,
                    photoFriendId = detail.friendId.takeIf { detail.hasPhoto },
                )
            },
        )
        Column(
            modifier =
                Modifier
                    .weight(1f)
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = dimens.screenPadding)
                    .padding(top = dimens.space16, bottom = dimens.space16),
            verticalArrangement = Arrangement.spacedBy(dimens.space16),
        ) {
            connection?.let { FriendConnectionCard(it, connectionActions) }
            ProCard {
                Column(verticalArrangement = Arrangement.spacedBy(dimens.space8)) {
                    Text(
                        stringResource(R.string.people_net_balance).uppercase(),
                        style = typography.eyebrow,
                        color = colors.onSurfaceMuted,
                    )
                    Text(
                        text = detail.netLabel,
                        style = typography.summaryAmount,
                        color =
                            if (detail.isEven) {
                                colors.onSurfaceMuted
                            } else if (detail.owedToYou) {
                                colors.success
                            } else {
                                colors.danger
                            },
                    )
                    Text(detail.netCaption, style = typography.body, color = colors.onSurfaceMuted)
                }
            }
            if (detail.openItems.isNotEmpty()) {
                ProSectionHeader(label = stringResource(R.string.people_section_open).uppercase())
                ItemGroup(detail.openItems, settled = false)
            }
            plans.filterNot { it.archived }.takeIf { it.isNotEmpty() }?.let {
                InPlansSection(
                    detail.name,
                    it,
                    onOpenPlan,
                )
            }
            if (detail.settledItems.isNotEmpty()) {
                ProSectionHeader(label = stringResource(R.string.people_section_settled).uppercase())
                ItemGroup(detail.settledItems, settled = true)
            }
        }
        if (detail.openItems.isNotEmpty()) {
            ProButton(
                text = stringResource(R.string.people_settle_up),
                onClick = onSettleUp,
                size = ProButtonSize.Lg,
                fillMaxWidth = true,
                modifier =
                    Modifier
                        .proToastFloor()
                        .padding(horizontal = dimens.screenPadding)
                        .padding(bottom = dimens.space16),
            )
        }
    }
}

/** The plans this friend is in (REQ-PLN-5 R18); each row opens its plan. */
@Composable
private fun InPlansSection(
    name: String,
    plans: List<PersonPlanUi>,
    onOpenPlan: (planId: String) -> Unit,
) {
    val colors = ProExpenseTheme.colors
    val dimens = ProExpenseTheme.dimensions
    val typography = ProExpenseTheme.typography
    val shape = ProExpenseTheme.shapes.card
    ProSectionHeader(label = stringResource(R.string.people_section_plans).uppercase())
    plans.forEach { plan ->
        Row(
            modifier =
                Modifier
                    .fillMaxWidth()
                    .clip(shape)
                    .border(BorderStroke(1.dp, colors.line), shape)
                    .background(colors.surface)
                    .proClickable(onClick = { onOpenPlan(plan.planId) }, shape = shape)
                    .proListRowPadding(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(dimens.space12),
        ) {
            PlanTypeTile(glyph = plan.glyph)
            Column(Modifier.weight(1f)) {
                Text(plan.name, style = typography.bodySemiBold, color = colors.onSurface, maxLines = 2)
                Text(plan.caption, style = typography.caption, color = colors.onSurfaceMuted)
            }
            ProIcon(ProIconGlyph.ChevronRight, contentDescription = null, tint = colors.muted, size = dimens.iconInline)
        }
    }
    Text(
        stringResource(R.string.people_plans_note, name),
        style = typography.caption,
        color = colors.onSurfaceMuted,
    )
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun ContactInfoSheet(
    visible: Boolean,
    detail: PersonDetailUi,
    onPhone: (String) -> Unit,
    onEmail: (String) -> Unit,
    onCopy: (String) -> Unit,
    onEdit: () -> Unit,
    onClose: () -> Unit,
) {
    ProBottomSheetHost(visible = visible, title = stringResource(R.string.friends_info_title), onClose = onClose) {
        ContactInfoContent(detail, onPhone, onEmail, onCopy, onEdit)
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun ContactInfoContent(
    detail: PersonDetailUi,
    onPhone: (String) -> Unit,
    onEmail: (String) -> Unit,
    onCopy: (String) -> Unit,
    onEdit: () -> Unit,
) {
    val colors = ProExpenseTheme.colors
    val dimens = ProExpenseTheme.dimensions
    val typography = ProExpenseTheme.typography
    val rows =
        listOfNotNull(
            detail.phone?.let { Triple(ProIconGlyph.Phone, it, { onPhone(it) }) },
            detail.email?.let { Triple(ProIconGlyph.Mail, it, { onEmail(it) }) },
            detail.note?.let { Triple(ProIconGlyph.Note, it, null) },
        )
    Column(
        modifier = Modifier.testTag("friend-info-sheet").verticalScroll(rememberScrollState()),
        verticalArrangement = Arrangement.spacedBy(dimens.space12),
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(dimens.space12),
        ) {
            ProAvatar(
                initial =
                    detail.initial.ifEmpty {
                        detail.name
                            .trim()
                            .firstOrNull()
                            ?.uppercase()
                            .orEmpty()
                    },
                size = ProAvatarSize.Row,
                avatarIndex = detail.avatarIndex,
                photoFriendId = detail.friendId.takeIf { detail.hasPhoto },
            )
            Text(detail.name, style = typography.bodyMedium, color = colors.onSurface)
        }
        if (rows.isEmpty()) {
            Text(stringResource(R.string.friends_info_empty), style = typography.body, color = colors.onSurfaceMuted)
            ProButton(
                text = stringResource(R.string.friends_info_add),
                onClick = onEdit,
                size = ProButtonSize.Lg,
                fillMaxWidth = true,
                modifier = Modifier.testTag("friend-info-edit"),
            )
        } else {
            Column {
                rows.forEachIndexed { index, (glyph, value, action) ->
                    if (index > 0) Box(Modifier.fillMaxWidth().height(1.dp).background(colors.lineSoft))
                    Row(
                        modifier =
                            Modifier
                                .fillMaxWidth()
                                .heightIn(min = 56.dp)
                                .then(
                                    if (action != null) {
                                        Modifier.combinedClickable(onClick = action, onLongClick = { onCopy(value) })
                                    } else {
                                        Modifier
                                    },
                                ).padding(vertical = dimens.space12),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(dimens.space12),
                    ) {
                        ProIcon(glyph, null, tint = colors.primary, size = 20.dp)
                        Text(
                            value,
                            style = typography.body,
                            color = if (action != null) colors.primaryText else colors.onSurface,
                            modifier = Modifier.weight(1f),
                        )
                    }
                }
            }
            Text(stringResource(R.string.friends_info_hint), style = typography.caption, color = colors.onSurfaceMuted)
            ProButton(
                text = stringResource(R.string.friends_info_edit),
                onClick = onEdit,
                variant = ProButtonVariant.Secondary,
                size = ProButtonSize.Lg,
                fillMaxWidth = true,
                modifier = Modifier.testTag("friend-info-edit"),
            )
        }
    }
}

@Composable
private fun ItemGroup(
    items: List<PersonItemUi>,
    settled: Boolean,
) {
    val colors = ProExpenseTheme.colors
    val dimens = ProExpenseTheme.dimensions
    val typography = ProExpenseTheme.typography
    ProCard(padding = 0.dp, modifier = Modifier.alpha(if (settled) SETTLED_ALPHA else 1f)) {
        Column {
            items.forEachIndexed { index, item ->
                if (index > 0) Box(Modifier.fillMaxWidth().height(1.dp).background(colors.lineSoft))
                Row(
                    modifier =
                        Modifier
                            .fillMaxWidth()
                            .padding(horizontal = dimens.cardPadding, vertical = dimens.space12),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(dimens.space12),
                ) {
                    Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(dimens.space2)) {
                        Text(item.title, style = typography.bodyMedium, color = colors.onSurface)
                        Text(item.meta, style = typography.caption, color = colors.onSurfaceMuted)
                    }
                    Text(
                        text = item.amountText,
                        style = typography.listAmount,
                        color =
                            if (settled) {
                                colors.onSurfaceMuted
                            } else if (item.owedToYou) {
                                colors.success
                            } else {
                                colors.danger
                            },
                    )
                }
            }
        }
    }
}

@Composable
fun SettleUpSheet(
    visible: Boolean,
    settle: SettleUi,
    onAmountChange: (String) -> Unit,
    onRecord: () -> Unit,
    onClose: () -> Unit,
    onPickPaidOn: () -> Unit = {},
) {
    ProBottomSheetHost(
        visible = visible,
        title = stringResource(R.string.people_settle_title, settle.personName),
        onClose = onClose,
    ) {
        SettleUpContent(settle, onAmountChange, onRecord, onPickPaidOn)
    }
}

@Composable
internal fun SettleUpContent(
    settle: SettleUi,
    onAmountChange: (String) -> Unit,
    onRecord: () -> Unit,
    onPickPaidOn: () -> Unit = {},
) {
    val colors = ProExpenseTheme.colors
    val dimens = ProExpenseTheme.dimensions
    val typography = ProExpenseTheme.typography
    val shape = ProExpenseTheme.shapes.searchField
    val hasError = settle.problem != SettleProblem.None
    Column(
        modifier = Modifier.fillMaxWidth().verticalScroll(rememberScrollState()),
        verticalArrangement = Arrangement.spacedBy(dimens.space12),
    ) {
        Text(settle.openLabel, style = typography.body, color = colors.onSurfaceMuted)
        Column(
            modifier =
                Modifier
                    .fillMaxWidth()
                    .clip(shape)
                    .border(BorderStroke(1.dp, if (hasError) colors.danger else colors.lineStrong), shape)
                    .background(colors.paper)
                    .padding(horizontal = dimens.space16, vertical = dimens.space12),
            verticalArrangement = Arrangement.spacedBy(dimens.space4),
        ) {
            SettleCaption(R.string.people_settle_amount_label)
            BasicTextField(
                value = settle.amountRaw,
                onValueChange = { onAmountChange(normalizeAmountInput(it)) },
                textStyle = typography.detailsAmount.copy(color = colors.onSurface),
                cursorBrush = SolidColor(colors.primary),
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                singleLine = true,
                modifier = Modifier.fillMaxWidth(),
            )
        }
        if (settle.paidOnLabel.isNotEmpty()) {
            SettleCaption(R.string.people_settle_paid_on)
            LoanDatePill(label = settle.paidOnLabel, isPlaceholder = false, onClick = onPickPaidOn)
        }
        val note =
            when (settle.problem) {
                SettleProblem.InFuture -> stringResource(R.string.people_settle_future)
                SettleProblem.TooMuch -> stringResource(R.string.people_settle_too_much, settle.maxLabel)
                SettleProblem.NotPositive -> stringResource(R.string.people_settle_not_positive)
                SettleProblem.None ->
                    settle.partRemainingLabel?.let { stringResource(R.string.people_settle_part_hint, it) }
            }
        if (note != null) {
            Text(note, style = typography.caption, color = if (hasError) colors.danger else colors.onSurfaceMuted)
        }
        ProButton(
            text = stringResource(R.string.people_settle_record),
            onClick = onRecord,
            size = ProButtonSize.Lg,
            fillMaxWidth = true,
            enabled = settle.canRecord,
        )
    }
}

@Composable
private fun SettleCaption(
    @androidx.annotation.StringRes label: Int,
) {
    Text(
        stringResource(label),
        style = ProExpenseTheme.typography.caption,
        color = ProExpenseTheme.colors.onSurfaceMuted,
    )
}

@Composable
fun SamePersonSheet(
    visible: Boolean,
    pair: Pair<String, String>?,
    onSame: () -> Unit,
    onDifferent: () -> Unit,
    onClose: () -> Unit,
) {
    val (a, b) = pair ?: ("" to "")
    ProBottomSheetHost(
        visible = visible && pair != null,
        title = stringResource(R.string.people_same_title, a),
        onClose = onClose,
    ) {
        val dimens = ProExpenseTheme.dimensions
        Column(verticalArrangement = Arrangement.spacedBy(dimens.space16)) {
            Text(
                stringResource(R.string.people_same_body, b, a),
                style = ProExpenseTheme.typography.body,
                color = ProExpenseTheme.colors.onSurfaceMuted,
            )
            Row(horizontalArrangement = Arrangement.spacedBy(dimens.space12)) {
                ProButton(
                    text = stringResource(R.string.people_same_no),
                    onClick = onDifferent,
                    variant = ProButtonVariant.Secondary,
                    size = ProButtonSize.Lg,
                    modifier = Modifier.weight(1f),
                )
                ProButton(
                    text = stringResource(R.string.people_same_yes),
                    onClick = onSame,
                    size = ProButtonSize.Lg,
                    modifier = Modifier.weight(1f),
                )
            }
        }
    }
}

@Composable
fun ShareSummarySheet(
    visible: Boolean,
    text: String,
    onTextChange: (String) -> Unit,
    onShare: () -> Unit,
    onClose: () -> Unit,
) {
    ProBottomSheetHost(visible = visible, title = stringResource(R.string.people_share_title), onClose = onClose) {
        val colors = ProExpenseTheme.colors
        val dimens = ProExpenseTheme.dimensions
        val typography = ProExpenseTheme.typography
        val shape = ProExpenseTheme.shapes.searchField
        Column(verticalArrangement = Arrangement.spacedBy(dimens.space12)) {
            Text(stringResource(R.string.people_share_hint), style = typography.body, color = colors.onSurfaceMuted)
            BasicTextField(
                value = text,
                onValueChange = onTextChange,
                textStyle = typography.body.copy(color = colors.onSurface),
                cursorBrush = SolidColor(colors.primary),
                modifier =
                    Modifier
                        .fillMaxWidth()
                        .clip(shape)
                        .border(BorderStroke(1.dp, colors.lineStrong), shape)
                        .background(colors.paper)
                        .padding(dimens.space16),
            )
            Text(
                stringResource(R.string.people_share_privacy),
                style = typography.caption,
                color = colors.onSurfaceMuted,
            )
            ProButton(
                text = stringResource(R.string.people_share_send),
                onClick = onShare,
                size = ProButtonSize.Lg,
                fillMaxWidth = true,
                enabled = text.isNotBlank(),
            )
        }
    }
}

private const val SETTLED_ALPHA = 0.6f
private const val MAX_WHOLE_DIGITS = 9
private const val MAX_FRACTION_DIGITS = 2

internal fun normalizeAmountInput(raw: String): String {
    val cleaned = raw.filter { it.isDigit() || it == '.' }
    val dot = cleaned.indexOf('.')
    if (dot == -1) return cleaned.take(MAX_WHOLE_DIGITS)
    val whole = cleaned.substring(0, dot).take(MAX_WHOLE_DIGITS)
    val fraction = cleaned.substring(dot + 1).filter { it.isDigit() }.take(MAX_FRACTION_DIGITS)
    return "$whole.$fraction"
}

@Preview(widthDp = ProArtboard.PIXEL_9_PRO_WIDTH_DP, heightDp = ProArtboard.PIXEL_9_PRO_HEIGHT_DP)
@Composable
private fun PersonDetailPreview() =
    ProExpenseTheme {
        PersonDetailScreen(previewPersonDetail, {}, {}, onEdit = {}, onInfo = {})
    }

@Preview(widthDp = ProArtboard.PIXEL_9_PRO_WIDTH_DP, heightDp = ProArtboard.PIXEL_9_PRO_HEIGHT_DP)
@Composable
private fun PersonDetailYouOwePreview() = ProExpenseTheme { PersonDetailScreen(previewPersonDetailYouOwe, {}, {}) }

@Preview(widthDp = ProArtboard.PIXEL_9_PRO_WIDTH_DP, heightDp = ProArtboard.PIXEL_9_PRO_HEIGHT_DP)
@Composable
private fun ContactInfoPreview() = SheetOverDetail { ContactInfoContent(previewPersonDetailInfo, {}, {}, {}, {}) }

@Preview(widthDp = ProArtboard.PIXEL_9_PRO_WIDTH_DP, heightDp = ProArtboard.PIXEL_9_PRO_HEIGHT_DP)
@Composable
private fun ContactInfoOneValuePreview() =
    SheetOverDetail {
        ContactInfoContent(previewPersonDetailInfo.copy(email = null, note = null), {}, {}, {}, {})
    }

@Preview(widthDp = ProArtboard.PIXEL_9_PRO_WIDTH_DP, heightDp = ProArtboard.PIXEL_9_PRO_HEIGHT_DP)
@Composable
private fun ContactInfoEmptyPreview() = SheetOverDetail { ContactInfoContent(previewPersonDetail, {}, {}, {}, {}) }

@Preview(widthDp = ProArtboard.PIXEL_9_PRO_WIDTH_DP, heightDp = ProArtboard.PIXEL_9_PRO_HEIGHT_DP)
@Composable
private fun SettleFullPreview() = SheetOverDetail { SettleUpContent(previewSettleFull, {}, {}) }

@Preview(widthDp = ProArtboard.PIXEL_9_PRO_WIDTH_DP, heightDp = ProArtboard.PIXEL_9_PRO_HEIGHT_DP)
@Composable
private fun SettlePartPreview() = SheetOverDetail { SettleUpContent(previewSettlePart, {}, {}) }

@Preview(widthDp = ProArtboard.PIXEL_9_PRO_WIDTH_DP, heightDp = ProArtboard.PIXEL_9_PRO_HEIGHT_DP)
@Composable
private fun SettleTooMuchPreview() = SheetOverDetail { SettleUpContent(previewSettleTooMuch, {}, {}) }

@Composable
private fun SheetOverDetail(content: @Composable () -> Unit) {
    ProExpenseTheme {
        Box {
            PersonDetailScreen(previewPersonDetail, {}, {}, onEdit = {}, onInfo = {})
            Box(Modifier.fillMaxSize().background(ProExpenseTheme.colors.scrim))
            Column(
                Modifier
                    .align(Alignment.BottomCenter)
                    .fillMaxWidth()
                    .background(ProExpenseTheme.colors.surface)
                    .padding(ProExpenseTheme.dimensions.screenPadding),
            ) { content() }
        }
    }
}

@Preview(widthDp = ProArtboard.PIXEL_9_PRO_WIDTH_DP, heightDp = ProArtboard.PIXEL_9_PRO_HEIGHT_DP)
@Composable
private fun SamePersonPreview() =
    ProExpenseTheme {
        SamePersonSheet(visible = true, pair = "dewi" to "dewi a.", onSame = {}, onDifferent = {}, onClose = {})
    }

@Preview(widthDp = ProArtboard.PIXEL_9_PRO_WIDTH_DP, heightDp = ProArtboard.PIXEL_9_PRO_HEIGHT_DP)
@Composable
private fun SharePreview() =
    ProExpenseTheme {
        ShareSummarySheet(visible = true, text = PREVIEW_SHARE_TEXT, onTextChange = {}, onShare = {}, onClose = {})
    }
