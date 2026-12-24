package com.arduia.expense.feature.reports.file

import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.Path
import androidx.core.graphics.ColorUtils
import androidx.core.graphics.withClip
import androidx.core.graphics.withTranslation
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.pow
import kotlin.math.sin

/**
 * The app's logo woven from fine pale lines, like the ground of a banknote: a signature in the corner of a report.
 * Real lines in solid tints, so it stays sharp in print. Everything is
 * measured in a quarter of a circle with a radius of [RADIUS] units and drawn as large as the paper asks for.
 */
internal object ReportMark {
    /** From the middle of the logo to the right and upper edge; the logo is whole. */
    private const val FROM_EDGE = 64f

    private const val RADIUS = 240f

    // The launcher icon's own frame, in its units, and how large a unit is here.
    private const val UNIT = 1.1f
    private const val FRAME = 38f * UNIT
    private const val HALF_BAND = 6f * UNIT
    private const val KNOB = 10f * UNIT

    private const val STEPS = 360
    private const val LINE = 0.27f
    private const val GROUND_RINGS = 40
    private const val GROUND_FIRST = 8f
    private const val GROUND_GAP = 4.8f
    private const val GROUND_FAINTEST = 0.055f
    private const val GROUND_STRONGEST = 0.065f
    private const val LOGO_RINGS = 19
    private const val LOGO_FIRST = 30f
    private const val LOGO_GAP = 1.7f
    private const val LOGO_TINT = 0.1f

    private val pen =
        Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.STROKE
            strokeWidth = LINE
        }

    fun draw(
        canvas: Canvas,
        paperWidth: Float,
        radius: Float,
    ) {
        // A long picture is drawn in many strips and only the first ones hold the signature.
        if (canvas.clipBounds.top > radius) return
        canvas.withTranslation(paperWidth, 0f) {
            scale(radius / RADIUS, radius / RADIUS)
            withClip(Path().apply { addCircle(0f, 0f, RADIUS, Path.Direction.CW) }) {
                withTranslation(-FROM_EDGE, FROM_EDGE) {
                    drawGround()
                    withClip(logo()) { drawLogo() }
                }
            }
        }
    }

    private fun Canvas.drawGround() =
        repeat(GROUND_RINGS) { index ->
            val nearness = 1f - index.toFloat() / GROUND_RINGS
            pen.color = tint(GROUND_FAINTEST + (GROUND_STRONGEST - GROUND_FAINTEST) * nearness)
            val wave = Wave(height = 1.2f + index * 0.13f, count = 24, turn = index * 0.22f)
            val radius = GROUND_FIRST + index * GROUND_GAP
            drawPath(ring(radius, roundness = 3.2f, wave), pen)
            drawPath(ring(radius, roundness = 3.2f, wave.copy(turn = wave.turn + PI.toFloat())), pen)
        }

    private fun Canvas.drawLogo() {
        pen.color = tint(LOGO_TINT)
        repeat(LOGO_RINGS) { index ->
            val wave = Wave(height = 0.9f, count = 30, turn = index * 0.5f)
            drawPath(ring(LOGO_FIRST + index * LOGO_GAP, roundness = 5f, wave), pen)
        }
    }

    private data class Wave(
        val height: Float,
        val count: Int,
        val turn: Float,
    )

    private fun tint(strength: Float) = ColorUtils.blendARGB(ReportInk.PAPER, ReportInk.BAR, strength)

    /** A closed line between a circle (roundness 2) and a square, with [wave] on it. */
    private fun ring(
        radius: Float,
        roundness: Float,
        wave: Wave,
    ) = Path().apply {
        repeat(STEPS) { step ->
            val angle = 2 * PI.toFloat() * step / STEPS
            val x = cos(angle)
            val y = sin(angle)
            val square = (abs(x).pow(roundness) + abs(y).pow(roundness)).pow(1 / roundness)
            val far = radius / square + wave.height * sin(wave.count * angle + wave.turn)
            if (step == 0) moveTo(far * x, far * y) else lineTo(far * x, far * y)
        }
        close()
    }

    private fun logo(): Path {
        val outer = FRAME + HALF_BAND
        val inner = FRAME - HALF_BAND
        val knobs = Path()
        for (x in listOf(-FRAME, FRAME)) {
            for (y in listOf(-FRAME, FRAME)) knobs.addCircle(x, y, KNOB, Path.Direction.CW)
        }
        return Path().apply {
            addRect(-outer, -outer, outer, outer, Path.Direction.CW)
            addRect(-inner, -inner, inner, inner, Path.Direction.CCW)
            op(knobs, Path.Op.UNION)
        }
    }
}
