package com.arduia.expense.ui.design

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.arduia.expense.ui.theme.ProExpenseTheme

internal enum class AvatarHair { Short, Long, Bob, Bun, Curly, Buzz, Beanie, Spiky }

internal enum class AvatarExtra { None, Glasses, Beard, Blush }

private class AvatarLook(
    val background: Color,
    val skin: Long,
    val hair: Long,
    val shirt: Long,
    val style: AvatarHair,
    val extra: AvatarExtra = AvatarExtra.None,
)

private val Skins = longArrayOf(0xFFF8D5B8, 0xFFF1C27D, 0xFFE0AC69, 0xFFC68642, 0xFF8D5524, 0xFF5C3A21)
private val Hairs = longArrayOf(0xFF2B1B12, 0xFF5A3825, 0xFFB5651D, 0xFFE6C27A, 0xFF1F1F1F, 0xFF9E9E9E)

private fun look(
    n: Int,
    style: AvatarHair,
    extra: AvatarExtra = AvatarExtra.None,
) = AvatarLook(
    background = AvatarBackgrounds[n % AvatarBackgrounds.size],
    skin = Skins[(n * 5 + 1) % Skins.size],
    hair = Hairs[(n * 7 + 2) % Hairs.size],
    shirt = Shirts[(n * 3) % Shirts.size],
    style = style,
    extra = extra,
)

private val AvatarBackgrounds =
    listOf(
        Color(0xFFB3E5FC),
        Color(0xFFC8E6C9),
        Color(0xFFF8BBD0),
        Color(0xFFE1BEE7),
        Color(0xFFFFE0B2),
        Color(0xFFB2EBF2),
        Color(0xFFD7CCC8),
        Color(0xFFC5CAE9),
    )

private val Shirts = longArrayOf(0xFF0277BD, 0xFF2E7D32, 0xFFC2185B, 0xFF6A1B9A, 0xFFEF6C00, 0xFF00838F, 0xFF5D4037, 0xFF3949AB)

private val Looks =
    listOf(
        look(0, AvatarHair.Short),
        look(1, AvatarHair.Long),
        look(2, AvatarHair.Bun, AvatarExtra.Blush),
        look(3, AvatarHair.Curly),
        look(4, AvatarHair.Buzz, AvatarExtra.Beard),
        look(5, AvatarHair.Bob, AvatarExtra.Glasses),
        look(6, AvatarHair.Beanie),
        look(7, AvatarHair.Spiky),
        look(8, AvatarHair.Long, AvatarExtra.Glasses),
        look(9, AvatarHair.Short, AvatarExtra.Beard),
        look(10, AvatarHair.Curly, AvatarExtra.Blush),
        look(11, AvatarHair.Bun),
        look(12, AvatarHair.Bob),
        look(13, AvatarHair.Buzz, AvatarExtra.Glasses),
        look(14, AvatarHair.Spiky, AvatarExtra.Blush),
        look(15, AvatarHair.Beanie, AvatarExtra.Beard),
        look(16, AvatarHair.Long, AvatarExtra.Blush),
        look(17, AvatarHair.Curly, AvatarExtra.Glasses),
        look(18, AvatarHair.Short, AvatarExtra.Blush),
        look(19, AvatarHair.Bun, AvatarExtra.Glasses),
        look(20, AvatarHair.Bob, AvatarExtra.Blush),
        look(21, AvatarHair.Buzz),
        look(22, AvatarHair.Beanie, AvatarExtra.Glasses),
        look(23, AvatarHair.Short, AvatarExtra.Glasses),
    )

internal val AvatarIllustrationCount: Int get() = Looks.size

/** One of the drawn people for a friend (REQ-PRD-3 R10): head and shoulders on a soft tint, 24 looks by index. */
@Composable
internal fun AvatarIllustration(
    index: Int,
    modifier: Modifier = Modifier,
) {
    val look = Looks[index.coerceIn(0, Looks.lastIndex)]
    Canvas(modifier = modifier.fillMaxSize()) { drawPerson(look) }
}

