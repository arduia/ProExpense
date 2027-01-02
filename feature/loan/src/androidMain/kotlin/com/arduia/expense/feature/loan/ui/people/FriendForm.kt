package com.arduia.expense.feature.loan.ui.people

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.TextRange
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.TextFieldValue
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.arduia.expense.domain.FriendField
import com.arduia.expense.domain.FriendRules
import com.arduia.expense.feature.loan.R
import com.arduia.expense.ui.design.ProAvatar
import com.arduia.expense.ui.design.ProAvatarBadge
import com.arduia.expense.ui.design.ProAvatarEditSlot
import com.arduia.expense.ui.design.ProAvatarSize
import com.arduia.expense.ui.design.ProBottomSheetHost
import com.arduia.expense.ui.design.ProButton
import com.arduia.expense.ui.design.ProButtonSize
import com.arduia.expense.ui.design.ProButtonVariant
import com.arduia.expense.ui.design.ProFlatHeader
import com.arduia.expense.ui.design.ProIcon
import com.arduia.expense.ui.design.ProIconGlyph
import com.arduia.expense.ui.design.ProPicturePicker
import com.arduia.expense.ui.design.ProPicturePickerSheet
import com.arduia.expense.ui.design.ProTonalPill
import com.arduia.expense.ui.design.proToastFloor
import com.arduia.expense.ui.design.rememberAutoFocusRequester
import com.arduia.expense.ui.theme.ProArtboard
import com.arduia.expense.ui.theme.ProExpenseTheme

/** What the New friend sheet and the Edit screen draw; errors are already worded (REQ-PRD-3 R2, R5). */
@Immutable
data class FriendFormUi(
    val name: String = "",
    val phone: String = "",
    val email: String = "",
    val note: String = "",
    val avatarIndex: Int? = null,
    val photo: ImageBitmap? = null,
    val friendId: String? = null,
    val hasStoredPhoto: Boolean = false,
    val expanded: Boolean = false,
    val processing: Boolean = false,
    val saving: Boolean = false,
    val canSave: Boolean = false,
    val errors: Map<FriendField, String> = emptyMap(),
    val deleteBlockedText: String? = null,
    val canDelete: Boolean = false,
    // In a plan: a card says why the info stays, in place of Delete (REQ-PLN-5 R19).
    val deleteBlockedTitle: String? = null,
    /** The name before this edit, above the title. */
    val savedName: String? = null,
    /** Set while the friend is connected; they cannot be deleted then. */
    val connection: FriendConnectionUi? = null,
    /** The typed name is a friend's, who can be used instead (REQ-SHC-3 R10). */
    val useFriendLabel: String? = null,
    /** The name came from a bill and is untouched: all of it is selected, so the first letter replaces it. */
    val isNameSelected: Boolean = false,
    /** Why a name such as "Person 4" cannot be saved. */
    val nameHint: String? = null,
) {
    val initial: String get() =
        name
            .trim()
            .firstOrNull()
            ?.uppercase()
            .orEmpty()
}

class FriendFormActions(
    val onName: (String) -> Unit,
    val onPhone: (String) -> Unit,
    val onEmail: (String) -> Unit,
    val onNote: (String) -> Unit,
    val onExpand: () -> Unit,
    val onPicture: () -> Unit,
    val onSave: () -> Unit,
    val onDelete: () -> Unit = {},
    val onConnection: () -> Unit = {},
    val onUseFriend: () -> Unit = {},
) {
    companion object {
        val None = FriendFormActions({}, {}, {}, {}, {}, {}, {})
    }
}

