package com.arduia.expense.feature.onboarding.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import com.arduia.expense.data.GoogleProfileState
import com.arduia.expense.data.ProfileCopyStatus
import com.arduia.expense.feature.onboarding.R
import com.arduia.expense.ui.design.CurrencyOption
import com.arduia.expense.ui.design.CurrencyPickerContent
import com.arduia.expense.ui.design.PictureCropActions
import com.arduia.expense.ui.design.PictureCropUi
import com.arduia.expense.ui.design.ProBottomSheetHost
import com.arduia.expense.ui.design.ProButton
import com.arduia.expense.ui.design.ProButtonSize
import com.arduia.expense.ui.design.ProFlatHeader
import com.arduia.expense.ui.design.ProIcon
import com.arduia.expense.ui.design.ProIconGlyph
import com.arduia.expense.ui.design.ProPictureCropHost
import com.arduia.expense.ui.design.ProPicturePicker
import com.arduia.expense.ui.design.ProPicturePickerSheet
import com.arduia.expense.ui.design.ProSectionHeader
import com.arduia.expense.ui.design.ProSectionHeaderCount
import com.arduia.expense.ui.design.ProfileCardPicture
import com.arduia.expense.ui.design.ProfileCurrencyRow
import com.arduia.expense.ui.design.ProfileIdentityCard
import com.arduia.expense.ui.design.ProfileNameField
import com.arduia.expense.ui.design.SearchField
import com.arduia.expense.ui.design.defaultCurrencyOptions
import com.arduia.expense.ui.design.proClickable
import com.arduia.expense.ui.design.verticalFadingEdge
import com.arduia.expense.ui.theme.ProArtboard
import com.arduia.expense.ui.theme.ProExpenseTheme

private const val CURRENCY_QUICK_PICKS = 4

/** The picture being set up. The app owns the picker and the photo; this step only draws them. */
@Immutable
data class ProfileSetupPicture(
    val avatarIndex: Int? = null,
    val photo: ImageBitmap? = null,
    val processing: Boolean = false,
    val pickerOpen: Boolean = false,
    val refused: Boolean = false,
    val crop: PictureCropUi? = null,
) {
    val isEmpty: Boolean get() = avatarIndex == null && photo == null
}

data class ProfileSetupState(
    val name: String = "",
    val nameLocked: Boolean = false,
    val picture: ProfileSetupPicture = ProfileSetupPicture(),
    val google: GoogleProfileUi = GoogleProfileUi(),
    val selectedCurrencyCode: String = "USD",
    val showCurrencySheet: Boolean = false,
    val currencySearchQuery: String = "",
) {
    /** Name and picture are on their way from Google, so they are not edited or saved meanwhile. */
    val isProfileComing: Boolean get() = (google.state as? GoogleProfileState.SignedIn)?.profileComing == true

    // A photo still being prepared would be left out of the profile.
    val canStartTracking: Boolean get() = !picture.processing && !isProfileComing
}

class ProfileSetupActions(
    val onNameChange: (String) -> Unit = {},
    val onOpenPicker: () -> Unit = {},
    val onClosePicker: () -> Unit = {},
    val onPickPhoto: () -> Unit = {},
    val onPickAvatar: (Int) -> Unit = {},
    val onRemovePicture: () -> Unit = {},
    val onEditName: () -> Unit = {},
    val crop: PictureCropActions = PictureCropActions(),
    val onCurrencySelected: (String) -> Unit = {},
    val onOpenCurrencySheet: () -> Unit = {},
    val onCloseCurrencySheet: () -> Unit = {},
    val onCurrencySearchChange: (String) -> Unit = {},
    val onStartTracking: () -> Unit = {},
    val onBack: () -> Unit = {},
)

