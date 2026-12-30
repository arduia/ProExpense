package com.arduia.expense.ui.design

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.graphics.vector.PathParser
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.Dp
import com.arduia.expense.ui.theme.ProDuoTone
import com.arduia.expense.ui.theme.ProExpenseTheme

private const val TAG_FRONT = "M3 4.5H9.5L16.5 11.5 10 18 3 11Z M6.6 8.1H6.61"
private const val TAG_BACK = "M13.6 4.5 20.6 11.5 14.1 18"
private const val VIEWPORT = 24f
private const val LINE = 2f
private const val SAMPLE_COLUMNS = 7

/** Either kind of icon, for a component that shows both. */
sealed interface ProGlyph

/** An icon in two shades of one colour; the theme gives the shades of its [tone] (REQ-UI-7). */
enum class ProDuoGlyph(
    internal val main: String,
    internal val second: String,
    val tone: ProDuoTone,
) : ProGlyph {
    Reports(
        "M14.5 3H6.5A1.5 1.5 0 0 0 5 4.5v15A1.5 1.5 0 0 0 6.5 21h11a1.5 1.5 0 0 0 1.5-1.5V7.5L14.5 3Z",
        "M8.8 17v-2.5M12 17v-5M15.2 17v-7.2",
        ProDuoTone.Reports,
    ),
    Split(
        "M3 12h5.5C12 12 12 6.2 15.5 6.2H20.5M17.7 3.4 20.5 6.2 17.7 9",
        "M10.6 13.6C11.9 15.6 12.6 17.8 15.5 17.8H20.5M17.7 15 20.5 17.8 17.7 20.6",
        ProDuoTone.Split,
    ),
    Loans(
        "M14.5 4.5 4.5 14.5M10 14.5H4.5V9",
        "M9.5 19.5 19.5 9.5M14 9.5H19.5V15",
        ProDuoTone.Loans,
    ),
    RecordLoan(
        "M7 15 17 5M9.5 5H17V12.5",
        "M5 20h14",
        ProDuoTone.Loans,
    ),
    Friends(
        "M9 11a3.5 3.5 0 1 0 0-7 3.5 3.5 0 0 0 0 7ZM2.5 20a6.5 6.5 0 0 1 13 0",
        "M16 4.5a3.5 3.5 0 0 1 0 6.5M18.5 14a6.5 6.5 0 0 1 3 6",
        ProDuoTone.Friends,
    ),
    Categories(
        TAG_FRONT,
        TAG_BACK,
        ProDuoTone.Categories,
    ),
    SearchJournal(
        "M7 3.5h10a2 2 0 0 1 2 2v13a2 2 0 0 1-2 2H7a2 2 0 0 1-2-2v-13a2 2 0 0 1 2-2Z",
        "M9.5 7.5v7l2.5-1.8 2.5 1.8v-7",
        ProDuoTone.Settings,
    ),
    Currency(
        "M7 5v16",
        "M7 5h11l-2.9 3.6L18 12.1H7",
        ProDuoTone.Settings,
    ),
    Note(
        "M15 4H6a1 1 0 0 0-1 1v15a1 1 0 0 0 1 1h12a1 1 0 0 0 1-1V8Z",
        "M9 13h6M9 17h4",
        ProDuoTone.Settings,
    ),
    DefaultCategory(
        TAG_FRONT,
        TAG_BACK,
        ProDuoTone.Settings,
    ),
    Percent(
        "M18 6L6 18",
        "M10 7.5A2.5 2.5 0 1 1 5 7.5A2.5 2.5 0 1 1 10 7.5Z " +
            "M19 16.5A2.5 2.5 0 1 1 14 16.5A2.5 2.5 0 1 1 19 16.5Z",
        ProDuoTone.Settings,
    ),
    Sparkle(
        "M12 4v4M12 16v4M4 12h4M16 12h4",
        "M6 6l3 3M15 15l3 3M6 18l3-3M15 9l3-3",
        ProDuoTone.Settings,
    ),
    Calendar(
        "M6 6h12a2 2 0 0 1 2 2v11a2 2 0 0 1-2 2H6a2 2 0 0 1-2-2V8a2 2 0 0 1 2-2zM9 3v4M15 3v4",
        "M7.5 11h9M8 15.5h3",
        ProDuoTone.Settings,
    ),
    Bell(
        "M6 16V11a6 6 0 1 1 12 0v5l1.5 2h-15Z",
        "M10 20.6a2 2 0 0 0 4 0",
        ProDuoTone.Settings,
    ),
    Eye(
        "M2 12c2-5 6-7.5 10-7.5S20 7 22 12c-2 5-6 7.5-10 7.5S4 17 2 12Z",
        "M12 9A3 3 0 1 0 12 15A3 3 0 1 0 12 9Z",
        ProDuoTone.Settings,
    ),
    Fingerprint(
        "M12 3.3a5 8.7 0 0 1 0 17.4a5 8.7 0 0 1 0-17.4",
        "M8.6 8.4q3.4-1.5 6.8 0M8.2 12.2q3.8 1.6 7.6 0M8.8 15.9q3.2-1.2 6.4 0",
        ProDuoTone.Settings,
    ),
    Clock(
        "M12 4A8 8 0 1 0 12 20A8 8 0 1 0 12 4Z",
        "M12 8v4l3 2",
        ProDuoTone.Settings,
    ),
    Lock(
        "M5 11h14v9H5z",
        "M8 11V8a4 4 0 0 1 8 0v3",
        ProDuoTone.Settings,
    ),
    Cloud(
        "M7 18.4a4.2 4.2 0 0 1 -0.6 -8.36a5.8 5.8 0 0 1 11.2 0A4.2 4.2 0 0 1 17 18.4Z",
        "M9.6 14.4l1.8 1.8 3.4-3.6",
        ProDuoTone.Settings,
    ),
    Upload(
        "M12 15V4 M7.5 8.5 12 4l4.5 4.5",
        "M5 19.5h14",
        ProDuoTone.Settings,
    ),
    Clear(
        "M6 6l12 12",
        "M18 6 6 18",
        ProDuoTone.Settings,
    ),
}

