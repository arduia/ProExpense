package com.arduia.expense.ui.design

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.indication
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.arduia.expense.ui.theme.ProArtboard
import com.arduia.expense.ui.theme.ProExpenseTheme

/** One symbol of a [ProTrackSwitch]; [label] is spoken, never drawn. */
@Immutable
data class ProTrackOption(
    val label: String,
    val glyph: ProIconGlyph,
)

/**
 * A small one-choice switch of symbols in a flat sunken track; the chosen block is raised over the full
 * height. Each block is its own touch target of 36dp, so nothing has to open.
 */
@Composable
fun ProTrackSwitch(
    options: List<ProTrackOption>,
    selectedIndex: Int,
    onSelected: (Int) -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = ProExpenseTheme.colors
    val dimens = ProExpenseTheme.dimensions
    val shape = ProExpenseTheme.shapes.buttonSm
    Row(modifier = modifier.clip(shape).background(colors.trackInset).selectableGroup()) {
        options.forEachIndexed { index, option ->
            val selected = index == selectedIndex
            Box(
                modifier =
                    Modifier
                        .size(dimens.trackHeight)
                        .clip(shape)
                        .background(if (selected) colors.trackThumb else colors.trackInset)
                        .proSelectableClickable(
                            selected = selected,
                            onClick = { onSelected(index) },
                            role = Role.RadioButton,
                        ).semantics { contentDescription = option.label },
                contentAlignment = Alignment.Center,
            ) {
                ProIcon(option.glyph, contentDescription = null, tint = colors.onSurface, size = dimens.iconFact)
            }
        }
    }
}

/**
 * A button in the same sunken look, for a choice with a name. It is drawn 36dp high inside a 48dp target,
 * and raised while what it opens is [expanded]. [stateLabel] says so to a screen reader.
 */
@Composable
fun ProTrackButton(
    label: String,
    glyph: ProIconGlyph,
    description: String,
    expanded: Boolean,
    stateLabel: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = ProExpenseTheme.colors
    val dimens = ProExpenseTheme.dimensions
    val shape = ProExpenseTheme.shapes.buttonSm
    val interactionSource = remember { MutableInteractionSource() }
    Box(
        modifier =
            modifier
                .heightIn(min = dimens.touchTargetMin)
                .clickable(
                    interactionSource = interactionSource,
                    indication = null,
                    role = Role.Button,
                    onClick = onClick,
                ).semantics {
                    contentDescription = description
                    stateDescription = stateLabel
                },
        contentAlignment = Alignment.CenterStart,
    ) {
        Row(
            modifier =
                Modifier
                    .heightIn(min = dimens.trackHeight)
                    .clip(shape)
                    .background(if (expanded) colors.trackThumb else colors.trackInset)
                    .indication(interactionSource, proBoundedRipple())
                    .padding(horizontal = dimens.space12)
                    .clearAndSetSemantics {},
            horizontalArrangement = Arrangement.spacedBy(dimens.space8),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            ProIcon(glyph, contentDescription = null, tint = colors.onSurface, size = dimens.iconFact)
            Text(
                text = label,
                style = ProExpenseTheme.typography.bodySemiBold,
                color = colors.onSurface,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

@Composable
private fun TrackControlsSample(expanded: Boolean) {
    Row(
        modifier =
            Modifier
                .background(ProExpenseTheme.colors.paper)
                .padding(16.dp),
        horizontalArrangement = Arrangement.spacedBy(24.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        ProTrackButton(
            label = "English",
            glyph = ProIconGlyph.Globe,
            description = "Language English",
            expanded = expanded,
            stateLabel = "",
            onClick = {},
        )
        ProTrackSwitch(
            options =
                listOf(
                    ProTrackOption("System theme", ProIconGlyph.Monitor),
                    ProTrackOption("Light theme", ProIconGlyph.Sun),
                    ProTrackOption("Dark theme", ProIconGlyph.Moon),
                ),
            selectedIndex = if (expanded) 2 else 0,
            onSelected = {},
        )
    }
}

@Preview(name = "Track controls — closed", widthDp = ProArtboard.PIXEL_9_PRO_WIDTH_DP)
@Composable
private fun TrackControlsPreview() {
    ProExpenseTheme { TrackControlsSample(expanded = false) }
}

@Preview(name = "Track controls — open, dark", widthDp = ProArtboard.PIXEL_9_PRO_WIDTH_DP)
@Composable
private fun TrackControlsDarkPreview() {
    ProExpenseTheme(darkTheme = true) { TrackControlsSample(expanded = true) }
}