private fun DrawScope.drawPerson(look: AvatarLook) {
    val u = size.minDimension / 100f

    fun o(
        x: Float,
        y: Float,
    ) = Offset(x * u, y * u)

    fun s(
        w: Float,
        h: Float,
    ) = Size(w * u, h * u)

    val skin = Color(look.skin)
    val hair = Color(look.hair)
    val shade = Color(0x22000000)
    drawRect(look.background)
    val back = look.style == AvatarHair.Long || look.style == AvatarHair.Bob
    if (back) {
        val h = if (look.style == AvatarHair.Long) 56f else 42f
        drawRoundRect(hair, o(28f, 26f), s(44f, h), CornerRadius(20f * u))
    }
    drawRoundRect(Color(look.shirt), o(14f, 74f), s(72f, 60f), CornerRadius(30f * u))
    drawRect(skin, o(43f, 62f), s(14f, 16f))
    drawRect(shade, o(43f, 62f), s(14f, 6f))
    drawCircle(skin, 4f * u, o(32f, 49f))
    drawCircle(skin, 4f * u, o(68f, 49f))
    drawOval(skin, o(32f, 26f), s(36f, 40f))
    when (look.style) {
        AvatarHair.Short -> drawArc(hair, 180f, 180f, true, o(30f, 22f), s(40f, 34f))
        AvatarHair.Long, AvatarHair.Bob -> drawArc(hair, 180f, 180f, true, o(30f, 22f), s(40f, 36f))
        AvatarHair.Buzz -> drawArc(hair, 180f, 180f, true, o(31f, 25f), s(38f, 26f))
        AvatarHair.Bun -> {
            drawArc(hair, 180f, 180f, true, o(30f, 22f), s(40f, 34f))
            drawCircle(hair, 9f * u, o(50f, 20f))
        }
        AvatarHair.Curly -> {
            drawArc(hair, 180f, 180f, true, o(30f, 24f), s(40f, 30f))
            listOf(34f to 32f, 42f to 24f, 50f to 22f, 58f to 24f, 66f to 32f, 31f to 42f, 69f to 42f)
                .forEach { (x, y) -> drawCircle(hair, 8f * u, o(x, y)) }
        }
        AvatarHair.Beanie -> {
            val hat = Color(look.shirt)
            drawArc(hat, 180f, 180f, true, o(29f, 20f), s(42f, 34f))
            drawRoundRect(hat.copy(alpha = 0.75f), o(29f, 34f), s(42f, 7f), CornerRadius(3f * u))
            drawCircle(hat, 5f * u, o(50f, 19f))
        }
        AvatarHair.Spiky -> {
            val p =
                Path().apply {
                    moveTo(31f * u, 40f * u)
                    lineTo(33f * u, 22f * u)
                    lineTo(41f * u, 30f * u)
                    lineTo(47f * u, 16f * u)
                    lineTo(54f * u, 29f * u)
                    lineTo(62f * u, 19f * u)
                    lineTo(67f * u, 32f * u)
                    lineTo(69f * u, 40f * u)
                    close()
                }
            drawPath(p, hair)
        }
    }
    if (look.extra == AvatarExtra.Beard) {
        drawArc(hair, 0f, 180f, true, o(32f, 32f), s(36f, 34f))
    }
    val ink = if (look.extra == AvatarExtra.Beard) Color(0xFFFFE0D0) else Color(0xFF3E2723)
    drawCircle(Color(0xFF3E2723), 2.2f * u, o(43f, 47f))
    drawCircle(Color(0xFF3E2723), 2.2f * u, o(57f, 47f))
    drawArc(ink, 25f, 130f, false, o(43f, 49f), s(14f, 10f), style = Stroke(1.8f * u, cap = StrokeCap.Round))
    if (look.extra == AvatarExtra.Blush) {
        drawCircle(Color(0x44E57373), 3.4f * u, o(38f, 54f))
        drawCircle(Color(0x44E57373), 3.4f * u, o(62f, 54f))
    }
    if (look.extra == AvatarExtra.Glasses) {
        val frame = Stroke(1.6f * u)
        drawCircle(Color(0xFF37474F), 6f * u, o(43f, 47f), style = frame)
        drawCircle(Color(0xFF37474F), 6f * u, o(57f, 47f), style = frame)
        drawLine(Color(0xFF37474F), o(49f, 47f), o(51f, 47f), 1.6f * u)
    }
}

@Preview(widthDp = 360, heightDp = 260)
@Composable
private fun AvatarIllustrationGalleryPreview() =
    ProExpenseTheme {
        Column(Modifier.padding(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            (0 until AvatarIllustrationCount).chunked(6).forEach { row ->
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    row.forEach { Row(Modifier.size(48.dp).clip(CircleShape)) { AvatarIllustration(it) } }
                }
            }
        }
    }
