package com.arduia.expense.ui.theme

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.compositeOver
import androidx.compose.ui.graphics.luminance
import org.junit.Assert.assertTrue
import org.junit.Test

/** REQ-UI-5 R13: on the toast bar, text and action meet 4.5:1 and icons 3:1 on their disc. */
class ToastContrastTest {
    @Test
    fun light() = check(ProLightColors)

    @Test
    fun dark() = check(ProDarkColors)

    private fun check(colors: ProColors) =
        with(colors) {
            listOf("text" to paper, "detail" to toastDetail, "action" to toastAction).forEach { (name, color) ->
                assertRatio(name, contrast(color, onSurface), TEXT_RATIO)
            }
            val disc = toastDisc.compositeOver(onSurface)
            listOf("done" to toastDone, "info" to toastInfo, "problem" to toastProblem).forEach { (name, color) ->
                assertRatio(name, contrast(color, disc), ICON_RATIO)
            }
        }

    private fun assertRatio(
        name: String,
        ratio: Float,
        least: Float,
    ) = assertTrue("$name is $ratio:1, needs $least:1", ratio >= least)

    private fun contrast(
        a: Color,
        b: Color,
    ): Float {
        val (dark, light) = listOf(a.luminance(), b.luminance()).sorted()
        return (light + OFFSET) / (dark + OFFSET)
    }

    private companion object {
        const val TEXT_RATIO = 4.5f
        const val ICON_RATIO = 3f
        const val OFFSET = 0.05f
    }
}
