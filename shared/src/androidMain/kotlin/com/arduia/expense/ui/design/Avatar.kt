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
enum class ProAvatarSize { Small, List, Row, Slot, Hero }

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

private val AvatarHues =
    listOf(
        Color(0xFF0277BD),
        Color(0xFF2E7D32),
        Color(0xFFC2185B),
        Color(0xFF6A1B9A),
        Color(0xFFEF6C00),
        Color(0xFF00838F),
        Color(0xFF5D4037),
        Color(0xFF3949AB),
    )

private val AvatarGlyphs =
    listOf(
        ProIconGlyph.CatPet,
        ProIconGlyph.CatCoffee,
        ProIconGlyph.CatFood,
        ProIconGlyph.CatTravel,
        ProIconGlyph.CatFitness,
        ProIconGlyph.CatGift,
        ProIconGlyph.CatEducation,
        ProIconGlyph.CatHome,
        ProIconGlyph.CatBeauty,
        ProIconGlyph.CatEntertainment,
        ProIconGlyph.CatShopping,
        ProIconGlyph.CatTransport,
        ProIconGlyph.Sparkle,
        ProIconGlyph.User,
        ProIconGlyph.Bell,
        ProIconGlyph.Globe,
        ProIconGlyph.Sun,
        ProIconGlyph.Moon,
        ProIconGlyph.CatSavings,
        ProIconGlyph.CatFamily,
        ProIconGlyph.CatHealth,
        ProIconGlyph.CatSalary,
        ProIconGlyph.FeatEvents,
        ProIconGlyph.At,
    )

@Composable
private fun avatarDiameter(size: ProAvatarSize): Dp {
    val d = ProExpenseTheme.dimensions
    return when (size) {
        ProAvatarSize.Small -> d.avatarSmall
        ProAvatarSize.List -> d.avatarList
        ProAvatarSize.Row -> d.avatarRow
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
) {
    val colors = ProExpenseTheme.colors
    val diameter = avatarDiameter(size)
    val loader = LocalFriendPhotoLoader.current
    val loaded by produceState(photo, photoFriendId, photoVersion, photo) {
        value = photo ?: photoFriendId?.let { loader.load(it) }
    }
    val image = loaded
    val index = avatarIndex?.takeIf { it in AvatarGlyphs.indices }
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
            index != null -> {
                val hue = AvatarHues[index % AvatarHues.size]
                Box(Modifier.fillMaxSize().background(hue.copy(alpha = 0.18f)), contentAlignment = Alignment.Center) {
                    ProIcon(AvatarGlyphs[index], null, tint = hue, size = diameter * 0.5f)
                }
            }
            else ->
                Box(Modifier.fillMaxSize().background(colors.primaryTint), contentAlignment = Alignment.Center) {
                    val style =
                        when (size) {
                            ProAvatarSize.Small, ProAvatarSize.List -> ProExpenseTheme.typography.bodySemiBold
                            else -> ProExpenseTheme.typography.sheetTitle
                        }
                    Text(text = initial, style = style, color = colors.onPrimaryTint)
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
    avatar: @Composable () -> Unit,
) {
    val colors = ProExpenseTheme.colors
    val diameter = avatarDiameter(size)
    Box(
        modifier =
            modifier
                .size(diameter)
                .semantics(mergeDescendants = true) {
                    this.contentDescription = contentDescription
                    role = Role.Button
                }.testTag("friend-picture-slot")
                .clip(CircleShape)
                .clickable(onClick = onClick),
        contentAlignment = Alignment.Center,
    ) {
        avatar()
        if (busy) {
            CircularProgressIndicator(
                modifier = Modifier.size(diameter),
                color = colors.primary,
                strokeWidth = 3.dp,
            )
        }
    }
}

@Composable
fun ProAvatarBadge(modifier: Modifier = Modifier) {
    val colors = ProExpenseTheme.colors
    Box(
        modifier =
            modifier
                .size(ProExpenseTheme.dimensions.iconNav)
                .clip(CircleShape)
                .background(colors.primary)
                .border(2.dp, colors.surface, CircleShape),
        contentAlignment = Alignment.Center,
    ) {
        ProIcon(ProIconGlyph.Camera, null, tint = colors.onPrimary, size = ProExpenseTheme.dimensions.iconNav * 0.56f)
    }
}
