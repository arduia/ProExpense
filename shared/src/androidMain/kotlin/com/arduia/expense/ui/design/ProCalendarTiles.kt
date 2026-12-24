package com.arduia.expense.ui.design

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.arduia.expense.ui.theme.ProExpenseTheme
import com.arduia.expense.ui.theme.ProTileColors

private const val DAYS = 7
private const val MONTH_COLUMNS = 3
private const val SMALLEST_MARK_SP = 8f
private const val SHRINK_STEP = 0.94f
private val DayTileHeight = 40.dp
private val MonthTileHeight = 52.dp
private val RingWidth = 2.dp
private val MaxDayBleed = 4.dp
private val DashOn = 3.dp

/** What a tile's colour says. A mark also carries [ProCalendarTile.mark], so colour never speaks alone. */
enum class ProTileTone { None, Low, Middle, High, Green, Orange, Violet, Red, Teal, Outside }

/** One day or one month; [description] is everything a screen reader says about it. */
@Immutable
data class ProCalendarTile(
    val label: String,
    val description: String,
    val tone: ProTileTone = ProTileTone.None,
    val mark: String? = null,
    /** A month name above the first day of a range or of the next month. */
    val heading: String? = null,
    val selected: Boolean = false,
    val enabled: Boolean = true,
)

@Immutable
data class ProLegendItem(
    val tone: ProTileTone,
    val label: String,
)

/**
 * Seven columns of day tiles, drawn 40dp high and reacting over 44dp: the gaps between them belong to the
 * tiles, and on a narrow phone the grid reaches a little past its parent's padding. A null leaves a gap.
 */
@Composable
fun ProCalendarDays(
    weekdays: List<String>,
    tiles: List<ProCalendarTile?>,
    onClick: (Int) -> Unit,
    modifier: Modifier = Modifier,
) {
    val dimens = ProExpenseTheme.dimensions
    val gap = dimens.space2
    Column(modifier.fillMaxWidth().bleedForTouch(maxBleed = MaxDayBleed, minBleed = gap)) {
        Row(Modifier.fillMaxWidth().padding(bottom = gap).clearAndSetSemantics {}) {
            weekdays.forEach { letter ->
                Text(
                    text = letter,
                    style = ProExpenseTheme.typography.monoFigure,
                    color = ProExpenseTheme.colors.onSurfaceMuted,
                    textAlign = TextAlign.Center,
                    maxLines = 1,
                    modifier = Modifier.weight(1f),
                )
            }
        }
        tiles.chunked(DAYS).forEachIndexed { row, week ->
            Row(Modifier.fillMaxWidth()) {
                week.forEachIndexed { column, tile ->
                    if (tile == null) {
                        Spacer(Modifier.weight(1f))
                    } else {
                        DayTile(tile, { onClick(row * DAYS + column) }, gap, Modifier.weight(1f))
                    }
                }
                if (week.size < DAYS) Spacer(Modifier.weight((DAYS - week.size).toFloat()))
            }
        }
    }
}

@Composable
private fun DayTile(
    tile: ProCalendarTile,
    onClick: () -> Unit,
    gap: Dp,
    modifier: Modifier,
) {
    val typography = ProExpenseTheme.typography
    val shape = ProExpenseTheme.shapes.calendarTile
    val tone = tile.tone.colors()
    val ringColor = ProExpenseTheme.colors.onSurface
    val ringRadius = ProExpenseTheme.dimensions.space12
    val ring = if (tile.selected) Modifier.outline(ringColor, RingWidth, ringRadius) else Modifier
    Box(
        modifier =
            modifier
                .then(ring)
                .clip(shape)
                // A day of a week is a tab here as in the Journal: seven never reach 44dp on a small phone.
                .proSelectableClickable(tile.selected, onClick, enabled = tile.enabled)
                .semantics { contentDescription = tile.description }
                .padding(gap),
        contentAlignment = Alignment.Center,
    ) {
        BoxWithConstraints(
            modifier =
                Modifier
                    .fillMaxWidth()
                    .clip(shape)
                    .background(tone.fill)
                    .heightIn(min = DayTileHeight)
                    .clearAndSetSemantics {},
            contentAlignment = Alignment.Center,
        ) {
            val room = constraints.maxWidth
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                tile.heading?.let { FittingText(it, typography.calendarMark, tone.ink, room) }
                FittingText(tile.label, typography.calendarDay, tone.ink, room)
                tile.mark?.let { FittingText(it, typography.calendarMark, tone.ink, room) }
            }
        }
    }
}

