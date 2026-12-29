package com.arduia.expense.ui.design

import android.graphics.Paint
import android.graphics.Typeface
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.graphics.painter.Painter
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.platform.LocalFontFamilyResolver
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import com.arduia.expense.ui.theme.GeistMonoFamily
import com.arduia.expense.ui.theme.ManropeFamily
import com.arduia.expense.ui.theme.ProColors
import com.arduia.expense.ui.theme.ProExpenseTheme
import com.arduia.expense.ui.theme.PromptFamily

// Drawing primitives shared by OnboardingIllustrations.kt (REQ-ONB-1 R13): one card style, one tint
// backdrop and the app's own type and icons for all six slides. Coordinates use a 214x214 space.
internal const val ILLO_SPACE = 214f

internal enum class IlloFont { Title, Strong, Semi, Body, Mono }

/** What a slide is drawn with: the theme's colours, the app's typefaces and its icons. */
internal class IlloKit(
    val colors: ProColors,
    private val typefaces: Map<IlloFont, Typeface>,
    private val icons: Map<ProIconGlyph, Painter>,
) {
    fun typeface(font: IlloFont): Typeface = typefaces.getValue(font)

    fun icon(glyph: ProIconGlyph): Painter = icons.getValue(glyph)
}

private val illoGlyphs =
    listOf(
        ProIconGlyph.CatCoffee,
        ProIconGlyph.CatFood,
        ProIconGlyph.CatTransport,
        ProIconGlyph.CatTravel,
        ProIconGlyph.Check,
    )

@Composable
internal fun rememberIlloKit(): IlloKit {
    val colors = ProExpenseTheme.colors
    val resolver = LocalFontFamilyResolver.current
    val typefaces =
        remember(resolver) {
            mapOf(
                IlloFont.Title to resolver.resolve(PromptFamily, FontWeight.SemiBold),
                IlloFont.Strong to resolver.resolve(ManropeFamily, FontWeight.Bold),
                IlloFont.Semi to resolver.resolve(ManropeFamily, FontWeight.SemiBold),
                IlloFont.Body to resolver.resolve(ManropeFamily, FontWeight.Medium),
                IlloFont.Mono to resolver.resolve(GeistMonoFamily, FontWeight.SemiBold),
            ).mapValues { it.value.value as Typeface }
        }
    val icons = illoGlyphs.associateWith { painterResource(it.resId) }
    return remember(colors, typefaces, icons) { IlloKit(colors, typefaces, icons) }
}

internal fun DrawScope.illoScale(): Float = size.width / ILLO_SPACE

internal fun DrawScope.at(
    x: Float,
    y: Float,
): Offset = Offset(x * illoScale(), y * illoScale())

internal class IlloText(
    val text: String,
    val size: Float,
    val color: Color,
    val font: IlloFont = IlloFont.Semi,
    val align: Paint.Align = Paint.Align.CENTER,
)

internal fun DrawScope.drawIlloText(
    kit: IlloKit,
    text: IlloText,
    x: Float,
    y: Float,
) {
    val paint =
        Paint().apply {
            isAntiAlias = true
            textSize = text.size * illoScale()
            textAlign = text.align
            typeface = kit.typeface(text.font)
            color = text.color.toArgb()
        }
    val p = at(x, y)
    drawContext.canvas.nativeCanvas.drawText(text.text, p.x, p.y, paint)
}

internal fun DrawScope.drawIlloIcon(
    painter: Painter,
    tint: Color,
    x: Float,
    y: Float,
    side: Float,
) {
    val p = at(x, y)
    val px = side * illoScale()
    translate(p.x, p.y) {
        with(painter) { draw(Size(px, px), colorFilter = ColorFilter.tint(tint)) }
    }
}

internal fun DrawScope.drawIlloBackdrop(colors: ProColors) {
    val dot = colors.primarySoft.copy(alpha = 0.6f)
    drawCircle(colors.primaryTint, radius = 100f * illoScale(), center = at(107f, 107f))
    drawCircle(dot, radius = 7f * illoScale(), center = at(188f, 36f))
    drawCircle(dot, radius = 5f * illoScale(), center = at(22f, 168f))
}

/** A filled box with round corners; [box] is in the 214 space. */
internal fun DrawScope.drawIlloBox(
    box: Rect,
    radius: Float,
    fill: Color,
    border: Color? = null,
) {
    val s = illoScale()
    val corner = CornerRadius(radius * s)
    val size = Size(box.width * s, box.height * s)
    drawRoundRect(fill, at(box.left, box.top), size, corner)
    if (border != null) drawRoundRect(border, at(box.left, box.top), size, corner, style = Stroke(width = s))
}

internal fun DrawScope.drawIlloCard(
    colors: ProColors,
    box: Rect,
) {
    val s = illoScale()
    val radius = CornerRadius(14f * s)
    listOf(6f to 0.05f, 4f to 0.07f, 2f to 0.09f).forEach { (lift, alpha) ->
        drawRoundRect(
            color = colors.cardShadowTint.copy(alpha = alpha),
            topLeft = at(box.left - lift / 2f, box.top + lift),
            size = Size((box.width + lift) * s, box.height * s),
            cornerRadius = radius,
        )
    }
    drawIlloBox(box, 14f, colors.surface, colors.line)
}

internal fun DrawScope.drawIlloSparkle(
    x: Float,
    y: Float,
    color: Color,
) {
    val p =
        Path().apply {
            moveTo(at(x, y).x, at(x, y).y)
            lineTo(at(x + 3f, y + 8f).x, at(x + 3f, y + 8f).y)
            lineTo(at(x + 11f, y + 11f).x, at(x + 11f, y + 11f).y)
            lineTo(at(x + 3f, y + 14f).x, at(x + 3f, y + 14f).y)
            lineTo(at(x, y + 22f).x, at(x, y + 22f).y)
            lineTo(at(x - 3f, y + 14f).x, at(x - 3f, y + 14f).y)
            lineTo(at(x - 11f, y + 11f).x, at(x - 11f, y + 11f).y)
            lineTo(at(x - 3f, y + 8f).x, at(x - 3f, y + 8f).y)
            close()
        }
    drawPath(p, color)
}
