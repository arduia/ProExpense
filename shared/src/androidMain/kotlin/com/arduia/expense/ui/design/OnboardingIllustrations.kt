package com.arduia.expense.ui.design

import android.graphics.Paint
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.arduia.expense.ui.theme.ProColors
import com.arduia.expense.ui.theme.ProExpenseTheme

enum class OnboardingIllustration {
    Welcome,
    QuickLog,
    MoneyWithFriends,
    EventBudget,
    Reports,
    Journal,
}

@Composable
fun OnboardingIllustration(
    type: OnboardingIllustration,
    modifier: Modifier = Modifier,
) {
    val colors = ProExpenseTheme.colors
    val sized = modifier.size(ProExpenseTheme.dimensions.onboardingIllustrationSize)
    Canvas(modifier = sized) {
        drawIlloBackdrop(colors)
        when (type) {
            OnboardingIllustration.Welcome -> drawWelcome(colors)
            OnboardingIllustration.QuickLog -> drawQuickLog(colors)
            OnboardingIllustration.MoneyWithFriends -> drawMoneyWithFriends(colors)
            OnboardingIllustration.EventBudget -> drawEventBudget(colors)
            OnboardingIllustration.Reports -> drawReports(colors)
            OnboardingIllustration.Journal -> drawJournal(colors)
        }
    }
}

private fun DrawScope.at(
    x: Float,
    y: Float,
) = Offset(x * illoScale(), y * illoScale())

private fun DrawScope.drawWelcome(colors: ProColors) {
    val s = illoScale()
    drawIlloCard(colors, 54f, 38f, 106f, 138f)
    drawRoundRect(colors.primary, at(54f, 38f), Size(16f * s, 138f * s), CornerRadius(8f * s))
    drawIlloBar(84f, 70f, 56f, colors.primaryTint)
    drawIlloBar(84f, 86f, 44f, colors.primaryTint)
    drawIlloBar(84f, 102f, 50f, colors.primaryTint)
    drawCircle(colors.highlight, radius = 24f * s, center = at(148f, 150f))
    drawCircle(colors.onPrimary.copy(alpha = 0.7f), radius = 17f * s, center = at(148f, 150f), style = Stroke(2f * s))
    drawIlloText("$", 148f, 156f, 17f, colors.onPrimary)
    drawIlloSparkle(170f, 52f, colors.highlight)
}

private fun DrawScope.drawQuickLog(colors: ProColors) {
    val s = illoScale()
    drawIlloCard(colors, 68f, 30f, 78f, 150f)
    drawRoundRect(colors.primaryTint, at(76f, 46f), Size(62f * s, 118f * s), CornerRadius(10f * s))
    drawIlloText("$12", 107f, 76f, 16f, colors.primary)
    drawIlloBar(88f, 88f, 38f, colors.primarySoft.copy(alpha = 0.5f))
    drawCircle(colors.primary, radius = 20f * s, center = at(107f, 112f))
    drawIlloPlus(107f, 112f, 10f, colors.onPrimary)
    drawIlloBolt(52f, 98f, colors.highlight)
    drawIlloBolt(168f, 70f, colors.primarySoft)
}

private fun DrawScope.drawMoneyWithFriends(colors: ProColors) {
    val s = illoScale()
    drawIlloCard(colors, 34f, 44f, 146f, 122f)
    drawIlloAvatar(colors, 58f, 72f, colors.primary, "A")
    drawIlloText("Aiko", 76f, 70f, 11f, colors.onSurface, Paint.Align.LEFT)
    drawIlloText("owes you", 76f, 82f, 8.5f, colors.onSurfaceMuted, Paint.Align.LEFT)
    drawIlloText("+$24", 166f, 77f, 12f, colors.success, Paint.Align.RIGHT)
    drawIlloAvatar(colors, 58f, 106f, colors.primaryDeep, "S")
    drawIlloText("Sam", 76f, 104f, 11f, colors.onSurface, Paint.Align.LEFT)
    drawIlloText("you owe", 76f, 116f, 8.5f, colors.onSurfaceMuted, Paint.Align.LEFT)
    drawIlloText("−$12", 166f, 111f, 12f, colors.danger, Paint.Align.RIGHT)
    drawRoundRect(colors.primary, at(52f, 130f), Size(110f * s, 24f * s), CornerRadius(12f * s))
    drawIlloText("Settle up", 107f, 146f, 11f, colors.onPrimary)
}

