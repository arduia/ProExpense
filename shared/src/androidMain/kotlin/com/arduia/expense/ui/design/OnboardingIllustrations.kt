package com.arduia.expense.ui.design

import android.graphics.Paint
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.layout.layout
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.dp
import com.arduia.expense.ui.theme.ProColors
import com.arduia.expense.ui.theme.ProExpenseTheme
import com.arduia.expense.ui.theme.ProTileColors

enum class OnboardingIllustration {
    Welcome,
    QuickLog,
    MoneyWithFriends,
    EventBudget,
    Reports,
    Journal,
}

/**
 * The amounts on the slides. They are samples, never the user's own, and a slide that shows a total shows
 * parts that add up to it (REQ-ONB-1 R35).
 */
internal object IntroSamples {
    const val EVENT_LIMIT = 2000
    const val EVENT_LEFT = 1240
    val eventSpent = listOf(ProIconGlyph.CatTravel to 520, ProIconGlyph.CatFood to 240)
    const val EVENT_USED_PERCENT = (EVENT_LIMIT - EVENT_LEFT) * 100 / EVENT_LIMIT

    const val DAY_TOTAL = 42
    val day =
        listOf(
            Triple(ProIconGlyph.CatCoffee, "Coffee", 4),
            Triple(ProIconGlyph.CatFood, "Lunch", 12),
            Triple(ProIconGlyph.CatTransport, "Taxi", 26),
        )

    const val DAYS_IN_MONTH = 31

    /** May 2026 starts on a Friday; weeks start on Sunday. */
    const val FIRST_DAY_COLUMN = 5
    val daysWithoutSpending = setOf(3, 6, 13, 17, 24, 29)
    val daysMiddle = setOf(1, 4, 8, 15, 18, 22, 25, 28)
    val daysHigh = setOf(5, 7, 9, 11, 14, 16, 19, 21)

    fun money(amount: Int): String = "$" + "%,d".format(java.util.Locale.US, amount)
}

/** Fills the space it is given, as a square. */
@Composable
fun OnboardingIllustration(
    type: OnboardingIllustration,
    modifier: Modifier = Modifier,
) {
    val kit = rememberIlloKit()
    Canvas(modifier = modifier.squareOfWidth()) {
        drawIlloBackdrop(kit.colors)
        when (type) {
            OnboardingIllustration.Welcome -> drawWelcome(kit)
            OnboardingIllustration.QuickLog -> drawQuickLog(kit)
            OnboardingIllustration.MoneyWithFriends -> drawMoneyWithFriends(kit)
            OnboardingIllustration.EventBudget -> drawEventBudget(kit)
            OnboardingIllustration.Reports -> drawReports(kit)
            OnboardingIllustration.Journal -> drawJournal(kit)
        }
    }
}

/** The circle and dots behind every slide, alone: the ground the splash puts the mark on. */
@Composable
fun IntroBackdrop(modifier: Modifier = Modifier) {
    val colors = ProExpenseTheme.colors
    Canvas(modifier = modifier.squareOfWidth()) { drawIlloBackdrop(colors) }
}

private fun Modifier.squareOfWidth(): Modifier =
    layout { measurable, constraints ->
        val side = constraints.maxWidth
        val placeable = measurable.measure(Constraints.fixed(side, side))
        layout(side, side) { placeable.place(0, 0) }
    }

private fun box(
    x: Float,
    y: Float,
    w: Float,
    h: Float,
) = Rect(Offset(x, y), Size(w, h))

private val Start = Paint.Align.LEFT
private val End = Paint.Align.RIGHT

private fun DrawScope.drawWelcome(kit: IlloKit) {
    val s = illoScale()
    val colors = kit.colors
    drawIlloCard(colors, box(54f, 38f, 106f, 138f))
    drawIlloBox(box(54f, 38f, 16f, 138f), 8f, colors.primary)
    drawIlloBox(box(84f, 70f, 56f, 5f), 2.5f, colors.primaryTint)
    drawIlloBox(box(84f, 86f, 44f, 5f), 2.5f, colors.primaryTint)
    drawIlloBox(box(84f, 102f, 50f, 5f), 2.5f, colors.primaryTint)
    drawCircle(colors.highlight, radius = 24f * s, center = at(148f, 150f))
    drawCircle(colors.onPrimary.copy(alpha = 0.7f), radius = 17f * s, center = at(148f, 150f), style = Stroke(2f * s))
    drawIlloText(kit, IlloText("$", 17f, colors.onPrimary, IlloFont.Strong), 148f, 156f)
    drawIlloSparkle(170f, 41f, colors.highlight)
}

