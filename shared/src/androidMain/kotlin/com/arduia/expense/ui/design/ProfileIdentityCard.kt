package com.arduia.expense.ui.design

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.tooling.preview.Preview
import com.arduia.expense.ui.theme.ProArtboard
import com.arduia.expense.ui.theme.ProExpenseTheme

/** Live preview of the user's profile during setup: picture, greeting and currency assemble as they are chosen. */
@Composable
fun ProfileIdentityCard(
    eyebrow: String,
    greeting: String,
    trackingLabel: String,
    modifier: Modifier = Modifier,
    picture: @Composable () -> Unit,
) {
    val colors = ProExpenseTheme.colors
    val dimens = ProExpenseTheme.dimensions
    val typography = ProExpenseTheme.typography
    val onCard = colors.onPrimary

    Row(
        modifier =
            modifier
                .fillMaxWidth()
                .proIdentityCardShadow(ProExpenseTheme.shapes.identityCard)
                .clip(ProExpenseTheme.shapes.identityCard)
                .background(Brush.linearGradient(listOf(colors.primaryDeep, colors.primary)))
                .padding(horizontal = dimens.space18, vertical = dimens.space18),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(dimens.space16),
    ) {
        picture()
        Column(verticalArrangement = Arrangement.spacedBy(dimens.space4)) {
            Text(
                text = eyebrow,
                style = typography.eyebrow,
                color = onCard.copy(alpha = 0.70f),
            )
            Text(
                text = greeting,
                style = typography.sheetTitle,
                color = onCard,
            )
            Text(
                text = trackingLabel,
                style = typography.caption,
                color = onCard.copy(alpha = 0.82f),
            )
        }
    }
}

/** The picture in the card, one control with its camera corner. Without a picture it is a white person icon. */
@Composable
fun ProfileCardPicture(
    contentDescription: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    avatarIndex: Int? = null,
    photo: ImageBitmap? = null,
    busy: Boolean = false,
    /** False while the picture may not be changed; the camera goes too. */
    enabled: Boolean = true,
) {
    val dimens = ProExpenseTheme.dimensions
    val onCard = ProExpenseTheme.colors.onPrimary
    ProAvatarEditSlot(
        contentDescription = contentDescription,
        onClick = onClick,
        modifier = modifier,
        size = ProAvatarSize.Card,
        busy = busy,
        busyColor = onCard,
        enabled = enabled,
    ) {
        Box {
            if (avatarIndex == null && photo == null) {
                Box(
                    modifier = Modifier.size(dimens.avatarCard).background(onCard.copy(alpha = 0.18f), CircleShape),
                    contentAlignment = Alignment.Center,
                ) {
                    ProIcon(ProIconGlyph.User, contentDescription = null, tint = onCard, size = dimens.avatarCard / 2)
                }
            } else {
                ProAvatar(initial = "", size = ProAvatarSize.Card, avatarIndex = avatarIndex, photo = photo)
            }
            if (enabled) {
                ProAvatarBadge(Modifier.align(Alignment.BottomEnd).offset(dimens.space4, dimens.space4), onColor = true)
            }
        }
    }
}

@Preview(widthDp = ProArtboard.PIXEL_9_PRO_WIDTH_DP, showBackground = true)
@Composable
private fun ProfileIdentityCardPreview() {
    ProExpenseTheme {
        Column(
            Modifier.padding(ProExpenseTheme.dimensions.screenPadding),
            verticalArrangement = Arrangement.spacedBy(ProExpenseTheme.dimensions.space16),
        ) {
            listOf(null, 1).forEach { avatar ->
                ProfileIdentityCard(
                    eyebrow = "YOUR PROFILE",
                    greeting = if (avatar == null) "Hi there" else "Hi, Maya",
                    trackingLabel = "Tracking in US Dollar · USD",
                ) {
                    ProfileCardPicture(contentDescription = "Your picture", onClick = {}, avatarIndex = avatar)
                }
            }
        }
    }
}
