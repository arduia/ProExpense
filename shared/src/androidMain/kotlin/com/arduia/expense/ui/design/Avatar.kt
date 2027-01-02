package com.arduia.expense.ui.design

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.produceState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.arduia.expense.ui.theme.ProExpenseTheme

/** The size ladder every friend picture uses (design-system delta, REQ-PRD-3 R11). */
enum class ProAvatarSize { Small, List, Row, Card, Slot, Hero }

/** Loads a friend's photo; provided once at the app root so every avatar shows the same picture. */
fun interface FriendPhotoLoader {
    suspend fun load(friendId: String): ImageBitmap?
}

val LocalFriendPhotoLoader = compositionLocalOf { FriendPhotoLoader { null } }

@Composable
fun ProProvideFriendPhotos(
    loader: FriendPhotoLoader,
    content: @Composable () -> Unit,
) {
    CompositionLocalProvider(LocalFriendPhotoLoader provides loader, content = content)
}

@Composable
private fun avatarDiameter(size: ProAvatarSize): Dp {
    val d = ProExpenseTheme.dimensions
    return when (size) {
        ProAvatarSize.Small -> d.avatarSmall
        ProAvatarSize.List -> d.avatarList
        ProAvatarSize.Row -> d.avatarRow
        ProAvatarSize.Card -> d.avatarCard
        ProAvatarSize.Slot -> d.avatarSlot
        ProAvatarSize.Hero -> d.avatarHero
    }
}

/**
 * One picture for a friend everywhere: their photo, a chosen avatar, or the initial. The initial also
 * shows while a photo loads or when it is missing (REQ-PRD-3 R11). Decorative — the name sits beside it.
 */
@Composable
fun ProAvatar(
    initial: String,
    modifier: Modifier = Modifier,
    size: ProAvatarSize = ProAvatarSize.List,
    avatarIndex: Int? = null,
    photoFriendId: String? = null,
    photoVersion: Long = 0L,
    photo: ImageBitmap? = null,
    // Grey for somebody who is not a friend.
    muted: Boolean = false,
) {
    val colors = ProExpenseTheme.colors
    val diameter = avatarDiameter(size)
    val loader = LocalFriendPhotoLoader.current
    val loaded by produceState(photo, loader, photoFriendId, photoVersion, photo) {
        value = photo ?: photoFriendId?.let { loader.load(it) }
    }
    val image = loaded
    val badge = if (muted) colors.surfaceInset else colors.primaryTint
    val letter = if (muted) colors.onSurfaceVariant else colors.onPrimaryTint
    val index = avatarIndex?.takeIf { it in 0 until AvatarIllustrationCount }
    Box(
        modifier = modifier.size(diameter).clip(CircleShape).clearAndSetSemantics { },
        contentAlignment = Alignment.Center,
    ) {
        when {
            image != null ->
                Image(
                    bitmap = image,
                    contentDescription = null,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize(),
                )
            index != null -> AvatarIllustration(index)
            else ->
                Box(
                    modifier = Modifier.fillMaxSize().background(badge),
                    contentAlignment = Alignment.Center,
                ) {
                    val style =
                        when (size) {
                            ProAvatarSize.Small, ProAvatarSize.List -> ProExpenseTheme.typography.bodySemiBold
                            else -> ProExpenseTheme.typography.sheetTitle
                        }
                    Text(text = initial, style = style, color = letter)
                }
        }
    }
}

/** The tappable picture with a camera badge that opens the picker; [busy] shows a ring while a photo is processed. */
@Composable
fun ProAvatarEditSlot(
    contentDescription: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    size: ProAvatarSize = ProAvatarSize.Slot,
    busy: Boolean = false,
    busyColor: Color = ProExpenseTheme.colors.primary,
    enabled: Boolean = true,
    avatar: @Composable () -> Unit,
) {
    val diameter = avatarDiameter(size)
    Box(modifier = modifier.size(diameter), contentAlignment = Alignment.Center) {
        // The label below speaks for the picture.
        Box(Modifier.clearAndSetSemantics {}) { avatar() }
        if (busy) {
            CircularProgressIndicator(
                modifier = Modifier.size(diameter),
                color = busyColor,
                strokeWidth = 3.dp,
            )
        }
        // On top, so the round press area does not cut the badge at the picture's edge.
        Box(
            modifier =
                Modifier
                    .matchParentSize()
                    .semantics { this.contentDescription = contentDescription }
                    .testTag("friend-picture-slot")
                    .clip(CircleShape)
                    .clickable(enabled = enabled, role = Role.Button, onClick = onClick),
        )
    }
}

/** The corner of an editable picture: a camera, or a pencil where more than the picture is edited; [onColor] is its
 * white form for a coloured card. */
@Composable
fun ProAvatarBadge(
    modifier: Modifier = Modifier,
    onColor: Boolean = false,
    glyph: ProIconGlyph = ProIconGlyph.Camera,
) {
    val colors = ProExpenseTheme.colors
    val size = ProExpenseTheme.dimensions.iconNav
    val fill = if (onColor) colors.onPrimary else colors.primary
    val ink = if (onColor) colors.primaryDeep else colors.onPrimary
    Box(
        modifier =
            modifier
                .size(size)
                .clip(CircleShape)
                .background(fill)
                .border(2.dp, if (onColor) colors.primary else colors.surface, CircleShape),
        contentAlignment = Alignment.Center,
    ) {
        ProIcon(glyph, null, tint = ink, size = size * 0.56f)
    }
}
