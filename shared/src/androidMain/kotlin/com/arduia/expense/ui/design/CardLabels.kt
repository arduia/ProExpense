package com.arduia.expense.ui.design

import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.indication
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import com.arduia.expense.ui.theme.ProArtboard
import com.arduia.expense.ui.theme.ProExpenseTheme

fun cardLabelTag(id: String): String = "card-label-$id"

/** One choice of [ProCardLabels]; a non-null [attention] draws the dot and is read out instead of [text]. */
@Immutable
data class ProCardLabel(
    val id: String,
    val text: String,
    val attention: String? = null,
)

/**
 * Text labels inside a card that swap what the card shows. Each pill is 32dp in a 48dp target; a
 * long name is cut with an ellipsis, and labels that do not fit scroll with a fading edge.
 */
@Composable
fun ProCardLabels(
    labels: List<ProCardLabel>,
    selectedId: String,
    onSelect: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    val dimens = ProExpenseTheme.dimensions
    val scrollState = rememberScrollState()
    Row(
        modifier =
            modifier
                .horizontalFadingEdge(scrollState)
                .horizontalScroll(scrollState)
                .selectableGroup(),
        horizontalArrangement = Arrangement.spacedBy(dimens.space6),
    ) {
        labels.forEach { label ->
            CardLabelPill(label = label, selected = label.id == selectedId, onClick = { onSelect(label.id) })
        }
    }
}

@Composable
private fun CardLabelPill(
    label: ProCardLabel,
    selected: Boolean,
    onClick: () -> Unit,
) {
    val colors = ProExpenseTheme.colors
    val dimens = ProExpenseTheme.dimensions
    val interactionSource = remember { MutableInteractionSource() }
    Box(
        modifier =
            Modifier
                .testTag(cardLabelTag(label.id))
                .defaultMinSize(minWidth = dimens.touchTargetMin, minHeight = dimens.touchTargetMin)
                .selectable(
                    selected = selected,
                    interactionSource = interactionSource,
                    indication = null,
                    role = Role.Tab,
                    onClick = onClick,
                ).then(label.attention?.let { Modifier.semantics { contentDescription = it } } ?: Modifier),
        contentAlignment = Alignment.Center,
    ) {
        Row(
            modifier =
                Modifier
                    .widthIn(max = dimens.cardLabelMaxWidth)
                    .heightIn(min = dimens.space32)
                    .clip(CircleShape)
                    .background(if (selected) colors.primaryTint else Color.Transparent)
                    .indication(interactionSource, proBoundedRipple())
                    .padding(horizontal = dimens.space12, vertical = dimens.space4),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(dimens.space6),
        ) {
            Text(
                text = label.text,
                style = ProExpenseTheme.typography.bodySemiBold,
                color = if (selected) colors.onPrimaryTint else colors.onSurfaceMuted,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f, fill = false),
            )
            if (label.attention != null) ProAttentionDot()
        }
    }
}

/** Small orange dot; the control it sits on says in words what needs attention. */
@Composable
fun ProAttentionDot(modifier: Modifier = Modifier) {
    Box(
        modifier
            .size(ProExpenseTheme.dimensions.attentionDot)
            .clip(CircleShape)
            .background(ProExpenseTheme.colors.tag),
    )
}

@Composable
internal fun CardLabelsSample() {
    Column {
        ProCardLabels(
            labels =
                listOf(
                    ProCardLabel("trip", "Bali trip"),
                    ProCardLabel("month", "My month", attention = "My month, needs a look"),
                ),
            selectedId = "trip",
            onSelect = {},
        )
        ProCardLabels(
            labels =
                listOf(
                    ProCardLabel("a", "Grandmother's eightieth birthday weekend"),
                    ProCardLabel("b", "Flat in Nakano, spring costs"),
                    ProCardLabel("month", "My month"),
                ),
            selectedId = "month",
            onSelect = {},
        )
    }
}

@Preview(name = "Card labels", widthDp = ProArtboard.PIXEL_9_PRO_WIDTH_DP, showBackground = true)
@Composable
private fun ProCardLabelsPreview() {
    ProExpenseTheme { CardLabelsSample() }
}
