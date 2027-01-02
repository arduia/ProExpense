package com.arduia.expense.ui.design

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.selection.toggleable
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.layout
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import com.arduia.expense.shared.R
import com.arduia.expense.ui.theme.ProArtboard
import com.arduia.expense.ui.theme.ProExpenseTheme

private const val TITLE_MAX_LINES = 2

/** The same as a button that cannot be used. */
private const val DISABLED_ALPHA = 0.42f

private fun Modifier.bleedHorizontally(inset: Dp): Modifier =
    if (inset == 0.dp) {
        this
    } else {
        layout { measurable, constraints ->
            val extra = inset.roundToPx() * 2
            val placeable =
                measurable.measure(
                    constraints.copy(
                        minWidth = constraints.minWidth + extra,
                        maxWidth = constraints.maxWidth + extra,
                    ),
                )
            layout(constraints.maxWidth, placeable.height) { placeable.placeRelative(-extra / 2, 0) }
        }
    }

/**
 * Flat (non-gradient) sub-screen header — back tile + eyebrow/title stack + optional trailing
 * slot, directly on [ProColors.paper]. Matches the Blue Banking canvas's `VBHeader flat` variant
 * (spec: design-system-spec/components/flat-header.md), used by every pushed screen that isn't
 * one of the four bottom-nav tabs (which use [ProGradientHeader] instead).
 *
 * The header owns its own insets and bottom rule, so callers place it edge to edge (below the
 * status bar) and must not pad it. It is also the one place system back is wired to [onBack]
 * (REQ-NAV-1 R3); a flow that orders back itself passes `systemBack = false`.
 */
@Composable
fun ProFlatHeader(
    title: String,
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
    eyebrow: String? = null,
    // Screen-reader-only by default (icon-only per the canvas). Callers that route "back" to a
    // context-specific destination (a deep-linked Journal/Home entry point) can override this to
    // announce that destination — see SharedCostsDetailsScreen — since the icon alone can't.
    backContentDescription: String? = null,
    trailing: (@Composable () -> Unit)? = null,
    systemBack: Boolean = true,
    // False while something runs that must not be left: the tile is faded, and system back does nothing either.
    backEnabled: Boolean = true,
    // False where there is nothing to go back to until what runs has ended; its own button stops it.
    hasBack: Boolean = true,
    // Horizontal padding of a parent that still wraps the header: the header bleeds back out
    // through it so its edge lands on the header inset, not inset twice. 0 when edge to edge.
    outerInset: Dp = 0.dp,
    // The margin of the page below, for a page that needs its width (Reports' calendar).
    inset: Dp = ProExpenseTheme.dimensions.headerPadding,
    // Picture or mark between the back tile and the title (Friend detail's avatar).
    titleLeading: (@Composable () -> Unit)? = null,
    // Centred between two tiles, for a page whose own hero is centred too.
    centerTitle: Boolean = false,
    titleMaxLines: Int = TITLE_MAX_LINES,
    content: (@Composable () -> Unit)? = null,
) {
    val colors = ProExpenseTheme.colors
    val dimens = ProExpenseTheme.dimensions
    val typography = ProExpenseTheme.typography
    val backShape = ProExpenseTheme.shapes.tileSmall

    if (systemBack) BackHandler { if (backEnabled) onBack() }

    Column(modifier = modifier.fillMaxWidth().bleedHorizontally(outerInset)) {
        Column(
            modifier =
                Modifier
                    .fillMaxWidth()
                    .padding(horizontal = inset)
                    .padding(top = dimens.headerPaddingTop, bottom = dimens.headerPaddingBottom),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(dimens.space12),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                if (hasBack) {
                    // 44dp tile (user decision, wider than the canvas 36dp); the 48dp minimum touch target
                    // adds only 2dp per side without inflating the header (REQ-UI-1 R1a).
                    Box(
                        modifier =
                            Modifier
                                .size(dimens.backTileSize)
                                .alpha(if (backEnabled) 1f else DISABLED_ALPHA)
                                .clip(backShape)
                                .background(colors.surface)
                                .border(BorderStroke(1.dp, colors.line), backShape)
                                .proRippleClickable(onClick = onBack, role = Role.Button, enabled = backEnabled),
                        contentAlignment = Alignment.Center,
                    ) {
                        ProIcon(
                            glyph = ProIconGlyph.Back,
                            contentDescription = backContentDescription ?: stringResource(R.string.back),
                            tint = colors.onSurfaceVariant,
                            size = dimens.backTileIcon,
                        )
                    }
                }
                titleLeading?.invoke()
                Column(modifier = Modifier.weight(1f)) {
                    if (eyebrow != null) {
                        Text(text = eyebrow, style = typography.eyebrow, color = colors.onSurfaceMuted)
                    }
                    Text(
                        text = title,
                        style = typography.sheetTitle,
                        color = colors.onSurface,
                        maxLines = titleMaxLines,
                        overflow = TextOverflow.Ellipsis,
                        textAlign = if (centerTitle) TextAlign.Center else null,
                        modifier = if (centerTitle) Modifier.fillMaxWidth() else Modifier,
                    )
                }
                trailing?.invoke()
            }
            content?.invoke()
        }
        Box(modifier = Modifier.fillMaxWidth().height(1.dp).background(colors.line))
    }
}

/** Header trailing action: same tile as the back control, with the more glyph (REQ-UI-1 R1). */
@Composable
fun ProHeaderMenuButton(
    onClick: () -> Unit,
    contentDescription: String,
    modifier: Modifier = Modifier,
) {
    ProHeaderIconButton(
        glyph = ProIconGlyph.More,
        onClick = onClick,
        contentDescription = contentDescription,
        modifier = modifier,
    )
}

