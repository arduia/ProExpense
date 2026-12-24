package com.arduia.expense.feature.reports.file

import android.content.Context
import android.graphics.Canvas
import com.arduia.expense.feature.reports.ReportDocument
import com.arduia.expense.feature.reports.ReportPaper
import java.util.Locale

private const val PAGE_MARGIN = 40f
private const val PICTURE_MARGIN = 24f
private const val FOOT_GAP = 16f

/** A sheet in points; a null [height] is one endless page as long as what it holds. */
class ReportSheet(
    val width: Float,
    val height: Float?,
    val margin: Float,
) {
    companion object {
        private val a4 = ReportSheet(width = 595f, height = 842f, margin = PAGE_MARGIN)
        private val letter = ReportSheet(width = 612f, height = 792f, margin = PAGE_MARGIN)

        fun of(paper: ReportPaper): ReportSheet = if (paper == ReportPaper.Letter) letter else a4

        /** As wide as a phone, so it reads in a chat without zooming. */
        val picture = ReportSheet(width = 360f, height = null, margin = PICTURE_MARGIN)
    }
}

/** A document laid out on sheets; drawing it on paper or on a picture is the same drawing. */
class ReportPages(
    context: Context,
    document: ReportDocument,
    private val sheet: ReportSheet,
    locale: Locale,
    private val pageNumber: (page: Int, of: Int) -> String,
) {
    private val pieces =
        ReportPieces(document, ReportType(context, locale), sheet.margin, sheet.width - sheet.margin * 2)
    private val room =
        sheet.height?.let { it - sheet.margin * 2 - FOOT_GAP - pieces.foot("").height } ?: Float.MAX_VALUE
    private val pages: List<List<ReportPiece>> = layOut(document)

    val count: Int get() = pages.size
    val width: Float get() = sheet.width
    val height: Float =
        sheet.height ?: (pages.single().heights() + FOOT_GAP * 2 + pieces.foot(null).height + sheet.margin * 2)

    fun draw(
        canvas: Canvas,
        page: Int,
    ) {
        canvas.drawColor(ReportInk.PAPER)
        if (page == 0) ReportMark.draw(canvas, sheet.width, radius = sheet.height?.div(2) ?: sheet.width)
        var top = sheet.margin
        pages[page].forEach {
            it.draw(canvas, top)
            top += it.height
        }
        val foot = pieces.foot(if (sheet.height == null) null else pageNumber(page + 1, count))
        foot.draw(canvas, height - sheet.margin - foot.height)
    }

    private fun layOut(document: ReportDocument): List<List<ReportPiece>> {
        val report = pieces.sections()
        val table = document.entries ?: return fill(pieces.head() + report)
        val head = pieces.tableHead(table)
        val rows = pieces.rows(table)
        return when {
            sheet.height == null -> listOf(pieces.head() + report + spacer() + head + rows)
            report.isEmpty() -> fill(pieces.head() + spacer() + head + rows, repeated = head)
            else -> fill(pieces.head() + report) + fill(listOf(head) + rows, repeated = head)
        }
    }

    /** A new page begins where the next piece, with whatever it must stay beside, no longer fits. */
    private fun fill(
        all: List<ReportPiece>,
        repeated: ReportPiece? = null,
    ): List<List<ReportPiece>> {
        val filled = mutableListOf(mutableListOf<ReportPiece>())
        var used = 0f
        all.forEachIndexed { index, piece ->
            val together = piece.height + if (piece.keepsNext) all.getOrNull(index + 1)?.height ?: 0f else 0f
            if (used + together > room && filled.last().isNotEmpty()) {
                filled += listOfNotNull(repeated).toMutableList()
                used = filled.last().heights()
            }
            filled.last() += piece
            used += piece.height
        }
        return filled
    }

    private fun spacer() = ReportPiece(FOOT_GAP) { _, _ -> }

    private fun List<ReportPiece>.heights(): Float = sumOf { it.height.toDouble() }.toFloat()
}
