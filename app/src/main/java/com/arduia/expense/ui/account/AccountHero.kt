package com.arduia.expense.ui.account

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.layout
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextLayoutResult
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import com.arduia.expense.R
import com.arduia.expense.ui.design.ProAvatarBadge
import com.arduia.expense.ui.design.ProAvatarEditSlot
import com.arduia.expense.ui.design.ProAvatarSize
import com.arduia.expense.ui.design.ProButton
import com.arduia.expense.ui.design.ProButtonRow
import com.arduia.expense.ui.design.ProButtonVariant
import com.arduia.expense.ui.design.ProIcon
import com.arduia.expense.ui.design.ProIconGlyph
import com.arduia.expense.ui.design.ProInfoPill
import com.arduia.expense.ui.design.ProInfoPillTone
import com.arduia.expense.ui.design.ProPicturePicker
import com.arduia.expense.ui.design.ProPicturePickerSheet
import com.arduia.expense.ui.design.ProfileNameField
import com.arduia.expense.ui.design.proRippleClickable
import com.arduia.expense.ui.more.PROFILE_NAME_MAX
import com.arduia.expense.ui.more.ProfileAvatar
import com.arduia.expense.ui.more.ProfileEditorState
import com.arduia.expense.ui.more.ProfilePictureUi
import com.arduia.expense.ui.more.profileInitial
import com.arduia.expense.ui.preview.previewAccountSignedIn
import com.arduia.expense.ui.theme.ProArtboard
import com.arduia.expense.ui.theme.ProExpenseTheme
import kotlin.math.ceil
import com.arduia.expense.feature.onboarding.R as OnboardingR

/** Who the user is; the picture and the name are changed right here (REQ-MORE-3). */
@Composable
internal fun AccountHero(
    state: AccountUi,
    profile: ProfileEditorState,
    isFriendsView: Boolean,
    actions: ProfileActions,
) {
    Column(
        modifier = Modifier.fillMaxWidth(),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(ProExpenseTheme.dimensions.space8),
    ) {
        if (isFriendsView) {
            // A friend gets the initial or the avatar; a photo is not in the code.
            ProfileAvatar(name = state.name, picture = ProfilePictureUi(avatarIndex = state.picture.avatarIndex))
        } else {
            AccountPicture(state, profile, actions.onPicture)
        }
        if (profile.isNaming) {
            NameEditor(profile, actions)
        } else {
            NameRow(state.name, onEdit = actions.onEditName.takeIf { !isFriendsView })
            AccountTypePill(state.isSignedIn)
        }
    }
}

@Composable
private fun AccountPicture(
    state: AccountUi,
    profile: ProfileEditorState,
    onClick: () -> Unit,
) {
    ProAvatarEditSlot(
        contentDescription = stringResource(R.string.more_profile_picture_change),
        onClick = onClick,
        size = ProAvatarSize.Hero,
        busy = profile.processing,
        // One thing at a time: the name is saved or left first.
        enabled = !profile.isNaming && !profile.saving,
    ) {
        Box(contentAlignment = Alignment.BottomEnd) {
            ProfileAvatar(name = state.name, picture = profile.draftPicture ?: state.picture)
            if (!profile.isNaming) ProAvatarBadge()
        }
    }
}

/** The name with its pencil as one button; only the name where it is not edited, at the same height. */
@Composable
private fun NameRow(
    name: String,
    onEdit: (() -> Unit)?,
) {
    val dimens = ProExpenseTheme.dimensions
    val click =
        if (onEdit == null) {
            Modifier
        } else {
            Modifier
                .clip(ProExpenseTheme.shapes.tileSmall)
                .proRippleClickable(onClick = onEdit, role = Role.Button)
                .testTag("account-name-edit")
        }
    Row(
        modifier = click.heightIn(min = dimens.touchTargetMin).padding(horizontal = dimens.space12),
        horizontalArrangement = Arrangement.spacedBy(dimens.space8),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(Modifier.weight(1f, fill = false)) { AccountTitle(name) }
        if (onEdit != null) {
            ProIcon(
                glyph = ProIconGlyph.Edit,
                contentDescription = stringResource(R.string.account_edit_name),
                tint = ProExpenseTheme.colors.primaryText,
                size = dimens.iconFact,
            )
        }
    }
}

/** As wide as its longest line, so what stands beside a wrapped name stays next to it. */
@Composable
internal fun AccountTitle(name: String) {
    val lines = remember { arrayOfNulls<TextLayoutResult>(1) }
    Text(
        text = name.ifEmpty { stringResource(R.string.account_no_name) },
        style = ProExpenseTheme.typography.sheetTitle,
        color = ProExpenseTheme.colors.onSurface,
        textAlign = TextAlign.Center,
        onTextLayout = { lines[0] = it },
        modifier =
            Modifier.layout { measurable, constraints ->
                val text = measurable.measure(constraints)
                val widest = lines[0]?.widestLine()
                val width = widest?.let { ceil(it).toInt() }?.coerceIn(constraints.minWidth, text.width) ?: text.width
                layout(width, text.height) { text.place((width - text.width) / 2, 0) }
            },
    )
}