private fun DrawScope.drawEventBudget(colors: ProColors) {
    val s = illoScale()
    drawIlloCard(colors, 34f, 40f, 146f, 134f)
    drawRoundRect(colors.tagTint, at(48f, 54f), Size(70f * s, 20f * s), CornerRadius(10f * s))
    drawIlloText("@Lisbon", 83f, 68f, 10f, colors.tag)
    drawIlloText("$1,240", 48f, 106f, 20f, colors.onSurface, Paint.Align.LEFT)
    drawIlloText("left of $2,000", 48f, 120f, 9f, colors.onSurfaceMuted, Paint.Align.LEFT)
    drawRoundRect(colors.primaryTint, at(48f, 132f), Size(118f * s, 9f * s), CornerRadius(4.5f * s))
    drawRoundRect(colors.primary, at(48f, 132f), Size(74f * s, 9f * s), CornerRadius(4.5f * s))
    drawIlloText("62% used", 166f, 158f, 9f, colors.onSurfaceMuted, Paint.Align.RIGHT)
}

private fun DrawScope.drawReports(colors: ProColors) {
    drawIlloCard(colors, 36f, 40f, 142f, 120f)
    drawIlloDonut(
        cx = 107f,
        cy = 88f,
        radius = 30f,
        width = 15f,
        segments =
            listOf(
                0.45f to colors.primary,
                0.30f to colors.primarySoft,
                0.15f to colors.highlight,
                0.10f to colors.success,
            ),
    )
    drawIlloText("$842", 107f, 86f, 12f, colors.onSurface)
    drawIlloText("May", 107f, 98f, 8.5f, colors.onSurfaceMuted)
    drawIlloText("Total spent", 107f, 148f, 9f, colors.onSurfaceMuted)
}

private fun DrawScope.drawJournal(colors: ProColors) {
    val s = illoScale()
    drawIlloCard(colors, 62f, 44f, 96f, 60f, colors.paper)
    drawIlloCard(colors, 46f, 66f, 112f, 48f)
    drawIlloText("TODAY", 60f, 86f, 8.5f, colors.onSurfaceMuted, Paint.Align.LEFT)
    drawIlloText("$42", 150f, 88f, 12f, colors.primary, Paint.Align.RIGHT)
    drawIlloBar(60f, 98f, 50f, colors.muted2)
    drawIlloCard(colors, 36f, 120f, 126f, 44f)
    drawCircle(colors.primary, radius = 8f * s, center = at(56f, 142f))
    val check =
        Path().apply {
            moveTo(at(52f, 142f).x, at(52f, 142f).y)
            lineTo(at(55f, 145f).x, at(55f, 145f).y)
            lineTo(at(60f, 139f).x, at(60f, 139f).y)
        }
    drawPath(check, colors.onPrimary, style = Stroke(2f * s, cap = StrokeCap.Round, join = StrokeJoin.Round))
    drawIlloBar(72f, 134f, 60f, colors.muted2)
    drawIlloBar(72f, 146f, 36f, colors.muted2)
}

@Preview(widthDp = 280, heightDp = 1700, showBackground = true)
@Composable
private fun OnboardingIllustrationsPreview() {
    ProExpenseTheme {
        Column(verticalArrangement = Arrangement.spacedBy(24.dp)) {
            OnboardingIllustration.entries.forEach { OnboardingIllustration(it) }
        }
    }
}