@Composable
private fun FriendTextField(
    label: String,
    value: String,
    onChange: (String) -> Unit,
    placeholder: String,
    error: String?,
    modifier: Modifier = Modifier,
    counterMax: Int? = null,
    keyboardType: KeyboardType = KeyboardType.Text,
    singleLine: Boolean = true,
    focus: FocusRequester? = null,
    tag: String = "",
    startsSelected: Boolean = false,
    hint: String? = null,
    errorAction: (@Composable () -> Unit)? = null,
) {
    val colors = ProExpenseTheme.colors
    val dimens = ProExpenseTheme.dimensions
    val typography = ProExpenseTheme.typography
    val shape = ProExpenseTheme.shapes.searchField
    // A name carried over from another screen is typed on from its end, or replaced; never typed on from its start.
    val carriedOver = TextFieldValue(value, TextRange(if (startsSelected) 0 else value.length, value.length))
    var typed by remember { mutableStateOf(carriedOver) }
    val field = if (typed.text == value) typed else carriedOver
    Column(modifier = modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(dimens.space4)) {
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            Text(label, style = typography.eyebrow, color = colors.muted)
            if (counterMax != null) {
                Text("${value.length}/$counterMax", style = typography.caption, color = colors.muted)
            }
        }
        BasicTextField(
            value = field,
            onValueChange = {
                typed = it
                if (it.text != value) onChange(it.text)
            },
            modifier =
                Modifier
                    .fillMaxWidth()
                    .then(if (focus != null) Modifier.focusRequester(focus) else Modifier)
                    .testTag(tag),
            textStyle = typography.bodyMedium.copy(color = colors.onSurface),
            cursorBrush = SolidColor(colors.primary),
            singleLine = singleLine,
            keyboardOptions = KeyboardOptions(keyboardType = keyboardType),
            decorationBox = { inner ->
                Box(
                    Modifier
                        .fillMaxWidth()
                        .clip(shape)
                        .border(BorderStroke(1.dp, if (error != null) colors.danger else colors.line), shape)
                        .background(colors.surface)
                        .padding(horizontal = dimens.space14, vertical = dimens.space12)
                        .heightIn(min = if (singleLine) 24.dp else 72.dp),
                ) {
                    if (value.isEmpty()) Text(placeholder, style = typography.body, color = colors.muted)
                    inner()
                }
            },
        )
        if (error != null) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(dimens.space12),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    error,
                    style = typography.caption,
                    color = colors.danger,
                    modifier = Modifier.weight(1f).testTag("$tag-error"),
                )
                errorAction?.invoke()
            }
        } else if (hint != null) {
            Text(hint, style = typography.caption, color = colors.muted, modifier = Modifier.testTag("$tag-hint"))
        }
    }
}

@Composable
private fun FriendPictureSlot(
    form: FriendFormUi,
    size: ProAvatarSize,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    ProAvatarEditSlot(
        contentDescription =
            if (form.name.isBlank()) {
                stringResource(
                    R.string.friends_picture_new_cd,
                )
            } else {
                stringResource(R.string.friends_picture_cd, form.name.trim())
            },
        onClick = onClick,
        size = size,
        busy = form.processing,
        modifier = modifier,
    ) {
        Box(contentAlignment = Alignment.BottomEnd) {
            ProAvatar(
                initial = form.initial,
                size = size,
                avatarIndex = form.avatarIndex,
                photo = form.photo,
                photoFriendId = form.friendId.takeIf { form.hasStoredPhoto && form.photo == null },
            )
            ProAvatarBadge()
        }
    }
}

@Composable
private fun FriendFields(
    form: FriendFormUi,
    actions: FriendFormActions,
    showAllFields: Boolean,
    nameFocus: FocusRequester?,
) {
    val dimens = ProExpenseTheme.dimensions
    FriendTextField(
        label = stringResource(R.string.friends_name_label),
        value = form.name,
        onChange = actions.onName,
        placeholder = stringResource(R.string.friends_name_hint),
        error = form.errors[FriendField.NAME],
        counterMax = FriendRules.NAME_MAX,
        focus = nameFocus,
        tag = "friend-name",
        startsSelected = form.isNameSelected,
        hint = form.nameHint,
        errorAction =
            form.useFriendLabel?.let { label ->
                {
                    ProTonalPill(
                        text = label,
                        onClick = actions.onUseFriend,
                        modifier = Modifier.widthIn(max = dimens.avatarHero * 2).testTag("friend-use"),
                    )
                }
            },
    )
    if (showAllFields || form.expanded) {
        Column(verticalArrangement = Arrangement.spacedBy(dimens.space12)) {
            FriendTextField(
                label = stringResource(R.string.friends_phone_label),
                value = form.phone,
                onChange = actions.onPhone,
                placeholder = stringResource(R.string.friends_phone_hint),
                error = form.errors[FriendField.PHONE],
                counterMax = FriendRules.PHONE_MAX,
                keyboardType = KeyboardType.Phone,
                tag = "friend-phone",
            )
            FriendTextField(
                label = stringResource(R.string.friends_email_label),
                value = form.email,
                onChange = actions.onEmail,
                placeholder = stringResource(R.string.friends_email_hint),
                error = form.errors[FriendField.EMAIL],
                counterMax = FriendRules.EMAIL_MAX,
                keyboardType = KeyboardType.Email,
                tag = "friend-email",
            )
            FriendTextField(
                label = stringResource(R.string.friends_note_label),
                value = form.note,
                onChange = actions.onNote,
                placeholder = stringResource(R.string.friends_note_hint),
                error = form.errors[FriendField.NOTE],
                counterMax = FriendRules.NOTE_MAX,
                singleLine = false,
                tag = "friend-note",
            )
        }
    } else {
        Text(
            text = stringResource(R.string.friends_more_details),
            style = ProExpenseTheme.typography.bodyMedium,
            color = ProExpenseTheme.colors.primaryText,
            modifier =
                Modifier
                    .heightIn(min = 48.dp)
                    .clip(ProExpenseTheme.shapes.tileSmall)
                    .clickable(onClick = actions.onExpand)
                    .padding(horizontal = dimens.space4, vertical = dimens.space12)
                    .testTag("friend-more-details"),
        )
    }
}

