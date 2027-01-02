package com.arduia.expense.ui.design

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.key
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.layout
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.arduia.expense.ui.theme.ProArtboard
import com.arduia.expense.ui.theme.ProExpenseTheme

private val ItemWidth = 60.dp

// A caption is what tells two friends of one name apart, so its words and its day are never cut.
private val CaptionedItemMaxWidth = 240.dp

/** A last button-like place before the friends, for reaching everyone the row does not show. */
data class FriendRowAction(
    val glyph: ProIconGlyph,
    val label: String,
    val contentDescription: String,
    val onClick: () -> Unit,
)

/**
 * Friends as a row of pictures; one tap picks one (REQ-SHC-1 P21, P24). The row runs [edgeInset] past the
 * content on both sides, so friends slide out under the edge of the card or sheet instead of being cut
 * at its margin.
 */
@Composable
fun ProFriendAvatarRow(
    friends: List<FriendOption>,
    onPick: (FriendOption) -> Unit,
    modifier: Modifier = Modifier,
    action: FriendRowAction? = null,
    edgeInset: Dp = 0.dp,
) {
    val colors = ProExpenseTheme.colors
    val dimens = ProExpenseTheme.dimensions
    val scroll = rememberScrollState()
    Row(
        modifier =
            modifier
                .fillMaxWidth()
                .layout { measurable, constraints ->
                    val extra = edgeInset.roundToPx() * 2
                    val width = constraints.maxWidth + extra
                    val placeable = measurable.measure(constraints.copy(minWidth = width, maxWidth = width))
                    layout(constraints.maxWidth, placeable.height) { placeable.placeRelative(-extra / 2, 0) }
                }.horizontalFadingEdge(scroll)
                .horizontalScroll(scroll)
                .padding(horizontal = edgeInset),
        horizontalArrangement = Arrangement.spacedBy(dimens.space8),
    ) {
        if (action != null) {
            FriendRowItem(
                label = action.label,
                labelColor = colors.primaryText,
                onClick = action.onClick,
                modifier = Modifier.semantics { contentDescription = action.contentDescription },
            ) {
                Box(
                    modifier =
                        Modifier
                            .size(dimens.avatarRow)
                            .clip(CircleShape)
                            .background(colors.surface)
                            .border(BorderStroke(1.dp, colors.lineStrong), CircleShape),
                    contentAlignment = Alignment.Center,
                ) {
                    ProIcon(glyph = action.glyph, contentDescription = null, tint = colors.primaryText, size = dimens.iconInline)
                }
            }
        }
        friends.forEach { friend ->
            key(friend.id) {
                FriendRowItem(
                    label = friend.name,
                    caption = friend.caption,
                    labelColor = colors.onSurface,
                    onClick = { onPick(friend) },
                    modifier = Modifier.testTag("friend-picture"),
                ) {
                    ProAvatar(
                        initial = friend.initial,
                        size = ProAvatarSize.Row,
                        avatarIndex = friend.avatarIndex,
                        photoFriendId = friend.id.takeIf { friend.hasPhoto },
                    )
                }
            }
        }
    }
}

@Composable
private fun FriendRowItem(
    label: String,
    labelColor: Color,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    caption: String? = null,
    picture: @Composable () -> Unit,
) {
    Column(
        modifier =
            modifier
                .then(if (caption == null) Modifier.width(ItemWidth) else Modifier.widthIn(ItemWidth, CaptionedItemMaxWidth))
                .proClickable(onClick = onClick, shape = ProExpenseTheme.shapes.tile, role = Role.Button)
                .then(if (caption == null) Modifier else Modifier.padding(horizontal = ProExpenseTheme.dimensions.space4)),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(ProExpenseTheme.dimensions.space4),
    ) {
        picture()
        Text(
            text = label,
            style = ProExpenseTheme.typography.captionMedium,
            color = labelColor,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
        if (caption != null) {
            Text(
                text = caption,
                style = ProExpenseTheme.typography.caption,
                color = ProExpenseTheme.colors.onSurfaceMuted,
                textAlign = TextAlign.Center,
                maxLines = 3,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

private val previewFriends =
    listOf(
        FriendOption("1", "Ben", "B", avatarIndex = 0),
        FriendOption("2", "Carlos", "C"),
        FriendOption("3", "Dee", "D", avatarIndex = 5),
        FriendOption("4", "Alexandria Montgomery", "A"),
        FriendOption("5", "Mia", "M", avatarIndex = 9),
        FriendOption("6", "Nilar", "N"),
        FriendOption("7", "Zed", "Z"),
    )

@Preview(showBackground = true, widthDp = ProArtboard.PIXEL_9_PRO_WIDTH_DP)
@Composable
private fun ProFriendAvatarRowPreview() {
    ProExpenseTheme {
        ProFriendAvatarRow(
            friends = previewFriends,
            onPick = {},
            action =
                FriendRowAction(
                    glyph = ProIconGlyph.Search,
                    label = "All",
                    contentDescription = "Choose friends",
                    onClick = {},
                ),
            modifier = Modifier.padding(ProExpenseTheme.dimensions.space16),
        )
    }
}
