package com.arduia.expense.testing

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Canvas
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.Paint

/** A drawn stand-in for a person's photo, the same on every machine. */
internal fun testPhoto() =
    ImageBitmap(64, 64).also { bitmap ->
        Canvas(bitmap).apply {
            drawRect(0f, 0f, 64f, 64f, Paint().apply { color = Color(0xFF8FB8A8) })
            drawCircle(Offset(32f, 26f), 12f, Paint().apply { color = Color(0xFFF3D9C4) })
            drawCircle(Offset(32f, 62f), 22f, Paint().apply { color = Color(0xFF3E5C76) })
        }
    }