/** The New friend quick-add sheet (REQ-PRD-3 R3): name focused, the other fields one tap away. */
@Composable
fun NewFriendSheet(
    visible: Boolean,
    form: FriendFormUi,
    actions: FriendFormActions,
    onClose: () -> Unit,
    startsTyping: Boolean = true,
) {
    ProBottomSheetHost(visible = visible, title = stringResource(R.string.friends_new_title), onClose = onClose) {
        NewFriendContent(form, actions, startsTyping)
    }
}

@Composable
fun NewFriendContent(
    form: FriendFormUi,
    actions: FriendFormActions,
    startsTyping: Boolean = true,
) {
    val dimens = ProExpenseTheme.dimensions
    // Decided as the sheet opens: closing the picture sheet later must not bring the keyboard up.
    val focus = if (remember { startsTyping }) rememberAutoFocusRequester() else null
    Column(
        modifier = Modifier.fillMaxWidth().imePadding().verticalScroll(rememberScrollState()),
        verticalArrangement = Arrangement.spacedBy(dimens.space16),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        FriendPictureSlot(form, ProAvatarSize.Slot, actions.onPicture)
        FriendFields(form, actions, showAllFields = false, nameFocus = focus)
        ProButton(
            text = stringResource(R.string.friends_save),
            onClick = actions.onSave,
            enabled = form.canSave && !form.saving && !form.processing,
            loading = form.saving,
            size = ProButtonSize.Lg,
            fillMaxWidth = true,
            modifier = Modifier.proToastFloor().testTag("friend-save"),
        )
    }
}

@Composable
private fun DeleteBlockedCard(
    title: String,
    body: String,
) {
    val colors = ProExpenseTheme.colors
    val dimens = ProExpenseTheme.dimensions
    val typography = ProExpenseTheme.typography
    val shape = ProExpenseTheme.shapes.card
    Row(
        modifier =
            Modifier
                .fillMaxWidth()
                .clip(shape)
                .border(BorderStroke(1.dp, colors.line), shape)
                .background(colors.surface)
                .padding(dimens.cardPadding)
                .testTag("friend-delete-blocked"),
        horizontalArrangement = Arrangement.spacedBy(dimens.space12),
    ) {
        ProIcon(ProIconGlyph.Info, contentDescription = null, tint = colors.primary, size = dimens.iconInline)
        Column {
            Text(title, style = typography.bodySemiBold, color = colors.onSurface)
            Text(body, style = typography.caption, color = colors.onSurfaceMuted)
        }
    }
}

