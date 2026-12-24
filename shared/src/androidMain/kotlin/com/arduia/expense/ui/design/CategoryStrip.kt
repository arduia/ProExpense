package com.arduia.expense.ui.design

import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.onClick
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import com.arduia.expense.ui.theme.ProExpenseTheme

private val StripHeight = 10.dp
private val SwatchSize = 8.dp
private val SwatchShape = RoundedCornerShape(2.dp)
private const val STRIP_CELLS = 4
private const val LIST_FONT_SCALE = 1.5f
private const val DIMMED_ALPHA = 0.35f
private const val MIN_SHARE = 0.015f

/** One category under the week chart; [share] is its part of what the strip shows. */
@Immutable
data class ProCategoryCell(
    val name: String,
    val amount: String,
    val share: Float,
    val color: Color,
    /** Nothing in what is shown, such as on the day under the finger. */
    val dimmed: Boolean,
    val selected: Boolean,
    val description: String,
)

/**
 * REQ-HOME-5 R5, R6, R12, R13, R21, R22: the split by category as one strip with a named cell under each
 * part. Tapping either toggles that category; at large text the cells become a list.
 */
@Composable
fun ProCategoryStrip(
    cells: List<ProCategoryCell>,
    onToggle: (Int) -> Unit,
    modifier: Modifier = Modifier,
) {
    val dimens = ProExpenseTheme.dimensions
    val isList = LocalDensity.current.fontScale >= LIST_FONT_SCALE
    Column(modifier = modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(dimens.space10)) {
        StripBar(cells, onToggle)
        if (isList) {
            Column {
                cells.forEachIndexed { index, cell -> CategoryCell(cell, asRow = true, onClick = { onToggle(index) }) }
            }
        } else {
            Row(modifier = Modifier.fillMaxWidth()) {
                cells.forEachIndexed { index, cell ->
                    Box(Modifier.weight(1f)) { CategoryCell(cell, asRow = false, onClick = { onToggle(index) }) }
                }
                repeat((STRIP_CELLS - cells.size).coerceAtLeast(0)) { Spacer(Modifier.weight(1f)) }
            }
        }
    }
}

@Composable
private fun StripBar(
    cells: List<ProCategoryCell>,
    onToggle: (Int) -> Unit,
) {
    val colors = ProExpenseTheme.colors
    val dimens = ProExpenseTheme.dimensions
    val shape = ProExpenseTheme.shapes.chip
    val isRtl = LocalLayoutDirection.current == LayoutDirection.Rtl
    val parts = cells.indices.filter { cells[it].share > 0f }
    val latestCells by rememberUpdatedState(cells)
    val toggle by rememberUpdatedState(onToggle)
    val isSomeSelected = cells.any { it.selected }
    Row(
        modifier =
            Modifier
                .fillMaxWidth()
                .height(StripHeight)
                .clip(shape)
                // The strip is a shortcut; the named cells are the labelled controls.
                .pointerInput(isRtl) {
                    detectTapGestures { offset ->
                        val across = offset.x / size.width
                        val target = if (isRtl) 1f - across else across
                        var end = 0f
                        val total = latestCells.sumOf { it.share.toDouble() }.toFloat()
                        val hit =
                            latestCells.indices.filter { latestCells[it].share > 0f }.firstOrNull {
                                end += latestCells[it].share / total
                                target <= end
                            }
                        hit?.let(toggle)
                    }
                }.clearAndSetSemantics {},
        horizontalArrangement = Arrangement.spacedBy(dimens.space2),
    ) {
        if (parts.isEmpty()) {
            Box(Modifier.weight(1f).fillMaxHeight().background(colors.lineSoft))
        }
        parts.forEach { index ->
            val cell = cells[index]
            Box(
                Modifier
                    .weight(cell.share.coerceAtLeast(MIN_SHARE))
                    .fillMaxHeight()
                    .alpha(if (isSomeSelected && !cell.selected) DIMMED_ALPHA else 1f)
                    .background(cell.color),
            )
        }
    }
}

@Composable
private fun CategoryCell(
    cell: ProCategoryCell,
    asRow: Boolean,
    onClick: () -> Unit,
) {
    val colors = ProExpenseTheme.colors
    val dimens = ProExpenseTheme.dimensions
    val shape = ProExpenseTheme.shapes.buttonSm
    val base =
        Modifier
            .fillMaxWidth()
            .heightIn(min = if (asRow) dimens.touchTargetMin else dimens.space44)
            .clip(shape)
            .background(if (cell.selected) colors.primaryTint else Color.Transparent)
            .proClickable(onClick = onClick, shape = shape, role = Role.Switch)
            .clearAndSetSemantics {
                contentDescription = cell.description
                role = Role.Switch
                selected = cell.selected
                onClick {
                    onClick()
                    true
                }
            }.alpha(if (cell.dimmed) DIMMED_ALPHA else 1f)
            .padding(horizontal = dimens.space4, vertical = dimens.space4)
    if (asRow) {
        Row(
            modifier = base,
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            CategoryName(cell, Modifier.weight(1f, fill = false).padding(end = dimens.space8))
            CategoryAmount(cell.amount)
        }
    } else {
        Column(modifier = base) {
            CategoryName(cell)
            CategoryAmount(cell.amount)
        }
    }
}

@Composable
private fun CategoryName(
    cell: ProCategoryCell,
    modifier: Modifier = Modifier,
) {
    Row(
        modifier = modifier,
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(ProExpenseTheme.dimensions.space4),
    ) {
        Box(Modifier.size(SwatchSize).background(cell.color, SwatchShape))
        Text(
            text = cell.name,
            style = ProExpenseTheme.typography.caption,
            color = ProExpenseTheme.colors.onSurfaceVariant,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

@Composable
private fun CategoryAmount(amount: String) {
    Text(
        text = amount,
        style = ProExpenseTheme.typography.captionMedium.copy(fontWeight = FontWeight.SemiBold),
        color = ProExpenseTheme.colors.onSurface,
        maxLines = 1,
        softWrap = false,
    )
}

@Preview(name = "Category strip", showBackground = true, widthDp = 380)
@Preview(name = "Category strip — large text", showBackground = true, widthDp = 380, fontScale = 2f)
@Composable
private fun ProCategoryStripPreview() {
    ProExpenseTheme {
        val colors = ProExpenseTheme.colors.chartSegments
        ProCategoryStrip(
            cells =
                listOf("Food" to 0.4f, "Fun" to 0.26f, "Transport" to 0.18f, "Other" to 0.16f)
                    .mapIndexed { i, (name, share) ->
                        ProCategoryCell(name, "$72.40", share, colors[i], false, i == 1, name)
                    },
            onToggle = {},
            modifier = Modifier.padding(16.dp),
        )
    }
}