fun duoIconTag(glyph: ProDuoGlyph): String = "duo-icon-${glyph.name}"

/** Draws [glyph] with nothing behind it. It is never read out: a name always stands beside it. */
@Composable
fun ProDuoIcon(
    glyph: ProDuoGlyph,
    modifier: Modifier = Modifier,
    size: Dp = ProExpenseTheme.dimensions.duoIcon,
) {
    val colors = ProExpenseTheme.colors.duo(glyph.tone)
    val main = remember(glyph) { path(glyph.main) }
    val second = remember(glyph) { path(glyph.second) }
    Canvas(modifier.testTag(duoIconTag(glyph)).size(size)) {
        scale(this.size.width / VIEWPORT, pivot = Offset.Zero) {
            val line = Stroke(LINE, cap = StrokeCap.Round, join = StrokeJoin.Round)
            drawPath(main, colors.main, style = line)
            drawPath(second, colors.second, style = line)
        }
    }
}

/** [tint] colours a one-shade icon; a two-shade one brings its own colours. */
@Composable
internal fun ProAnyIcon(
    glyph: ProGlyph,
    tint: Color,
    size: Dp,
) {
    when (glyph) {
        is ProIconGlyph -> ProIcon(glyph = glyph, contentDescription = null, tint = tint, size = size)
        is ProDuoGlyph -> ProDuoIcon(glyph = glyph, size = size)
    }
}

/** A service icon on its rounded light blue badge: the tools of More and the rows of Shared costs. */
@Composable
fun ProToolBadge(
    glyph: ProDuoGlyph,
    modifier: Modifier = Modifier,
) {
    Box(
        modifier =
            modifier
                .size(ProExpenseTheme.dimensions.quickAccessIconSize)
                .background(ProExpenseTheme.colors.primaryTint, ProExpenseTheme.shapes.tile),
        contentAlignment = Alignment.Center,
    ) {
        ProDuoIcon(glyph)
    }
}

private fun path(data: String): Path = PathParser().parsePathString(data).toPath()

@Composable
internal fun DuoIconsSample() {
    val gap = ProExpenseTheme.dimensions.space12
    Column(
        modifier = Modifier.background(ProExpenseTheme.colors.surface).padding(gap),
        verticalArrangement = Arrangement.spacedBy(gap),
    ) {
        ProDuoGlyph.entries.chunked(SAMPLE_COLUMNS).forEach { row ->
            Row(horizontalArrangement = Arrangement.spacedBy(gap)) { row.forEach { ProDuoIcon(it) } }
        }
        Row(horizontalArrangement = Arrangement.spacedBy(gap)) {
            ProDuoGlyph.entries.take(SAMPLE_COLUMNS).forEach { ProToolBadge(it) }
        }
    }
}

@Preview(name = "Two-shade icons", showBackground = true)
@Composable
private fun ProDuoIconPreview() {
    ProExpenseTheme { DuoIconsSample() }
}

@Preview(name = "Two-shade icons, dark")
@Composable
private fun ProDuoIconDarkPreview() {
    ProExpenseTheme(darkTheme = true) { DuoIconsSample() }
}