/** Edit friend (REQ-PRD-3 R5, R6): a full-screen form; Delete only when no split, loan or payment refers to them. */
@Composable
fun FriendEditScreen(
    form: FriendFormUi,
    actions: FriendFormActions,
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = ProExpenseTheme.colors
    val dimens = ProExpenseTheme.dimensions
    Column(
        modifier =
            modifier
                .fillMaxSize()
                .background(colors.paper)
                .statusBarsPadding()
                .navigationBarsPadding()
                .imePadding(),
    ) {
        ProFlatHeader(title = stringResource(R.string.friends_edit_title), onBack = onBack, eyebrow = form.savedName)
        Column(
            modifier =
                Modifier
                    .weight(1f)
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = dimens.screenPadding)
                    .padding(top = dimens.space16, bottom = dimens.space16),
            verticalArrangement = Arrangement.spacedBy(dimens.space16),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            FriendPictureSlot(form, ProAvatarSize.Hero, actions.onPicture)
            FriendFields(form, actions, showAllFields = true, nameFocus = null)
            when {
                form.connection != null -> ConnectionInEdit(form.connection, actions.onConnection)
                form.deleteBlockedTitle != null ->
                    DeleteBlockedCard(
                        form.deleteBlockedTitle,
                        form.deleteBlockedText.orEmpty(),
                    )
                form.deleteBlockedText != null ->
                    Text(
                        form.deleteBlockedText,
                        style = ProExpenseTheme.typography.caption,
                        color = colors.muted,
                        modifier = Modifier.fillMaxWidth().testTag("friend-delete-blocked"),
                    )
                form.canDelete ->
                    ProButton(
                        text = stringResource(R.string.friends_delete),
                        onClick = actions.onDelete,
                        variant = ProButtonVariant.DangerOutline,
                        fillMaxWidth = true,
                        modifier = Modifier.testTag("friend-delete"),
                    )
            }
        }
        ProButton(
            text = stringResource(R.string.friends_save_changes),
            onClick = actions.onSave,
            enabled = form.canSave && !form.saving && !form.processing,
            loading = form.saving,
            size = ProButtonSize.Lg,
            fillMaxWidth = true,
            modifier =
                Modifier
                    .padding(
                        horizontal = dimens.screenPadding,
                    ).padding(bottom = dimens.space16)
                    .proToastFloor()
                    .testTag("friend-save"),
        )
    }
}

/** The picture picker sheet; stacks over the New friend sheet or the Edit screen and closes first on back. */
@Composable
fun FriendPictureSheet(
    visible: Boolean,
    form: FriendFormUi,
    refused: Boolean,
    onPickPhoto: () -> Unit,
    onPickAvatar: (Int) -> Unit,
    onRemove: () -> Unit,
    onClose: () -> Unit,
) {
    val savedPhotoOf = form.friendId.takeIf { form.hasStoredPhoto && form.photo == null && form.avatarIndex == null }
    ProPicturePickerSheet(visible, stringResource(R.string.friends_picture_title), onClose) {
        ProPicturePicker(
            initial = form.initial,
            selectedAvatar = form.avatarIndex,
            photo = form.photo,
            hasPicture = form.avatarIndex != null || form.photo != null || form.hasStoredPhoto,
            refused = refused,
            onPickPhoto = onPickPhoto,
            onPickAvatar = onPickAvatar,
            onRemove = onRemove,
            photoFriendId = savedPhotoOf,
        )
    }
}

val previewFriendFilled = FriendFormUi(name = "Ken", canSave = true, avatarIndex = 4)
val previewFriendErrors =
    FriendFormUi(
        name = "Aiko",
        phone = "12a",
        email = "ken@x",
        expanded = true,
        errors =
            mapOf(
                FriendField.NAME to "You already have a friend called Aiko.",
                FriendField.PHONE to "Use digits, spaces and + - ( ) only.",
                FriendField.EMAIL to "Enter an email like name@example.com.",
            ),
    )

val previewFriendTaken =
    FriendFormUi(
        name = "Aiko",
        errors = mapOf(FriendField.NAME to "You already have a friend called Aiko."),
        useFriendLabel = "Use Aiko",
    )

val previewFriendUnnamed =
    FriendFormUi(name = "Person 4", avatarIndex = 14, isNameSelected = true, nameHint = "Enter a name.")

@Composable
private fun SheetOverPaper(content: @Composable () -> Unit) {
    ProExpenseTheme {
        Box(
            Modifier.fillMaxSize().background(ProExpenseTheme.colors.paper).padding(ProExpenseTheme.dimensions.space18),
        ) {
            content()
        }
    }
}

@Preview(widthDp = ProArtboard.PIXEL_9_PRO_WIDTH_DP, heightDp = ProArtboard.PIXEL_9_PRO_HEIGHT_DP)
@Composable
private fun NewFriendEmptyPreview() = SheetOverPaper { NewFriendContent(FriendFormUi(), FriendFormActions.None) }

@Preview(widthDp = ProArtboard.PIXEL_9_PRO_WIDTH_DP, heightDp = ProArtboard.PIXEL_9_PRO_HEIGHT_DP)
@Composable
private fun NewFriendFilledPreview() = SheetOverPaper { NewFriendContent(previewFriendFilled, FriendFormActions.None) }

