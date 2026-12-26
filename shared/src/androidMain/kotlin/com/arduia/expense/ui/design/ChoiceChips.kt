package com.arduia.expense.ui.design

import androidx.compose.foundation.ScrollState
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.onPlaced
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.layout.positionInParent
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.tooling.preview.Preview
import com.arduia.expense.ui.theme.ProArtboard
import com.arduia.expense.ui.theme.ProExpenseTheme

/** A filter chip on a screen's own background, the same height on every screen. */
@Composable
fun ProSurfaceChip(
    label: String,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) = FilterChip(
    label = label,
    selected = selected,
    onClick = onClick,
    modifier = modifier,
    containerColor = ProExpenseTheme.colors.surface,
    minHeight = ProExpenseTheme.dimensions.chipButtonHeight,
)

/** One choice out of a few, in a row that scrolls from edge to edge when it does not fit. */
@Composable
fun ProChoiceChips(
    options: List<String>,
    selectedIndex: Int,
    onSelected: (Int) -> Unit,
    modifier: Modifier = Modifier,
) {
    val dimens = ProExpenseTheme.dimensions
    val scroll = rememberScrollState()
    var chosenX by remember { mutableIntStateOf(0) }
    var rowWidth by remember { mutableIntStateOf(0) }
    ProRevealChosenChip(selectedIndex, chosenX, rowWidth, scroll)
    Row(
        modifier =
            modifier
                .fillMaxWidth()
                .onSizeChanged { rowWidth = it.width }
                .horizontalFadingEdge(scroll)
                .horizontalScroll(scroll)
                .padding(horizontal = dimens.screenPadding)
                .selectableGroup(),
        horizontalArrangement = Arrangement.spacedBy(dimens.space6),
    ) {
        options.forEachIndexed { index, label ->
            ProSurfaceChip(
                label = label,
                selected = index == selectedIndex,
                onClick = { onSelected(index) },
                modifier =
                    if (index == selectedIndex) {
                        Modifier.onPlaced { chosenX = it.positionInParent().x.toInt() }
                    } else {
                        Modifier
                    },
            )
        }
    }
}

/** Chips keep their order; a [chosen] one that is out of sight is brought into view instead. */
@Composable
fun ProRevealChosenChip(
    chosen: Any?,
    chosenX: Int,
    rowWidth: Int,
    scroll: ScrollState,
) {
    val edge = with(LocalDensity.current) { ProExpenseTheme.dimensions.space44.roundToPx() * 2 }
    LaunchedEffect(chosen, chosenX, rowWidth) {
        val isHidden = chosenX < scroll.value || chosenX > scroll.value + rowWidth - edge
        if (chosen != null && rowWidth > 0 && isHidden) scroll.animateScrollTo((chosenX - edge).coerceAtLeast(0))
    }
}

@Preview(widthDp = ProArtboard.PIXEL_9_PRO_WIDTH_DP, showBackground = true)
@Composable
private fun ProChoiceChipsPreview() {
    ProExpenseTheme { ProChoiceChips(listOf("All", "Owes you", "You owe", "Settled"), 1, {}) }
}

@Preview(name = "Overflow", widthDp = 240, showBackground = true)
@Composable
private fun ProChoiceChipsOverflowPreview() {
    val options = listOf("All", "Owes you", "You owe", "Settled")
    ProExpenseTheme { ProChoiceChips(options, options.lastIndex, {}) }
}
