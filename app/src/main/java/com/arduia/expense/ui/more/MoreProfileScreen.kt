package com.arduia.expense.ui.more

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import com.arduia.expense.R
import com.arduia.expense.data.GoogleProfileState
import com.arduia.expense.feature.onboarding.ui.GoogleProfileSheet
import com.arduia.expense.feature.onboarding.ui.GoogleProfileUi
import com.arduia.expense.feature.sync.DriveLine
import com.arduia.expense.feature.sync.GoogleDriveUiState
import com.arduia.expense.ui.design.PictureCropActions
import com.arduia.expense.ui.design.PictureCropUi
import com.arduia.expense.ui.design.ProAvatarBadge
import com.arduia.expense.ui.design.ProAvatarEditSlot
import com.arduia.expense.ui.design.ProAvatarSize
import com.arduia.expense.ui.design.ProButton
import com.arduia.expense.ui.design.ProButtonSize
import com.arduia.expense.ui.design.ProFlatHeader
import com.arduia.expense.ui.design.ProPictureCropHost
import com.arduia.expense.ui.design.ProPicturePicker
import com.arduia.expense.ui.design.ProPicturePickerSheet
import com.arduia.expense.ui.design.ProfileNameField
import com.arduia.expense.ui.design.defaultCurrencyOptions
import com.arduia.expense.ui.design.sampleCropPhoto
import com.arduia.expense.ui.theme.ProArtboard
import com.arduia.expense.ui.theme.ProExpenseTheme
import com.arduia.expense.feature.onboarding.R as OnboardingR

class ProfileActions(
    val onName: (String) -> Unit,
    val onPicture: () -> Unit,
    val onPickPhoto: () -> Unit,
    val onPickAvatar: (Int) -> Unit,
    val onRemovePicture: () -> Unit,
    val onClosePicker: () -> Unit,
    val onSave: () -> Unit,
    val onBack: () -> Unit,
    val onEditName: () -> Unit = {},
    val crop: PictureCropActions = PictureCropActions(),
) {
    companion object {
        val None = ProfileActions({}, {}, {}, {}, {}, {}, {}, {})
    }
}

/** More → corner: the name and picture the app knows the user by (REQ-MORE-3). */
@Composable
fun MoreProfileScreen(
    state: ProfileEditorState,
    currencyCode: String,
    actions: ProfileActions,
    modifier: Modifier = Modifier,
    google: GoogleProfileUi = GoogleProfileUi(),
    drive: GoogleDriveUiState = GoogleDriveUiState.Unavailable,
    onOpenDrive: () -> Unit = {},
) {
    val colors = ProExpenseTheme.colors
    val dimens = ProExpenseTheme.dimensions
    Box(modifier.fillMaxSize()) {
        Column(
            modifier =
                Modifier
                    .fillMaxSize()
                    .background(colors.paper)
                    .statusBarsPadding()
                    .navigationBarsPadding()
                    .imePadding(),
        ) {
            ProFlatHeader(title = stringResource(R.string.more_profile_title), onBack = actions.onBack)
            Column(
                modifier =
                    Modifier
                        .weight(1f)
                        .fillMaxWidth()
                        .verticalScroll(rememberScrollState())
                        .padding(horizontal = dimens.screenPadding, vertical = dimens.space20),
                verticalArrangement = Arrangement.spacedBy(dimens.space24),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                ProfileHero(state, currencyCode, actions.onPicture)
                val isSignedIn = google.state is GoogleProfileState.SignedIn || drive is GoogleDriveUiState.SignedIn
                ProfileNameSection(state.name, state.isNameLocked(isSignedIn), actions)
                ProfileGoogleSection(google, drive, onOpenDrive)
            }
            ProfileSaveBar(state, actions.onSave)
        }
        // After the header: the newest back handler answers first, so back closes the sheet (R6).
        ProfilePictureSheet(state, actions)
        GoogleProfileSheet(google)
        ProPictureCropHost(state.crop, actions.crop)
    }
}

