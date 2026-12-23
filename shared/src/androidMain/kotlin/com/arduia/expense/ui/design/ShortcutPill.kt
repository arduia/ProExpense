package com.arduia.expense.ui.design

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.arduia.expense.ui.theme.ProArtboard
import com.arduia.expense.ui.theme.ProExpenseTheme

private const val WRAPPED_COLUMNS = 2

fun shortcutPillTag(id: String): String = "shortcut-$id"

/** One shortcut of [ProShortcutPills]; a non-null [attention] draws the dot and is read out instead of [label]. */
@Immutable
data class ProShortcut(
    val id: String,
    val label: String,
    val glyph: ProIconGlyph,
    val attention: String? = null,
)

/**
 * Up to four shortcuts side by side with the icon left of the name. When one name does not fit its
 * share of the width, all of them go two per row, so a name is never cut.
 */
@Composable
fun ProShortcutPills(
    shortcuts: List<ProShortcut>,
    onClick: (String) -> Unit,
    onLongClick: () -> Unit,
    onLongClickLabel: String,
    modifier: Modifier = Modifier,
) {
    val dimens = ProExpenseTheme.dimensions
    val style = ProExpenseTheme.typography.captionMedium
    val measurer = rememberTextMeasurer()
    val density = LocalDensity.current
    BoxWithConstraints(modifier = modifier.fillMaxWidth()) {
        val columns =
            remember(shortcuts, maxWidth, style, density) {
                val share = (maxWidth - dimens.space8 * (shortcuts.size - 1)) / shortcuts.size.coerceAtLeast(1)
                val room = share - dimens.space8 * 2 - dimens.iconInline - dimens.space4
                val fits =
                    shortcuts.all {
                        with(density) {
                            measurer
                                .measure(it.label, style, maxLines = 1)
                                .size.width
                                .toDp()
                        } <= room
                    }
                if (fits) shortcuts.size.coerceAtLeast(1) else WRAPPED_COLUMNS
            }
        Column(verticalArrangement = Arrangement.spacedBy(dimens.space8)) {
            shortcuts.chunked(columns).forEach { row ->
                Row(
                    modifier = Modifier.height(IntrinsicSize.Min),
                    horizontalArrangement = Arrangement.spacedBy(dimens.space8),
                ) {
                    row.forEach { shortcut ->
                        ProShortcutPill(
                            shortcut = shortcut,
                            onClick = { onClick(shortcut.id) },
                            onLongClick = onLongClick,
                            onLongClickLabel = onLongClickLabel,
                            modifier = Modifier.weight(1f).fillMaxHeight(),
                        )
                    }
                    repeat(columns - row.size) { Spacer(Modifier.weight(1f)) }
                }
            }
        }
    }
}

@Composable
private fun ProShortcutPill(
    shortcut: ProShortcut,
    onClick: () -> Unit,
    onLongClick: () -> Unit,
    onLongClickLabel: String,
    modifier: Modifier = Modifier,
) {
    val colors = ProExpenseTheme.colors
    val dimens = ProExpenseTheme.dimensions
    val shape = ProExpenseTheme.shapes.chip
    val interactionSource = remember { MutableInteractionSource() }
    Box(modifier = modifier) {
        Row(
            modifier =
                Modifier
                    .testTag(shortcutPillTag(shortcut.id))
                    .fillMaxWidth()
                    .fillMaxHeight()
                    .proPressScale(interactionSource)
                    .clip(shape)
                    .background(colors.surface)
                    .border(BorderStroke(1.dp, colors.line), shape)
                    .combinedClickable(
                        interactionSource = interactionSource,
                        indication = proBoundedRipple(),
                        role = Role.Button,
                        onLongClickLabel = onLongClickLabel,
                        onLongClick = onLongClick,
                        onClick = onClick,
                    ).then(shortcut.attention?.let { Modifier.semantics { contentDescription = it } } ?: Modifier)
                    .heightIn(min = dimens.space44)
                    .padding(horizontal = dimens.space8, vertical = dimens.space6),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(dimens.space4, Alignment.CenterHorizontally),
        ) {
            ProIcon(shortcut.glyph, contentDescription = null, tint = colors.onSurfaceVariant, size = dimens.iconInline)
            Text(
                text = shortcut.label,
                style = ProExpenseTheme.typography.captionMedium,
                color = colors.onSurface,
                textAlign = TextAlign.Center,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
            )
        }
        if (shortcut.attention != null) {
            ProAttentionDot(Modifier.align(Alignment.TopEnd).padding(end = dimens.space2))
        }
    }
}

@Composable
internal fun ShortcutPillsSample() {
    val standard =
        listOf(
            ProShortcut("reports", "Reports", ProIconGlyph.FeatReports),
            ProShortcut("debt", "Debt", ProIconGlyph.FeatDebt, attention = "Debt, a loan is late"),
            ProShortcut("split", "Split", ProIconGlyph.FeatSplit),
            ProShortcut("plans", "Plans", ProIconGlyph.FeatEvents),
        )
    val long =
        listOf(
            ProShortcut("loan", "Record a loan", ProIconGlyph.Plus),
            ProShortcut("search", "Search Journal", ProIconGlyph.Search),
            ProShortcut("split", "Split", ProIconGlyph.FeatSplit),
        )
    Column(verticalArrangement = Arrangement.spacedBy(ProExpenseTheme.dimensions.space16)) {
        ProShortcutPills(standard, onClick = {}, onLongClick = {}, onLongClickLabel = "Customize Home")
        ProShortcutPills(long, onClick = {}, onLongClick = {}, onLongClickLabel = "Customize Home")
    }
}

@Preview(name = "Shortcut pills", widthDp = ProArtboard.PIXEL_9_PRO_WIDTH_DP, showBackground = true)
@Composable
private fun ProShortcutPillsPreview() {
    ProExpenseTheme { ShortcutPillsSample() }
}