/** Three columns of month tiles; a coming month is a dashed outline without an amount. */
@Composable
fun ProCalendarMonths(
    tiles: List<ProCalendarTile>,
    onClick: (Int) -> Unit,
    modifier: Modifier = Modifier,
) {
    val dimens = ProExpenseTheme.dimensions
    Column(modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(dimens.space6)) {
        tiles.chunked(MONTH_COLUMNS).forEachIndexed { row, months ->
            Row(horizontalArrangement = Arrangement.spacedBy(dimens.space6)) {
                months.forEachIndexed { column, tile ->
                    MonthTile(tile, { onClick(row * MONTH_COLUMNS + column) }, Modifier.weight(1f))
                }
                repeat(MONTH_COLUMNS - months.size) { Spacer(Modifier.weight(1f)) }
            }
        }
    }
}

@Composable
private fun MonthTile(
    tile: ProCalendarTile,
    onClick: () -> Unit,
    modifier: Modifier,
) {
    val dimens = ProExpenseTheme.dimensions
    val typography = ProExpenseTheme.typography
    val shape = ProExpenseTheme.shapes.tileSmall
    val tone = tile.tone.colors()
    BoxWithConstraints(
        modifier =
            modifier
                .heightIn(min = MonthTileHeight)
                .clip(shape)
                .then(
                    if (tile.enabled) {
                        Modifier.background(tone.fill)
                    } else {
                        Modifier.outline(ProExpenseTheme.colors.lineStrong, 1.dp, dimens.space10, dash = DashOn)
                    },
                ).proSelectableClickable(tile.selected, onClick, enabled = tile.enabled, role = Role.Button)
                .semantics { contentDescription = tile.description }
                .padding(horizontal = dimens.space10, vertical = dimens.space8),
    ) {
        val room = constraints.maxWidth
        Column(Modifier.clearAndSetSemantics {}) {
            val ink = if (tile.enabled) tone.ink else ProExpenseTheme.colors.onSurfaceMuted
            FittingText(tile.label, typography.captionMedium, ink, room)
            tile.mark?.let { FittingText(it, typography.rowLabel, ink, room) }
        }
    }
}

/** What the colours mean; one sentence takes its place when the text is very large. */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun ProCalendarLegend(
    items: List<ProLegendItem>,
    modifier: Modifier = Modifier,
) {
    val colors = ProExpenseTheme.colors
    val dimens = ProExpenseTheme.dimensions
    FlowRow(
        modifier = modifier,
        horizontalArrangement = Arrangement.spacedBy(dimens.space12),
        verticalArrangement = Arrangement.spacedBy(dimens.space4),
    ) {
        items.forEach { item ->
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(dimens.space6),
            ) {
                Box(
                    Modifier
                        .size(dimens.space12)
                        .background(item.tone.colors().fill, RoundedLegend)
                        .border(1.dp, colors.lineStrong, RoundedLegend),
                )
                Text(item.label, style = ProExpenseTheme.typography.captionMedium, color = colors.onSurfaceMuted)
            }
        }
    }
}

private val RoundedLegend = RoundedCornerShape(4.dp)

@Composable
@ReadOnlyComposable
private fun ProTileTone.colors(): ProTileColors {
    val colors = ProExpenseTheme.colors
    return when (this) {
        ProTileTone.None -> colors.calendarLevelNone
        ProTileTone.Low -> colors.calendarLevelLow
        ProTileTone.Middle -> colors.calendarLevelMiddle
        ProTileTone.High -> colors.calendarLevelHigh
        ProTileTone.Green -> colors.markGreen
        ProTileTone.Orange -> colors.markOrange
        ProTileTone.Violet -> colors.markViolet
        ProTileTone.Red -> colors.markRed
        ProTileTone.Teal -> colors.markTeal
        ProTileTone.Outside -> ProTileColors(Color.Transparent, colors.inactive)
    }
}