@Composable
private fun ProfileHero(
    state: ProfileEditorState,
    currencyCode: String,
    onPicture: () -> Unit,
) {
    val colors = ProExpenseTheme.colors
    val typography = ProExpenseTheme.typography
    val name = state.name.trim()
    val currency = defaultCurrencyOptions.firstOrNull { it.code == currencyCode }?.label ?: currencyCode
    Column(
        modifier = Modifier.fillMaxWidth(),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(ProExpenseTheme.dimensions.space4),
    ) {
        ProAvatarEditSlot(
            contentDescription = stringResource(R.string.more_profile_picture_change),
            onClick = onPicture,
            size = ProAvatarSize.Hero,
            busy = state.processing,
            modifier = Modifier.padding(bottom = ProExpenseTheme.dimensions.space8),
        ) {
            Box(contentAlignment = Alignment.BottomEnd) {
                ProfileAvatar(name = name, picture = state.picture)
                ProAvatarBadge()
            }
        }
        Text(
            text =
                if (name.isEmpty()) {
                    stringResource(OnboardingR.string.profile_identity_greeting_empty)
                } else {
                    stringResource(OnboardingR.string.profile_identity_greeting, name)
                },
            style = typography.sheetTitle,
            color = colors.onSurface,
            textAlign = TextAlign.Center,
        )
        Text(
            text = stringResource(OnboardingR.string.profile_identity_tracking, currency, currencyCode),
            style = typography.caption,
            color = colors.onSurfaceMuted,
            textAlign = TextAlign.Center,
        )
    }
}

@Composable
private fun ProfileNameSection(
    name: String,
    isLocked: Boolean,
    actions: ProfileActions,
) {
    val colors = ProExpenseTheme.colors
    val typography = ProExpenseTheme.typography
    Column(verticalArrangement = Arrangement.spacedBy(ProExpenseTheme.dimensions.space8)) {
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            Text(
                text = stringResource(OnboardingR.string.profile_name_label),
                style = typography.eyebrow,
                color = colors.primaryText,
            )
            Text(text = "${name.length}/$PROFILE_NAME_MAX", style = typography.caption, color = colors.muted)
        }
        ProfileNameField(
            value = name,
            onValueChange = actions.onName,
            placeholder = stringResource(OnboardingR.string.profile_name_hint),
            modifier = Modifier.testTag("profile-name"),
            locked = isLocked,
            onUnlock = actions.onEditName,
        )
        Text(
            text = stringResource(R.string.more_profile_name_helper),
            style = typography.caption,
            color = colors.onSurfaceMuted,
        )
    }
}

@Composable
private fun ProfileSaveBar(
    state: ProfileEditorState,
    onSave: () -> Unit,
) {
    val dimens = ProExpenseTheme.dimensions
    Column(
        modifier =
            Modifier
                .padding(horizontal = dimens.screenPadding)
                .padding(top = dimens.space8, bottom = dimens.space16),
        verticalArrangement = Arrangement.spacedBy(dimens.space8),
    ) {
        if (state.saveFailed) {
            Text(
                text = stringResource(R.string.more_profile_save_failed),
                style = ProExpenseTheme.typography.caption,
                color = ProExpenseTheme.colors.danger,
                modifier = Modifier.semantics { liveRegion = LiveRegionMode.Polite },
            )
        }
        ProButton(
            text = stringResource(R.string.more_profile_save),
            onClick = onSave,
            enabled = state.canSave,
            loading = state.saving,
            size = ProButtonSize.Lg,
            fillMaxWidth = true,
            modifier = Modifier.testTag("profile-save"),
        )
    }
}