@Composable
fun ProfileSetupScreenContent(
    state: ProfileSetupState,
    actions: ProfileSetupActions,
    modifier: Modifier = Modifier,
    currencyOptions: List<CurrencyOption> = defaultCurrencyOptions,
) {
    val colors = ProExpenseTheme.colors
    val dimens = ProExpenseTheme.dimensions
    val typography = ProExpenseTheme.typography

    // The four most common currencies, but always surface the selected one so it can stay checked.
    val quickPicks =
        remember(currencyOptions, state.selectedCurrencyCode) {
            val base = currencyOptions.take(CURRENCY_QUICK_PICKS).toMutableList()
            if (base.none { it.code == state.selectedCurrencyCode }) {
                currencyOptions.firstOrNull { it.code == state.selectedCurrencyCode }?.let { picked ->
                    if (base.isNotEmpty()) base[base.lastIndex] = picked
                }
            }
            base.toList()
        }

    Box(modifier = modifier.fillMaxSize()) {
        Column(
            modifier =
                Modifier
                    .fillMaxSize()
                    .background(colors.paper)
                    .statusBarsPadding()
                    .navigationBarsPadding(),
        ) {
            // Before the sheets and the crop page, whose own back handling then comes first (R36).
            ProFlatHeader(title = stringResource(R.string.profile_setup_title), onBack = actions.onBack)
            val scroll = rememberScrollState()
            Column(
                modifier =
                    Modifier
                        .weight(1f)
                        .fillMaxWidth()
                        .verticalFadingEdge(scroll)
                        .verticalScroll(scroll)
                        .padding(horizontal = dimens.screenPadding)
                        .padding(vertical = dimens.space12),
                verticalArrangement = Arrangement.spacedBy(dimens.space16),
            ) {
                Text(
                    text = stringResource(R.string.profile_setup_description),
                    style = typography.body,
                    color = colors.onSurfaceVariant,
                )

                SetupIdentityCard(state, currencyOptions, actions.onOpenPicker)
                GoogleProfileCard(state.google)

                Column(verticalArrangement = Arrangement.spacedBy(dimens.space8)) {
                    Text(
                        text = stringResource(R.string.profile_name_label),
                        style = typography.eyebrow,
                        color = colors.primaryText,
                    )
                    ProfileNameField(
                        value = state.name,
                        onValueChange = actions.onNameChange,
                        placeholder = stringResource(R.string.profile_name_hint_optional),
                        locked = state.nameLocked || state.isProfileComing,
                        onUnlock = actions.onEditName.takeUnless { state.isProfileComing },
                    )
                }

                Column(verticalArrangement = Arrangement.spacedBy(dimens.space12)) {
                    ProSectionHeader(
                        label = stringResource(R.string.profile_currency_label),
                        labelColor = colors.primaryText,
                        trailing = { ProSectionHeaderCount(stringResource(R.string.profile_currency_hint)) },
                    )
                    CurrencyQuickGrid(
                        options = quickPicks,
                        selectedCode = state.selectedCurrencyCode,
                        onSelected = actions.onCurrencySelected,
                    )
                    MoreCurrenciesButton(
                        text = stringResource(R.string.profile_more_currencies),
                        onClick = actions.onOpenCurrencySheet,
                    )
                }
            }

            Text(
                text = stringResource(R.string.profile_setup_later),
                style = typography.caption,
                color = colors.onSurfaceMuted,
                textAlign = TextAlign.Center,
                modifier =
                    Modifier
                        .fillMaxWidth()
                        .padding(horizontal = dimens.screenPadding)
                        .padding(top = dimens.space8),
            )
            ProButton(
                text = stringResource(R.string.start_tracking),
                onClick = actions.onStartTracking,
                size = ProButtonSize.Lg,
                enabled = state.canStartTracking,
                fillMaxWidth = true,
                modifier =
                    Modifier
                        .padding(horizontal = dimens.screenPadding)
                        .padding(top = dimens.space12, bottom = dimens.space20),
            )
        }
        CurrencySheet(state, actions, currencyOptions)
        PictureSheet(state, actions)
        GoogleProfileSheet(state.google)
        ProPictureCropHost(state.picture.crop, actions.crop)
    }
}

@Composable
private fun SetupIdentityCard(
    state: ProfileSetupState,
    currencyOptions: List<CurrencyOption>,
    onPicture: () -> Unit,
) {
    val name = state.name.trim()
    val code = state.selectedCurrencyCode
    val picture = state.picture
    ProfileIdentityCard(
        greeting =
            if (name.isEmpty()) {
                stringResource(R.string.profile_identity_greeting_empty)
            } else {
                stringResource(R.string.profile_identity_greeting, name)
            },
        trackingLabel =
            stringResource(
                R.string.profile_identity_tracking,
                currencyOptions.firstOrNull { it.code == code }?.label ?: code,
                code,
            ),
    ) {
        ProfileCardPicture(
            contentDescription =
                stringResource(if (picture.isEmpty) R.string.profile_picture_add else R.string.profile_picture_change),
            onClick = onPicture,
            avatarIndex = picture.avatarIndex,
            photo = picture.photo,
            busy = picture.processing,
            enabled = !state.isProfileComing,
        )
    }
}