/** One line that gets smaller until it fits [maxWidth] pixels: an amount on a tile is never cut. */
@Composable
private fun FittingText(
    text: String,
    style: TextStyle,
    color: Color,
    maxWidth: Int,
) {
    val measurer = rememberTextMeasurer()
    val fitted =
        remember(text, style, maxWidth) {
            var size = style.fontSize.value
            while (
                size > SMALLEST_MARK_SP &&
                measurer.measure(text, style.copy(fontSize = size.sp), maxLines = 1).size.width > maxWidth
            ) {
                size *= SHRINK_STEP
            }
            style.copy(fontSize = size.sp)
        }
    Text(text = text, style = fitted, color = color, maxLines = 1, softWrap = false)
}

/** A rounded line drawn [inset] inside the edge; [dash] breaks it up. */
private fun Modifier.outline(
    color: Color,
    width: Dp,
    radius: Dp,
    inset: Dp = 0.dp,
    dash: Dp? = null,
): Modifier =
    drawBehind {
        val line = width.toPx()
        val from = inset.toPx() + line / 2
        drawRoundRect(
            color = color,
            topLeft = Offset(from, from),
            size = Size(size.width - 2 * from, size.height - 2 * from),
            cornerRadius = CornerRadius(radius.toPx()),
            style =
                Stroke(line, pathEffect = dash?.toPx()?.let { PathEffect.dashPathEffect(floatArrayOf(it, it)) }),
        )
    }

@Preview(name = "Calendar days, months and legend", widthDp = 360, showBackground = true)
@Composable
private fun ProCalendarTilesPreview() {
    ProExpenseTheme {
        ProCalendarTilesSample(Modifier.background(ProExpenseTheme.colors.surface).padding(16.dp))
    }
}

/** Every tone, mark and state side by side; shared by the preview and the screenshot test. */
@Composable
fun ProCalendarTilesSample(modifier: Modifier = Modifier) {
    val levels = listOf(ProTileTone.None, ProTileTone.Low, ProTileTone.Middle, ProTileTone.High)
    val marks =
        listOf(
            ProTileTone.Green to "+2,400",
            ProTileTone.Orange to "−64",
            ProTileTone.Violet to "lent",
            ProTileTone.Red to "owe",
            ProTileTone.Teal to "shared",
        )
    val days =
        listOf(null, null) +
            List(DAYS * 2) {
                ProCalendarTile("${it + 1}", "${it + 1}", levels[it % levels.size], selected = it == DAYS + 2)
            } +
            marks.mapIndexed { i, (tone, mark) -> ProCalendarTile("${i + DAYS * 2 + 1}", mark, tone, mark = mark) } +
            ProCalendarTile("1", "1", heading = "May") +
            ProCalendarTile("2", "2", ProTileTone.Outside, enabled = false)
    Column(modifier, verticalArrangement = Arrangement.spacedBy(ProExpenseTheme.dimensions.space12)) {
        ProCalendarDays("SMTWTFS".map { it.toString() }, days, onClick = {})
        ProCalendarLegend(
            levels.zip(listOf("None", "Low", "Middle", "High")).map { (tone, name) -> ProLegendItem(tone, name) },
        )
        ProCalendarMonths(
            listOf(
                ProCalendarTile("Jan", "January", ProTileTone.Middle, "$1,180"),
                ProCalendarTile("Feb", "February", ProTileTone.Low, "$1,060"),
                ProCalendarTile("Mar", "March", ProTileTone.High, "MMK 999,999,999.99"),
                ProCalendarTile("Apr", "April", ProTileTone.Outside, enabled = false),
            ),
            onClick = {},
        )
    }
}
