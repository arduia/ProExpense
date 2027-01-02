package com.arduia.expense.ui.design

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.Density
import com.arduia.expense.ui.theme.ProExpenseTheme

/** One person of a [ProAvatarStack]; [muted] is somebody nobody has named, shown as a number. */
data class ProAvatarFace(
    val name: String,
    val initial: String,
    val avatarIndex: Int? = null,
    val photoFriendId: String? = null,
    val muted: Boolean = false,
)

private const val MAX_FACES = 5

// The circles have one size, so their letters grow only as far as they fit.
private const val MAX_FONT_SCALE = 1.3f

/**
 * The people of something as small overlapping pictures, and how many more there are (REQ-SHC-4 R1-R3).
 * Silent for a screen reader: whoever shows it says the names. [ring] is the colour it stands on.
 */
@Composable
fun ProAvatarStack(
    faces: List<ProAvatarFace>,
    modifier: Modifier = Modifier,
    ring: Color = ProExpenseTheme.colors.surface,
) {
    val colors = ProExpenseTheme.colors
    val dimens = ProExpenseTheme.dimensions
    val density = LocalDensity.current
    val more = faces.size - MAX_FACES
    CompositionLocalProvider(
        LocalDensity provides Density(density.density, density.fontScale.coerceAtMost(MAX_FONT_SCALE)),
    ) {
        Row(
            // The ring of the first picture is not seen, so the picture itself stands at the edge.
            modifier = modifier.offset(x = -dimens.space2),
            horizontalArrangement = Arrangement.spacedBy(-dimens.space8),
        ) {
            faces.take(MAX_FACES).forEach { face ->
                Ringed(ring, Modifier.testTag("stack-face")) {
                    ProAvatar(
                        initial = face.initial,
                        size = ProAvatarSize.Small,
                        avatarIndex = face.avatarIndex,
                        photoFriendId = face.photoFriendId,
                        muted = face.muted,
                    )
                }
            }
            if (more > 0) {
                Ringed(ring, Modifier.testTag("stack-more")) {
                    Box(
                        modifier =
                            Modifier
                                .defaultMinSize(minWidth = dimens.avatarSmall, minHeight = dimens.avatarSmall)
                                .clip(CircleShape)
                                .background(colors.surfaceInset)
                                .padding(horizontal = dimens.space4),
                        contentAlignment = Alignment.Center,
                    ) {
                        Text(
                            text = "+$more",
                            style = ProExpenseTheme.typography.captionSemiBold,
                            color = colors.onSurfaceVariant,
                            maxLines = 1,
                            modifier = Modifier.clearAndSetSemantics { },
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun Ringed(
    ring: Color,
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit,
) {
    Box(
        modifier =
            modifier
                .clip(CircleShape)
                .background(ring)
                .padding(ProExpenseTheme.dimensions.space2),
    ) {
        content()
    }
}

private val previewFaces =
    listOf(
        ProAvatarFace("Ben", "B", avatarIndex = 0),
        ProAvatarFace("Mira", "M"),
        ProAvatarFace("Person 4", "4", muted = true),
        ProAvatarFace("Dee", "D", avatarIndex = 5),
        ProAvatarFace("Mia", "M", avatarIndex = 9),
        ProAvatarFace("Nilar", "N"),
        ProAvatarFace("Zed", "Z"),
    )

@Composable
private fun AvatarStackPreviews() {
    Column(
        modifier =
            Modifier
                .background(ProExpenseTheme.colors.surface)
                .padding(ProExpenseTheme.dimensions.space16),
        verticalArrangement = Arrangement.spacedBy(ProExpenseTheme.dimensions.space8),
    ) {
        ProAvatarStack(previewFaces.take(1))
        ProAvatarStack(previewFaces.take(3))
        ProAvatarStack(previewFaces)
    }
}

@Preview
@Composable
private fun AvatarStackPreview() {
    ProExpenseTheme { AvatarStackPreviews() }
}

@Preview
@Composable
private fun AvatarStackDarkPreview() {
    ProExpenseTheme(darkTheme = true) { AvatarStackPreviews() }
}