@Preview(widthDp = ProArtboard.PIXEL_9_PRO_WIDTH_DP, heightDp = ProArtboard.PIXEL_9_PRO_HEIGHT_DP)
@Composable
private fun NewFriendExpandedPreview() =
    SheetOverPaper {
        NewFriendContent(
            previewFriendFilled.copy(expanded = true, phone = "+95 9 123", email = "ken@x.com"),
            FriendFormActions.None,
        )
    }

@Preview(widthDp = ProArtboard.PIXEL_9_PRO_WIDTH_DP, heightDp = ProArtboard.PIXEL_9_PRO_HEIGHT_DP)
@Composable
private fun NewFriendErrorsPreview() = SheetOverPaper { NewFriendContent(previewFriendErrors, FriendFormActions.None) }

@Preview(widthDp = ProArtboard.PIXEL_9_PRO_WIDTH_DP, heightDp = ProArtboard.PIXEL_9_PRO_HEIGHT_DP)
@Composable
private fun NewFriendTakenPreview() = SheetOverPaper { NewFriendContent(previewFriendTaken, FriendFormActions.None) }

@Preview(widthDp = ProArtboard.PIXEL_9_PRO_WIDTH_DP, heightDp = ProArtboard.PIXEL_9_PRO_HEIGHT_DP)
@Composable
private fun NewFriendUnnamedPreview() =
    SheetOverPaper {
        NewFriendContent(previewFriendUnnamed, FriendFormActions.None)
    }

@Preview(widthDp = ProArtboard.PIXEL_9_PRO_WIDTH_DP, heightDp = ProArtboard.PIXEL_9_PRO_HEIGHT_DP)
@Composable
private fun NewFriendProcessingPreview() =
    SheetOverPaper {
        NewFriendContent(previewFriendFilled.copy(processing = true), FriendFormActions.None)
    }

@Preview(widthDp = ProArtboard.PIXEL_9_PRO_WIDTH_DP, heightDp = ProArtboard.PIXEL_9_PRO_HEIGHT_DP)
@Composable
private fun EditFriendHasRecordsPreview() =
    ProExpenseTheme {
        FriendEditScreen(
            previewFriendFilled.copy(
                name = "Aiko",
                phone = "+95 9 123",
                deleteBlockedText = "Aiko has splits or loans, so they can't be deleted.",
            ),
            FriendFormActions.None,
            {},
        )
    }

@Preview(widthDp = ProArtboard.PIXEL_9_PRO_WIDTH_DP, heightDp = ProArtboard.PIXEL_9_PRO_HEIGHT_DP)
@Composable
private fun EditFriendDeletablePreview() =
    ProExpenseTheme { FriendEditScreen(previewFriendFilled.copy(canDelete = true), FriendFormActions.None, {}) }

@Preview(widthDp = ProArtboard.PIXEL_9_PRO_WIDTH_DP, heightDp = ProArtboard.PIXEL_9_PRO_HEIGHT_DP)
@Composable
private fun EditFriendErrorsPreview() =
    ProExpenseTheme {
        FriendEditScreen(previewFriendErrors, FriendFormActions.None, {})
    }

@Preview(widthDp = ProArtboard.PIXEL_9_PRO_WIDTH_DP, heightDp = ProArtboard.PIXEL_9_PRO_HEIGHT_DP)
@Composable
private fun PickerNonePreview() =
    SheetOverPaper {
        ProPicturePicker("K", null, null, hasPicture = false, refused = false, onPickPhoto = {
        }, onPickAvatar = {}, onRemove = {})
    }

@Preview(widthDp = ProArtboard.PIXEL_9_PRO_WIDTH_DP, heightDp = ProArtboard.PIXEL_9_PRO_HEIGHT_DP)
@Composable
private fun PickerAvatarPreview() =
    SheetOverPaper {
        ProPicturePicker(
            "K",
            4,
            null,
            hasPicture = true,
            refused = false,
            onPickPhoto = {},
            onPickAvatar = {},
            onRemove = {},
        )
    }

@Preview(widthDp = ProArtboard.PIXEL_9_PRO_WIDTH_DP, heightDp = ProArtboard.PIXEL_9_PRO_HEIGHT_DP)
@Composable
private fun PickerRefusedPreview() =
    SheetOverPaper {
        ProPicturePicker(
            "K",
            null,
            null,
            hasPicture = false,
            refused = true,
            onPickPhoto = {},
            onPickAvatar = {},
            onRemove = {},
        )
    }