/**
 * Header trailing icon action: the back control's tile with any glyph (REQ-SHC-2 R4, TD-SHC-1).
 * `framed = false` drops the fill and border for a secondary action; the 44dp target stays.
 */
@Composable
fun ProHeaderIconButton(
    glyph: ProIconGlyph,
    onClick: () -> Unit,
    contentDescription: String,
    modifier: Modifier = Modifier,
    framed: Boolean = true,
) {
    val colors = ProExpenseTheme.colors
    val dimens = ProExpenseTheme.dimensions
    val shape = ProExpenseTheme.shapes.tileSmall
    val frame =
        if (framed) {
            Modifier.background(colors.surface).border(BorderStroke(1.dp, colors.line), shape)
        } else {
            Modifier
        }
    Box(
        modifier =
            modifier
                .size(dimens.backTileSize)
                .clip(shape)
                .then(frame)
                .proRippleClickable(onClick = onClick, role = Role.Button),
        contentAlignment = Alignment.Center,
    ) {
        ProIcon(
            glyph = glyph,
            contentDescription = contentDescription,
            tint = colors.onSurfaceVariant,
            size = dimens.backTileIcon,
        )
    }
}

/** Header trailing switch between two ways of showing the same page; filled while it is on (REQ-PRD-5 R17). */
@Composable
fun ProHeaderIconToggle(
    glyph: ProIconGlyph,
    isOn: Boolean,
    onChange: (Boolean) -> Unit,
    contentDescription: String,
    modifier: Modifier = Modifier,
) {
    val colors = ProExpenseTheme.colors
    val dimens = ProExpenseTheme.dimensions
    val shape = ProExpenseTheme.shapes.tileSmall
    Box(
        modifier =
            modifier
                .size(dimens.backTileSize)
                .clip(shape)
                .background(if (isOn) colors.primary else colors.surface)
                .border(BorderStroke(1.dp, if (isOn) colors.primary else colors.line), shape)
                .toggleable(value = isOn, role = Role.Switch, onValueChange = onChange),
        contentAlignment = Alignment.Center,
    ) {
        ProIcon(
            glyph = glyph,
            contentDescription = contentDescription,
            tint = if (isOn) colors.onPrimary else colors.onSurfaceVariant,
            size = dimens.backTileIcon,
        )
    }
}

@Preview(name = "ProHeaderIconToggle", widthDp = ProArtboard.PIXEL_9_PRO_WIDTH_DP, showBackground = true)
@Composable
private fun ProHeaderIconTogglePreview() {
    ProExpenseTheme {
        ProFlatHeader(
            title = "Your account",
            onBack = {},
            trailing = { ProHeaderIconToggle(ProIconGlyph.Eye, isOn = true, onChange = {}, contentDescription = "") },
        )
    }
}

@Preview(
    name = "ProFlatHeader",
    widthDp = ProArtboard.PIXEL_9_PRO_WIDTH_DP,
    showBackground = true,
)
@Composable
private fun ProFlatHeaderPreview() {
    ProExpenseTheme {
        ProFlatHeader(
            title = "Loans",
            eyebrow = "Loans & IOUs",
            onBack = {},
        )
    }
}

@Preview(
    name = "ProFlatHeader — dark",
    widthDp = ProArtboard.PIXEL_9_PRO_WIDTH_DP,
    showBackground = true,
)
@Composable
private fun ProFlatHeaderDarkPreview() {
    ProExpenseTheme(darkTheme = true) {
        ProFlatHeader(
            title = "Loans",
            eyebrow = "Loans & IOUs",
            onBack = {},
        )
    }
}

@Preview(
    name = "ProFlatHeader — long title, trailing pill",
    widthDp = ProArtboard.PIXEL_9_PRO_WIDTH_DP,
    showBackground = true,
)
@Composable
private fun ProFlatHeaderLongTitlePreview() {
    ProExpenseTheme {
        ProFlatHeader(
            title = "Weekend trip to the mountains with the whole extended family",
            eyebrow = "Budget tracker",
            onBack = {},
            trailing = { Text(text = "Closed", style = ProExpenseTheme.typography.eyebrow) },
        )
    }
}

@Preview(
    name = "ProFlatHeader — RTL",
    widthDp = ProArtboard.PIXEL_9_PRO_WIDTH_DP,
    showBackground = true,
)
@Composable
private fun ProFlatHeaderRtlPreview() {
    CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
        ProExpenseTheme {
            ProFlatHeader(
                title = "Loans",
                eyebrow = "Loans & IOUs",
                onBack = {},
            )
        }
    }
}

@Preview(
    name = "ProFlatHeader — menu button",
    widthDp = ProArtboard.PIXEL_9_PRO_WIDTH_DP,
    showBackground = true,
)
@Composable
private fun ProFlatHeaderMenuPreview() {
    ProExpenseTheme {
        ProFlatHeader(
            title = "",
            onBack = {},
            trailing = { ProHeaderMenuButton(onClick = {}, contentDescription = "More") },
        )
    }
}

@Preview(
    name = "ProFlatHeader — archive icon button",
    widthDp = ProArtboard.PIXEL_9_PRO_WIDTH_DP,
    showBackground = true,
)
@Composable
private fun ProFlatHeaderIconButtonPreview() {
    ProExpenseTheme {
        ProFlatHeader(
            title = "Shared Costs",
            eyebrow = "Bill splitter",
            onBack = {},
            trailing = {
                ProHeaderIconButton(
                    glyph = ProIconGlyph.Archive,
                    onClick = {},
                    contentDescription = "Archived splits",
                    framed = false,
                )
            },
        )
    }
}