private fun DrawScope.drawQuickLog(kit: IlloKit) {
    val colors = kit.colors
    drawIlloCard(colors, box(37f, 30f, 140f, 154f))
    drawIlloText(kit, IlloText("Expense", 8f, colors.onSurfaceMuted, IlloFont.Body), 107f, 50f)
    drawIlloText(kit, IlloText("$12", 25f, colors.onSurface, IlloFont.Title), 107f, 78f)
    val categories =
        listOf(
            ProIconGlyph.CatCoffee to "Coffee",
            ProIconGlyph.CatFood to "Food",
            ProIconGlyph.CatTransport to "Transport",
        )
    categories.forEachIndexed { index, (glyph, label) ->
        val x = 47f + index * 41f
        val chosen = index == 1
        val ink = if (chosen) colors.primaryText else colors.onSurfaceMuted
        drawIlloBox(
            box(x, 92f, 38f, 44f),
            10f,
            if (chosen) colors.primaryTint else colors.surfaceInset,
            colors.primary.takeIf { chosen },
        )
        drawIlloIcon(kit.icon(glyph), ink, x + 11f, 98f, 16f)
        drawIlloText(kit, IlloText(label, 6.8f, ink), x + 19f, 129f)
    }
    drawIlloBox(box(47f, 146f, 120f, 26f), 9f, colors.primary)
    drawIlloIcon(kit.icon(ProIconGlyph.Check), colors.onPrimary, 84f, 152.5f, 13f)
    drawIlloText(kit, IlloText("Save", 10f, colors.onPrimary), 113f, 162.6f)
}

private fun DrawScope.drawMoneyWithFriends(kit: IlloKit) {
    val s = illoScale()
    val colors = kit.colors
    drawIlloCard(colors, box(27f, 42f, 160f, 130f))
    val friends =
        listOf(
            Triple("Aiko", "owes you", "+$24" to colors.success),
            Triple("Sam", "you owe", "−$12" to colors.danger),
        )
    friends.forEachIndexed { index, (name, side, balance) ->
        val y = 68f + index * 36f
        drawCircle(colors.primary, radius = 12f * s, center = at(50f, y))
        drawIlloText(kit, IlloText(name.take(1), 10.5f, colors.onPrimary, IlloFont.Strong), 50f, y + 3.8f)
        drawIlloText(kit, IlloText(name, 10.5f, colors.onSurface, IlloFont.Strong, Start), 69f, y - 1f)
        drawIlloText(kit, IlloText(side, 8f, colors.onSurfaceMuted, IlloFont.Body, Start), 69f, y + 10f)
        drawIlloText(kit, IlloText(balance.first, 11.5f, balance.second, IlloFont.Strong, End), 176f, y + 4f)
    }
    drawIlloBox(box(39f, 132f, 136f, 27f), 9f, colors.primary)
    drawIlloText(kit, IlloText("Settle up", 10f, colors.onPrimary), 107f, 149f)
}

private fun DrawScope.drawEventBudget(kit: IlloKit) {
    val colors = kit.colors
    val left = IntroSamples.money(IntroSamples.EVENT_LEFT)
    val limit = "left of ${IntroSamples.money(IntroSamples.EVENT_LIMIT)}"
    drawIlloCard(colors, box(27f, 36f, 160f, 142f))
    drawIlloBox(box(39f, 48f, 54f, 18f), 9f, colors.tagTint)
    drawIlloText(kit, IlloText("@Lisbon", 9f, colors.tagDeep, IlloFont.Strong), 66f, 60.3f)
    drawIlloText(kit, IlloText(left, 22f, colors.onSurface, IlloFont.Title, Start), 39f, 92f)
    drawIlloText(kit, IlloText(limit, 8.5f, colors.onSurfaceMuted, IlloFont.Body, Start), 39f, 105f)
    drawIlloBox(box(39f, 114f, 136f, 7f), 3.5f, colors.primaryTint)
    drawIlloBox(box(39f, 114f, 136f * IntroSamples.EVENT_USED_PERCENT / 100f, 7f), 3.5f, colors.primary)
    val used = "${IntroSamples.EVENT_USED_PERCENT}% used"
    drawIlloText(kit, IlloText(used, 7.5f, colors.onSurfaceMuted, IlloFont.Body, End), 175f, 132f)
    IntroSamples.eventSpent.forEachIndexed { index, (glyph, amount) ->
        val x = 39f + index * 70f
        drawIlloBox(box(x, 142f, 66f, 24f), 8f, colors.surfaceInset)
        drawIlloIcon(kit.icon(glyph), colors.primaryText, x + 8f, 147f, 14f)
        drawIlloText(
            kit,
            IlloText(IntroSamples.money(amount), 9.5f, colors.onSurface, align = End),
            x + 58f,
            157.5f,
        )
    }
}

