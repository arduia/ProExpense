package com.arduia.expense.feature.reports.file

import android.content.Context
import android.graphics.Typeface
import android.os.Build
import android.text.Layout
import android.text.StaticLayout
import android.text.TextPaint
import androidx.core.content.res.ResourcesCompat
import java.util.Locale
import com.arduia.expense.shared.R as SharedR

/** Paper is white in every theme, so a file never takes the app's colours of the moment. */
internal object ReportInk {
    const val PAPER = 0xFFFFFFFF.toInt()
    const val TEXT = 0xFF212121.toInt()
    const val QUIET = 0xFF616161.toInt()
    const val LINE = 0xFFEEEEEE.toInt()
    const val BAR = 0xFF0277BD.toInt()
}

/** The app's own typeface on paper, in points. */
internal class ReportType(
    context: Context,
    private val locale: Locale,
) {
    /** Prompt has Thai letters in every weight; elsewhere the phone fills in what Manrope lacks. */
    private val isThai = locale.language == "th"
    private val medium = context.face(if (isThai) SharedR.font.prompt_medium else SharedR.font.manrope_variable)
    private val strong = context.face(if (isThai) SharedR.font.prompt_semibold else SharedR.font.manrope_variable)

    private fun Context.face(id: Int): Typeface = ResourcesCompat.getFont(this, id) ?: Typeface.DEFAULT

    val title = paint(TITLE_SIZE, BOLD)
    val section = paint(SECTION_SIZE, BOLD)
    val table = paint(TABLE_SIZE, BOLD)
    val line = paint(LINE_SIZE, MEDIUM)
    val quietLine = paint(LINE_SIZE, MEDIUM, ReportInk.QUIET)
    val value = paint(LINE_SIZE, SEMI_BOLD)
    val cell = paint(CELL_SIZE, MEDIUM)
    val quietCell = paint(CELL_SIZE, MEDIUM, ReportInk.QUIET)
    val cellValue = paint(CELL_SIZE, SEMI_BOLD)
    val foot = paint(FOOT_SIZE, MEDIUM, ReportInk.QUIET)

    private fun paint(
        size: Float,
        weight: Int,
        ink: Int = ReportInk.TEXT,
    ) = TextPaint(TextPaint.ANTI_ALIAS_FLAG or TextPaint.SUBPIXEL_TEXT_FLAG).apply {
        textSize = size
        color = ink
        val face = if (weight >= SEMI_BOLD) strong else medium
        // The weight also reaches the phone's own letters, such as Myanmar ones.
        typeface = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) Typeface.create(face, weight, false) else face
        textLocale = locale
        when {
            isThai -> Unit
            Build.VERSION.SDK_INT >= Build.VERSION_CODES.O -> fontVariationSettings = "'wght' $weight"
            else -> isFakeBoldText = weight >= SEMI_BOLD
        }
    }

    private companion object {
        const val TITLE_SIZE = 21f
        const val TABLE_SIZE = 14f
        const val SECTION_SIZE = 12.5f
        const val LINE_SIZE = 11f
        const val CELL_SIZE = 10f
        const val FOOT_SIZE = 9f
        const val MEDIUM = 500
        const val SEMI_BOLD = 600
        const val BOLD = 700
    }
}

/** Text that wraps inside [width]; an end-aligned one holds amounts. */
internal fun wrapped(
    text: String,
    paint: TextPaint,
    width: Float,
    isAtEnd: Boolean = false,
): StaticLayout =
    StaticLayout.Builder
        .obtain(text, 0, text.length, paint, width.toInt().coerceAtLeast(1))
        .setAlignment(if (isAtEnd) Layout.Alignment.ALIGN_OPPOSITE else Layout.Alignment.ALIGN_NORMAL)
        .setIncludePad(false)
        .build()

internal fun TextPaint.widthOf(text: String): Float = measureText(text) + 1
