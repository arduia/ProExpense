package com.arduia.expense.ui.design

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.arduia.expense.ui.theme.ProArtboard
import com.arduia.expense.ui.theme.ProExpenseTheme
import kotlin.math.floor

/** The squares of a QR code. */
@Immutable
class ProQrSquares(
    val size: Int,
    private val dark: BooleanArray,
) {
    fun isDark(
        x: Int,
        y: Int,
    ): Boolean = dark[y * size + x]
}

/** A QR code to be scanned. Black on white in the dark theme too, because many cameras do not read the reverse. */
@Composable
fun ProQrCard(
    /** Null while it is being made; the card keeps its size. */
    squares: ProQrSquares?,
    description: String,
    modifier: Modifier = Modifier,
) {
    val dimens = ProExpenseTheme.dimensions
    val shape = ProExpenseTheme.shapes.card
    Box(
        modifier =
            modifier
                .fillMaxWidth()
                .background(Color.White, shape)
                .border(1.dp, ProExpenseTheme.colors.line, shape)
                .padding(dimens.space16),
        contentAlignment = Alignment.Center,
    ) {
        Box(
            Modifier
                .widthIn(max = dimens.qrCode)
                .fillMaxWidth()
                .aspectRatio(1f)
                .semantics {
                    role = Role.Image
                    contentDescription = description
                },
            contentAlignment = Alignment.Center,
        ) {
            if (squares != null) Box(Modifier.fillMaxSize().drawBehind { drawSquares(squares) })
        }
    }
}

/** Whole pixels only: a blurred edge between two squares makes a code harder to read. */
private fun DrawScope.drawSquares(squares: ProQrSquares) {
    val side = floor(size.width / squares.size).coerceAtLeast(1f)
    val start = floor((size.width - side * squares.size) / 2)
    for (y in 0 until squares.size) {
        for (x in 0 until squares.size) {
            if (squares.isDark(x, y)) {
                drawRect(Color.Black, Offset(start + x * side, start + y * side), Size(side, side))
            }
        }
    }
}

@Preview(name = "QR card", widthDp = ProArtboard.PIXEL_9_PRO_WIDTH_DP, showBackground = true)
@Composable
private fun ProQrCardPreview() {
    val size = 21
    ProExpenseTheme {
        ProQrCard(ProQrSquares(size, BooleanArray(size * size) { it % 3 == 0 }), "Your code")
    }
}