@Composable
private fun PictureSheet(
    state: ProfileSetupState,
    actions: ProfileSetupActions,
) {
    val picture = state.picture
    ProPicturePickerSheet(
        visible = picture.pickerOpen && !state.isProfileComing,
        title = stringResource(R.string.profile_picture_title),
        onClose = actions.onClosePicker,
    ) {
        ProPicturePicker(
            initial = "",
            selectedAvatar = picture.avatarIndex,
            photo = picture.photo,
            hasPicture = !picture.isEmpty,
            refused = picture.refused,
            onPickPhoto = actions.onPickPhoto,
            onPickAvatar = actions.onPickAvatar,
            onRemove = actions.onRemovePicture,
        )
    }
}

@Composable
private fun CurrencySheet(
    state: ProfileSetupState,
    actions: ProfileSetupActions,
    currencyOptions: List<CurrencyOption>,
) {
    ProBottomSheetHost(
        visible = state.showCurrencySheet,
        title = stringResource(R.string.currency_picker_title),
        onClose = actions.onCloseCurrencySheet,
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            SearchField(
                value = state.currencySearchQuery,
                onValueChange = actions.onCurrencySearchChange,
                placeholder = stringResource(R.string.search_currency_placeholder),
                modifier = Modifier.fillMaxWidth().padding(bottom = ProExpenseTheme.dimensions.space12),
            )
            val filtered =
                currencyOptions.filter { option ->
                    state.currencySearchQuery.isBlank() ||
                        option.code.contains(state.currencySearchQuery, ignoreCase = true) ||
                        option.label.contains(state.currencySearchQuery, ignoreCase = true)
                }
            CurrencyPickerContent(
                options = filtered,
                selectedCode = state.selectedCurrencyCode,
                onSelected = { code ->
                    actions.onCurrencySelected(code)
                    actions.onCloseCurrencySheet()
                },
            )
        }
    }
}

@Composable
private fun CurrencyQuickGrid(
    options: List<CurrencyOption>,
    selectedCode: String,
    onSelected: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    val dimens = ProExpenseTheme.dimensions
    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(dimens.space10),
    ) {
        options.chunked(2).forEach { rowItems ->
            Row(
                modifier = Modifier.height(IntrinsicSize.Max),
                horizontalArrangement = Arrangement.spacedBy(dimens.space10),
            ) {
                rowItems.forEach { option ->
                    ProfileCurrencyRow(
                        code = option.code,
                        label = option.label,
                        selected = option.code == selectedCode,
                        onClick = { onSelected(option.code) },
                        modifier = Modifier.weight(1f).fillMaxHeight(),
                    )
                }
                if (rowItems.size == 1) {
                    Spacer(modifier = Modifier.weight(1f))
                }
            }
        }
    }
}

@Composable
private fun MoreCurrenciesButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = ProExpenseTheme.colors
    val dimens = ProExpenseTheme.dimensions
    val typography = ProExpenseTheme.typography
    val shape = ProExpenseTheme.shapes.searchField
    val strokeWidth = dimens.buttonBorderWidth
    val cornerRadius = dimens.tileRadius
    val dashOn = dimens.space8
    val dashOff = dimens.space6
    val borderColor = colors.lineStrong

    Row(
        modifier =
            modifier
                .fillMaxWidth()
                .clip(shape)
                .drawBehind {
                    val sw = strokeWidth.toPx()
                    val r = cornerRadius.toPx()
                    drawRoundRect(
                        color = borderColor,
                        topLeft = Offset(sw / 2f, sw / 2f),
                        size = Size(size.width - sw, size.height - sw),
                        cornerRadius = CornerRadius(r, r),
                        style =
                            Stroke(
                                width = sw,
                                pathEffect =
                                    PathEffect.dashPathEffect(
                                        floatArrayOf(dashOn.toPx(), dashOff.toPx()),
                                        0f,
                                    ),
                            ),
                    )
                }.proClickable(onClick = onClick, shape = shape)
                .padding(horizontal = dimens.space14, vertical = dimens.space14),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(dimens.space8, Alignment.CenterHorizontally),
    ) {
        ProIcon(
            glyph = ProIconGlyph.Search,
            contentDescription = null,
            tint = colors.primary,
            size = dimens.iconInline,
        )
        Text(text = text, style = typography.bodySemiBold, color = colors.primaryText)
    }
}

private fun previewSignedIn(
    copy: ProfileCopyStatus,
    records: ProfileCopyStatus = copy,
): GoogleProfileUi {
    val state = GoogleProfileState.SignedIn("maya@example.com", copy, records)
    return GoogleProfileUi(state)
}