@Composable
private fun ProfilePictureSheet(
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

@Composable
private fun ProfilePreviewHost(
    state: ProfileEditorState,
    darkTheme: Boolean = false,
    drive: GoogleDriveUiState = GoogleDriveUiState.Unavailable,
) {
    ProExpenseTheme(darkTheme = darkTheme) {
        MoreProfileScreen(state = state, currencyCode = "USD", actions = ProfileActions.None, drive = drive)
    }
}

internal val previewProfileOpened =
    ProfileEditorState(
        isOpen = true,
        savedName = "Maya",
        name = "Maya",
        savedPicture = ProfilePictureUi(avatarIndex = 2),
    )

@Preview(
    name = "Profile — opened",
    widthDp = ProArtboard.PIXEL_9_PRO_WIDTH_DP,
    heightDp = ProArtboard.PIXEL_9_PRO_HEIGHT_DP,
)
@Composable
private fun ProfileOpenedPreview() = ProfilePreviewHost(previewProfileOpened)

@Preview(
    name = "Profile — editing",
    widthDp = ProArtboard.PIXEL_9_PRO_WIDTH_DP,
    heightDp = ProArtboard.PIXEL_9_PRO_HEIGHT_DP,
)
@Composable
private fun ProfileEditingPreview() = ProfilePreviewHost(previewProfileOpened.copy(name = "Maya T"))

@Preview(
    name = "Profile — no name",
    widthDp = ProArtboard.PIXEL_9_PRO_WIDTH_DP,
    heightDp = ProArtboard.PIXEL_9_PRO_HEIGHT_DP,
)
@Composable
private fun ProfileNoNamePreview() = ProfilePreviewHost(ProfileEditorState(isOpen = true))

@Preview(
    name = "Profile — preparing photo",
    widthDp = ProArtboard.PIXEL_9_PRO_WIDTH_DP,
    heightDp = ProArtboard.PIXEL_9_PRO_HEIGHT_DP,
)
@Composable
private fun ProfileProcessingPreview() = ProfilePreviewHost(previewProfileOpened.copy(processing = true))

@Preview(
    name = "Profile — saving",
    widthDp = ProArtboard.PIXEL_9_PRO_WIDTH_DP,
    heightDp = ProArtboard.PIXEL_9_PRO_HEIGHT_DP,
)
@Composable
private fun ProfileSavingPreview() = ProfilePreviewHost(previewProfileOpened.copy(name = "Maya T", saving = true))

@Preview(
    name = "Profile — save failed (dark)",
    widthDp = ProArtboard.PIXEL_9_PRO_WIDTH_DP,
    heightDp = ProArtboard.PIXEL_9_PRO_HEIGHT_DP,
)
@Composable
private fun ProfileFailedPreview() =
    ProfilePreviewHost(
        state = previewProfileOpened.copy(name = "Maya T", saveFailed = true),
        darkTheme = true,
    )

@Preview(
    name = "Profile — picture sheet",
    widthDp = ProArtboard.PIXEL_9_PRO_WIDTH_DP,
    heightDp = ProArtboard.PIXEL_9_PRO_HEIGHT_DP,
)
@Composable
private fun ProfilePicturePreview() = ProfilePreviewHost(previewProfileOpened.copy(pickerOpen = true))

@Preview(
    name = "Profile — photo refused",
    widthDp = ProArtboard.PIXEL_9_PRO_WIDTH_DP,
    heightDp = ProArtboard.PIXEL_9_PRO_HEIGHT_DP,
)
@Composable
private fun ProfileRefusedPreview() =
    ProfilePreviewHost(
        state = previewProfileOpened.copy(pickerOpen = true, photoRefused = true),
    )

@Preview(
    name = "Profile — Google account",
    widthDp = ProArtboard.PIXEL_9_PRO_WIDTH_DP,
    heightDp = ProArtboard.PIXEL_9_PRO_HEIGHT_DP,
)
@Composable
private fun ProfileGooglePreview() {
    ProfilePreviewHost(state = previewProfileOpened, drive = previewDrive(DriveLine.DONE))
}

@Preview(
    name = "Profile — cropping a photo",
    widthDp = ProArtboard.PIXEL_9_PRO_WIDTH_DP,
    heightDp = ProArtboard.PIXEL_9_PRO_HEIGHT_DP,
)
@Composable
private fun ProfileCropPreview() {
    ProfilePreviewHost(previewProfileOpened.copy(pickerOpen = true, crop = PictureCropUi(sampleCropPhoto())))
}
