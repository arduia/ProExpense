package com.arduia.expense.feature.reports.file

import android.graphics.Canvas
import android.graphics.Paint
import android.text.Layout
import androidx.core.graphics.withTranslation
import com.arduia.expense.feature.reports.ReportDocument
import com.arduia.expense.feature.reports.ReportSection
import com.arduia.expense.feature.reports.ReportTable
import com.arduia.expense.feature.reports.ReportTableRow
import com.arduia.expense.feature.reports.ReportTextLine

private const val LINE_PADDING = 3.5f
private const val CELL_PADDING = 4f
private const val SECTION_ABOVE = 15f
private const val SECTION_BELOW = 5f
private const val TABLE_BELOW = 8f
private const val COLUMN_GAP = 10f
private const val BAR_HEIGHT = 8f
private const val BAR_CORNER = 3f
private const val RULE = 1f
private const val LARGEST_VALUE = 0.55f
private const val LARGEST_LABEL = 0.32f
private const val LARGEST_CATEGORY = 0.24f

/** Something that is never broken over two pages. */
internal class ReportPiece(
    val height: Float,
    /** A heading stays with what it names. */
    val keepsNext: Boolean = false,
    val draw: (canvas: Canvas, top: Float) -> Unit,
)

/** Cuts a document into pieces that are as wide as the paper between its margins. */
internal class ReportPieces(
    private val document: ReportDocument,
    private val type: ReportType,
    private val left: Float,
    private val width: Float,
) {
    private val rule =
        Paint().apply {
            color = ReportInk.LINE
            strokeWidth = RULE
        }
    private val bar =
        Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = ReportInk.BAR
        }

    fun head(): List<ReportPiece> =
        listOf(
            text(wrapped(document.title, type.title, width)),
            text(wrapped("${document.dates} · ${document.currencies}", type.quietLine, width)),
        )

    fun sections(): List<ReportPiece> =
        document.sections.flatMap { section ->
            val title = text(wrapped(section.title, type.section, width), SECTION_ABOVE, SECTION_BELOW, keepsNext = true)
            listOf(title) + if (section.lines.any { it.bar != null }) bars(section) else section.lines.map(::line)
        }

    fun tableHead(table: ReportTable): ReportPiece = text(wrapped(table.title, type.table, width), below = TABLE_BELOW, keepsNext = true)

    fun rows(table: ReportTable): List<ReportPiece> {
        val columns = Columns(table.rows)
        return table.rows.map { row(it, columns) }
    }

    fun foot(page: String?): ReportPiece {
        val maker = wrapped(document.madeOn, type.foot, width - type.foot.widthOf(page.orEmpty()) - COLUMN_GAP)
        val number = page?.let { wrapped(it, type.foot, width, isAtEnd = true) }
        return ReportPiece(maker.height.toFloat()) { canvas, top ->
            canvas.draw(maker, left, top)
            number?.let { canvas.draw(it, left, top) }
        }
    }

    private fun text(
        words: Layout,
        above: Float = 0f,
        below: Float = 0f,
        keepsNext: Boolean = false,
    ) = ReportPiece(above + words.height + below, keepsNext) { canvas, top -> canvas.draw(words, left, top + above) }

    private fun line(line: ReportTextLine): ReportPiece {
        val room = minOf(type.value.widthOf(line.value), width * LARGEST_VALUE)
        val value = wrapped(line.value, type.value, room, isAtEnd = true)
        val label = wrapped(line.label, type.line, width - room - COLUMN_GAP)
        return ReportPiece(maxOf(value.height, label.height) + LINE_PADDING * 2) { canvas, top ->
            canvas.draw(label, left, top + LINE_PADDING)
            canvas.draw(value, left + width - room, top + LINE_PADDING)
        }
    }

    /** All bars of a section start and end at the same place, or their lengths could not be compared. */
    private fun bars(section: ReportSection): List<ReportPiece> {
        val valueWidth = section.lines.maxOf { type.value.widthOf(it.value) }.coerceAtMost(width * LARGEST_VALUE)
        val labelWidth = section.lines.maxOf { type.line.widthOf(it.label) }.coerceAtMost(width * LARGEST_LABEL)
        val start = left + labelWidth + COLUMN_GAP
        val longest = width - labelWidth - valueWidth - COLUMN_GAP * 2
        return section.lines.map { line ->
            val label = wrapped(line.label, type.line, labelWidth)
            val value = wrapped(line.value, type.value, valueWidth, isAtEnd = true)
            val height = maxOf(value.height, label.height) + LINE_PADDING * 2
            ReportPiece(height) { canvas, top ->
                canvas.draw(label, left, top + LINE_PADDING)
                canvas.draw(value, left + width - valueWidth, top + LINE_PADDING)
                val barTop = top + (height - BAR_HEIGHT) / 2
                val end = start + maxOf(longest * (line.bar ?: 0f), BAR_CORNER)
                canvas.drawRoundRect(start, barTop, end, barTop + BAR_HEIGHT, BAR_CORNER, BAR_CORNER, bar)
            }
        }
    }

    private inner class Columns(
        rows: List<ReportTableRow>,
    ) {
        val day = rows.maxOf { type.quietCell.widthOf(it.day) }.coerceAtMost(width * LARGEST_CATEGORY)
        val amount = rows.maxOf { type.cellValue.widthOf(it.amount) }.coerceAtMost(width * LARGEST_LABEL)
        private val own = rows.maxOf { type.quietCell.widthOf(it.category) }.coerceAtMost(width * LARGEST_CATEGORY)
        private val room = width - day - amount - COLUMN_GAP * GAPS

        /** Room the names do not need is shared, so a category is not read across an empty page. */
        val title = (rows.maxOf { type.cell.widthOf(it.title) } + room - own).div(2).coerceAtMost(room - own)
        val category = room - title
    }

    private fun row(
        row: ReportTableRow,
        columns: Columns,
    ): ReportPiece {
        val day = wrapped(row.day, type.quietCell, columns.day)
        // Without a category of its own the name may use that room too.
        val room = if (row.category.isEmpty()) columns.title + COLUMN_GAP + columns.category else columns.title
        val title = wrapped(row.title, type.cell, room)
        val category = wrapped(row.category, type.quietCell, columns.category)
        val amount = wrapped(row.amount, type.cellValue, columns.amount, isAtEnd = true)
        val height = listOf(day, title, category, amount).maxOf { it.height } + CELL_PADDING * 2 + RULE
        val titleLeft = left + columns.day + COLUMN_GAP
        return ReportPiece(height) { canvas, top ->
            canvas.draw(day, left, top + CELL_PADDING)
            canvas.draw(title, titleLeft, top + CELL_PADDING)
            canvas.draw(category, titleLeft + columns.title + COLUMN_GAP, top + CELL_PADDING)
            canvas.draw(amount, left + width - columns.amount, top + CELL_PADDING)
            canvas.drawLine(left, top + height - RULE / 2, left + width, top + height - RULE / 2, rule)
        }
    }

    private fun Canvas.draw(
        words: Layout,
        x: Float,
        y: Float,
    ) = withTranslation(x, y) { words.draw(this) }

    private companion object {
        const val GAPS = 3
    }
}
