package com.arduia.expense.ui.theme

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.compositeOver
import androidx.compose.ui.graphics.luminance
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/** REQ-UI-7 R5, C4: wherever a two-shade icon stands, its main shade meets 4.5:1 and its second 3:1. */
class DuoContrastTest {
    @Test
    fun light() = check(ProLightColors)

    @Test
    fun dark() = check(ProDarkColors)

    @Test
    fun r1_everyToneHasItsOwnPair() =
        listOf(ProLightColors, ProDarkColors).forEach { colors ->
            assertEquals(
                ProDuoTone.entries.size,
                ProDuoTone.entries
                    .map(colors::duo)
                    .distinct()
                    .size,
            )
        }

    private fun check(colors: ProColors) =
        ProDuoTone.entries.forEach { tone ->
            val badges = listOf("tile" to colors.surface, "badge" to colors.primaryTint.compositeOver(colors.surface))
            val message = "message" to colors.primaryTint.compositeOver(colors.paper)
            val entry = "entry" to colors.splitTint.compositeOver(colors.surface)
            val grounds = badges + listOf(message, entry).filter { (name, _) -> name == tone.ownGround }
            grounds.forEach { (name, ground) ->
                assertRatio("$tone main on $name", contrast(colors.duo(tone).main, ground), MAIN_RATIO)
                assertRatio("$tone second on $name", contrast(colors.duo(tone).second, ground), SECOND_RATIO)
            }
        }

    private val ProDuoTone.ownGround: String
        get() =
            when (this) {
                ProDuoTone.Friends -> "message"
                ProDuoTone.Split -> "entry"
                else -> ""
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
        const val MAIN_RATIO = 4.5f
        const val SECOND_RATIO = 3f
        const val OFFSET = 0.05f
    }
}