private fun ProColors.sampleLevel(day: Int): ProTileColors =
    when (day) {
        in IntroSamples.daysWithoutSpending -> calendarLevelNone
        in IntroSamples.daysMiddle -> calendarLevelMiddle
        in IntroSamples.daysHigh -> calendarLevelHigh
        else -> calendarLevelLow
    }

private fun DrawScope.drawReports(kit: IlloKit) {
    val colors = kit.colors
    val column = 19.6f
    val left = 38.4f
    drawIlloCard(colors, box(27f, 30f, 160f, 154f))
    drawIlloText(kit, IlloText("Spent in May", 8f, colors.onSurfaceMuted, IlloFont.Body, Start), 39f, 45f)
    drawIlloText(kit, IlloText("$1,247", 14f, colors.onSurface, IlloFont.Title, Start), 39f, 60f)
    "SMTWTFS".forEachIndexed { index, day ->
        val x = left + index * column + column / 2f
        drawIlloText(kit, IlloText(day.toString(), 7f, colors.onSurfaceMuted, IlloFont.Mono), x, 74f)
    }
    repeat(IntroSamples.DAYS_IN_MONTH) { index ->
        val cell = index + IntroSamples.FIRST_DAY_COLUMN
        val x = left + cell % 7 * column + 0.8f
        val y = 78f + cell / 7 * 16.6f
        val tile = colors.sampleLevel(index + 1)
        drawIlloBox(box(x, y, column - 1.6f, 15f), 4.5f, tile.fill)
        val number = IlloText((index + 1).toString(), 7.6f, tile.ink)
        drawIlloText(kit, number, x + (column - 1.6f) / 2f, y + 10.2f)
    }
}

private fun DrawScope.drawJournal(kit: IlloKit) {
    val s = illoScale()
    val colors = kit.colors
    drawIlloCard(colors, box(37f, 28f, 140f, 40f))
    drawIlloText(kit, IlloText("YESTERDAY", 7.5f, colors.onSurfaceMuted, IlloFont.Mono, Start), 49f, 46f)
    drawIlloText(kit, IlloText("$18", 9.5f, colors.onSurfaceMuted, align = End), 165f, 46f)
    drawIlloCard(colors, box(27f, 56f, 160f, 128f))
    drawIlloText(kit, IlloText("TODAY", 8.5f, colors.primaryText, IlloFont.Mono, Start), 39f, 75f)
    val total = IntroSamples.money(IntroSamples.DAY_TOTAL)
    drawIlloText(kit, IlloText(total, 12f, colors.onSurface, IlloFont.Title, End), 175f, 75f)
    IntroSamples.day.forEachIndexed { index, (glyph, label, amount) ->
        val y = 98f + index * 31f
        drawLine(colors.line, at(39f, y - 15f), at(175f, y - 15f), strokeWidth = s)
        drawCircle(colors.primaryTint, radius = 11f * s, center = at(50f, y + 1f))
        drawIlloIcon(kit.icon(glyph), colors.primaryText, 43.5f, y - 5.5f, 13f)
        drawIlloText(kit, IlloText(label, 10.5f, colors.onSurface, align = Start), 68f, y + 4.5f)
        drawIlloText(
            kit,
            IlloText(IntroSamples.money(amount), 10.5f, colors.onSurface, align = End),
            175f,
            y + 4.5f,
        )
    }
}

@Preview(widthDp = 280, heightDp = 1850, showBackground = true)
@Composable
private fun OnboardingIllustrationsPreview() {
    ProExpenseTheme {
        Column(Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(24.dp)) {
            OnboardingIllustration.entries.forEach { OnboardingIllustration(it) }
        }
    }
}