private fun TextLayoutResult.widestLine(): Float = (0 until lineCount).maxOf { getLineRight(it) - getLineLeft(it) }

@Composable
private fun AccountTypePill(isSignedIn: Boolean?) {
    isSignedIn?.let {
        ProInfoPill(
            text = stringResource(if (it) R.string.account_type_google else R.string.account_type_anonymous),
            tone = if (it) ProInfoPillTone.Info else ProInfoPillTone.Neutral,
        )
    }
}

@Composable
private fun NameEditor(
    profile: ProfileEditorState,
    actions: ProfileActions,
) {
    val dimens = ProExpenseTheme.dimensions
    Column(verticalArrangement = Arrangement.spacedBy(dimens.space8)) {
        ProfileNameField(
            value = profile.name,
            onValueChange = actions.onName,
            placeholder = stringResource(OnboardingR.string.profile_name_hint),
            modifier = Modifier.testTag("profile-name"),
            startsEditing = true,
            onDone = actions.onSaveName,
        )
        NameCaption(profile)
        ProButtonRow(Modifier.padding(top = dimens.space4)) {
            ProButton(
                text = stringResource(R.string.signout_cancel),
                onClick = actions.onCancelName,
                variant = ProButtonVariant.SecondaryAccent,
                enabled = !profile.saving,
                fillMaxWidth = true,
                modifier = Modifier.testTag("profile-cancel"),
            )
            ProButton(
                text = stringResource(R.string.more_profile_save),
                onClick = actions.onSaveName,
                enabled = profile.canSave,
                loading = profile.saving,
                fillMaxWidth = true,
                modifier = Modifier.testTag("profile-save"),
            )
        }
    }
}

@Composable
private fun NameCaption(profile: ProfileEditorState) {
    val colors = ProExpenseTheme.colors
    val typography = ProExpenseTheme.typography
    Row(horizontalArrangement = Arrangement.spacedBy(ProExpenseTheme.dimensions.space12)) {
        Text(
            text =
                stringResource(
                    if (profile.saveFailed) R.string.more_profile_save_failed else R.string.more_profile_name_helper,
                ),
            style = typography.caption,
            color = if (profile.saveFailed) colors.danger else colors.onSurfaceMuted,
            modifier = Modifier.weight(1f).semantics { liveRegion = LiveRegionMode.Polite },
        )
        Text(
            text = "${profile.name.length}/$PROFILE_NAME_MAX",
            style = typography.caption,
            color = colors.onSurfaceMuted,
        )
    }
}

@Composable
internal fun ProfilePictureSheet(
    state: ProfileEditorState,
    actions: ProfileActions,
) {
    ProPicturePickerSheet(
        visible = state.pickerOpen,
        title = stringResource(R.string.more_profile_picture_title),
        onClose = actions.onClosePicker,
    ) {
        ProPicturePicker(
            initial = profileInitial(state.name),
            selectedAvatar = state.picture.avatarIndex,
            photo = state.picture.photo,
            hasPicture = !state.picture.isEmpty,
            refused = state.photoRefused,
            onPickPhoto = actions.onPickPhoto,
            onPickAvatar = actions.onPickAvatar,
            onRemove = actions.onRemovePicture,
        )
    }
}

internal val previewProfile = ProfileEditorState(isOpen = true, isAccount = true, savedName = "Ken", name = "Ken")

@Composable
private fun HeroPreview(
    profile: ProfileEditorState = previewProfile,
    isFriendsView: Boolean = false,
) {
    ProExpenseTheme { AccountHero(previewAccountSignedIn, profile, isFriendsView, ProfileActions()) }
}

@Preview(name = "Hero — own view", widthDp = ProArtboard.PIXEL_9_PRO_WIDTH_DP, showBackground = true)
@Composable
private fun HeroOwnPreview() = HeroPreview()

@Preview(name = "Hero — friends' view", widthDp = ProArtboard.PIXEL_9_PRO_WIDTH_DP, showBackground = true)
@Composable
private fun HeroFriendsPreview() = HeroPreview(isFriendsView = true)

@Preview(name = "Hero — name open", widthDp = ProArtboard.PIXEL_9_PRO_WIDTH_DP, showBackground = true)
@Composable
private fun HeroNamingPreview() = HeroPreview(previewProfile.copy(isNaming = true, name = "Ken T"))

@Preview(name = "Hero — saving the name", widthDp = ProArtboard.PIXEL_9_PRO_WIDTH_DP, showBackground = true)
@Composable
private fun HeroSavingPreview() = HeroPreview(previewProfile.copy(isNaming = true, name = "Ken T", saving = true))

@Preview(name = "Hero — name not saved", widthDp = ProArtboard.PIXEL_9_PRO_WIDTH_DP, showBackground = true)
@Composable
private fun HeroFailedPreview() = HeroPreview(previewProfile.copy(isNaming = true, name = "Ken T", saveFailed = true))

@Preview(name = "Hero — preparing a photo", widthDp = ProArtboard.PIXEL_9_PRO_WIDTH_DP, showBackground = true)
@Composable
private fun HeroPhotoPreview() = HeroPreview(previewProfile.copy(processing = true))