@Composable
private fun ProfileSetupPreviewHost(state: ProfileSetupState) {
    ProExpenseTheme {
        ProfileSetupScreenContent(state = state, actions = ProfileSetupActions())
    }
}

@Preview(
    name = "Profile setup — start",
    widthDp = ProArtboard.PIXEL_9_PRO_WIDTH_DP,
    heightDp = ProArtboard.PIXEL_9_PRO_HEIGHT_DP,
    showBackground = true,
)
@Composable
private fun ProfileSetupStartPreview() =
    ProfileSetupPreviewHost(ProfileSetupState(google = GoogleProfileUi(GoogleProfileState.SignedOut())))

@Preview(
    name = "Profile setup — without Google",
    widthDp = ProArtboard.PIXEL_9_PRO_WIDTH_DP,
    heightDp = ProArtboard.PIXEL_9_PRO_HEIGHT_DP,
    showBackground = true,
)
@Composable
private fun ProfileSetupHiddenPreview() = ProfileSetupPreviewHost(ProfileSetupState(selectedCurrencyCode = "EUR"))

@Preview(
    name = "Profile setup — avatar",
    widthDp = ProArtboard.PIXEL_9_PRO_WIDTH_DP,
    heightDp = ProArtboard.PIXEL_9_PRO_HEIGHT_DP,
    showBackground = true,
)
@Composable
private fun ProfileSetupAvatarPreview() =
    ProfileSetupPreviewHost(ProfileSetupState(name = "Maya", picture = ProfileSetupPicture(avatarIndex = 4)))

@Preview(
    name = "Profile setup — looking for the profile",
    widthDp = ProArtboard.PIXEL_9_PRO_WIDTH_DP,
    heightDp = ProArtboard.PIXEL_9_PRO_HEIGHT_DP,
    showBackground = true,
)
@Composable
private fun ProfileSetupCheckingPreview() =
    ProfileSetupPreviewHost(ProfileSetupState(name = "Maya", google = previewSignedIn(ProfileCopyStatus.CHECKING)))

@Preview(
    name = "Profile setup — data is back",
    widthDp = ProArtboard.PIXEL_9_PRO_WIDTH_DP,
    heightDp = ProArtboard.PIXEL_9_PRO_HEIGHT_DP,
    showBackground = true,
)
@Composable
private fun ProfileSetupRestoredPreview() =
    ProfileSetupPreviewHost(
        ProfileSetupState(name = "Maya", nameLocked = true, google = previewSignedIn(ProfileCopyStatus.RESTORED)),
    )

@Preview(
    name = "Profile setup — no Drive access",
    widthDp = ProArtboard.PIXEL_9_PRO_WIDTH_DP,
    heightDp = ProArtboard.PIXEL_9_PRO_HEIGHT_DP,
    showBackground = true,
)
@Composable
private fun ProfileSetupNoAccessPreview() {
    val google = previewSignedIn(ProfileCopyStatus.NEEDS_PERMISSION)
    ProfileSetupPreviewHost(ProfileSetupState(name = "Maya", google = google))
}

@Preview(
    name = "Profile setup — picture sheet",
    widthDp = ProArtboard.PIXEL_9_PRO_WIDTH_DP,
    heightDp = ProArtboard.PIXEL_9_PRO_HEIGHT_DP,
    showBackground = true,
)
@Composable
private fun ProfileSetupPicturePreview() {
    ProfileSetupPreviewHost(ProfileSetupState(picture = ProfileSetupPicture(pickerOpen = true)))
}

@Preview(
    name = "Profile setup — currency sheet",
    widthDp = ProArtboard.PIXEL_9_PRO_WIDTH_DP,
    heightDp = ProArtboard.PIXEL_9_PRO_HEIGHT_DP,
    showBackground = true,
)
@Composable
private fun ProfileSetupCurrencySheetPreview() = ProfileSetupPreviewHost(ProfileSetupState(showCurrencySheet = true))

@Preview(
    name = "Profile setup — records coming back",
    widthDp = ProArtboard.PIXEL_9_PRO_WIDTH_DP,
    heightDp = ProArtboard.PIXEL_9_PRO_HEIGHT_DP,
    showBackground = true,
)
@Composable
private fun ProfileSetupRecordsPreview() {
    val google = previewSignedIn(ProfileCopyStatus.RESTORED, records = ProfileCopyStatus.CHECKING)
    ProfileSetupPreviewHost(ProfileSetupState(name = "Maya", nameLocked = true, google = google))
}
