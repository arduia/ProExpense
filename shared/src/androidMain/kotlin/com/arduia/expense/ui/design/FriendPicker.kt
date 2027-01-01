package com.arduia.expense.ui.design

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.arduia.expense.shared.R
import com.arduia.expense.ui.theme.ProArtboard
import com.arduia.expense.ui.theme.ProExpenseTheme

const val FRIEND_AVATAR_TILES = 24
private const val AVATAR_COLUMNS = 6

/**
 * The picture picker's content (REQ-PRD-3 R10): a Photo tile that opens the system photo picker,
 * 24 avatars and Remove picture. [photoFriendId] names the friend whose saved photo is the picture now, so the
 * tile shows it as chosen (R24). State in, events out; the host is a [ProBottomSheetHost].
 */
@Composable
fun ProPicturePicker(
    initial: String,
    selectedAvatar: Int?,
    photo: ImageBitmap?,
    hasPicture: Boolean,
    refused: Boolean,
    onPickPhoto: () -> Unit,
    onPickAvatar: (Int) -> Unit,
    onRemove: () -> Unit,
    modifier: Modifier = Modifier,
    photoFriendId: String? = null,
) {
    val isPhotoChosen = photo != null || photoFriendId != null
    val colors = ProExpenseTheme.colors
    val dimens = ProExpenseTheme.dimensions
    val typography = ProExpenseTheme.typography
    val ring = BorderStroke(2.dp, colors.primary)
    Column(modifier = modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(dimens.space12)) {
        Row(
            modifier =
                Modifier
                    .fillMaxWidth()
                    .heightIn(min = 56.dp)
                    .clip(ProExpenseTheme.shapes.tileSmall)
                    .border(if (isPhotoChosen) ring else BorderStroke(1.dp, colors.line), ProExpenseTheme.shapes.tileSmall)
                    .clickable(onClick = onPickPhoto)
                    .semantics {
                        role = Role.Button
                        selected = isPhotoChosen
                    }.testTag("picker-photo-tile")
                    .padding(dimens.space12),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(dimens.space12),
        ) {
            if (isPhotoChosen) {
                ProAvatar(
                    initial = initial,
                    size = ProAvatarSize.Row,
                    photo = photo,
                    photoFriendId = photoFriendId.takeIf { photo == null },
                )
            } else {
                Box(Modifier.size(dimens.avatarRow).clip(CircleShape).background(colors.primaryTint), contentAlignment = Alignment.Center) {
                    ProIcon(ProIconGlyph.Camera, null, tint = colors.onPrimaryTint)
                }
            }
            Text(stringResource(R.string.friend_picker_photo), style = typography.bodyMedium, color = colors.onSurface)
        }
        if (refused) {
            Text(stringResource(R.string.friend_photo_refused), style = typography.caption, color = colors.danger)
        }
        Text(stringResource(R.string.friend_picker_avatars), style = typography.eyebrow, color = colors.muted)
        (0 until FRIEND_AVATAR_TILES).chunked(AVATAR_COLUMNS).forEach { rowIndexes ->
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                rowIndexes.forEach { i ->
                    val isSelected = selectedAvatar == i && !isPhotoChosen
                    val label = stringResource(R.string.friend_picker_avatar_cd, i + 1)
                    Box(
                        modifier =
                            Modifier
                                .size(48.dp)
                                .clip(CircleShape)
                                .then(if (isSelected) Modifier.border(ring, CircleShape) else Modifier)
                                .clickable { onPickAvatar(i) }
                                .semantics {
                                    contentDescription = label
                                    role = Role.Button
                                    selected = isSelected
                                }.testTag("picker-avatar-$i"),
                        contentAlignment = Alignment.Center,
                    ) {
                        ProAvatar(initial = initial, size = ProAvatarSize.Row, avatarIndex = i)
                    }
                }
            }
        }
        if (hasPicture) {
            Text(
                text = stringResource(R.string.friend_picker_remove),
                style = typography.bodyMedium,
                color = colors.danger,
                modifier =
                    Modifier
                        .heightIn(min = 48.dp)
                        .clip(ProExpenseTheme.shapes.tileSmall)
                        .clickable(onClick = onRemove)
                        .padding(horizontal = dimens.space8, vertical = dimens.space12)
                        .testTag("picker-remove"),
            )
        }
    }
}

/** The picker in its sheet, shared by Your profile, the profile step and friends. */
@Composable
fun ProPicturePickerSheet(
    visible: Boolean,
    title: String,
    onClose: () -> Unit,
    picker: @Composable () -> Unit,
) {
    // On a small phone "Remove picture" would otherwise sit just out of sight below the avatars.
    ProBottomSheetHost(visible = visible, title = title, onClose = onClose, allowTall = true) {
        Column(Modifier.verticalScroll(rememberScrollState())) { picker() }
    }
}

@Preview(widthDp = ProArtboard.PIXEL_9_PRO_WIDTH_DP, showBackground = true)
@Composable
private fun ProPicturePickerPreview() {
    ProExpenseTheme {
        ProPicturePicker(
            initial = "M",
            selectedAvatar = 2,
            photo = null,
            hasPicture = true,
            refused = false,
            onPickPhoto = {},
            onPickAvatar = {},
            onRemove = {},
        )
    }
}

@Preview(name = "Picture — a friend's saved photo", widthDp = ProArtboard.PIXEL_9_PRO_WIDTH_DP, showBackground = true)
@Composable
private fun ProPicturePickerSavedPhotoPreview() {
    ProExpenseTheme {
        ProProvideFriendPhotos(FriendPhotoLoader { sampleCropPhoto() }) {
            ProPicturePicker(
                initial = "A",
                selectedAvatar = null,
                photo = null,
                hasPicture = true,
                refused = false,
                onPickPhoto = {},
                onPickAvatar = {},
                onRemove = {},
                photoFriendId = "f2",
            )
        }
    }
}
