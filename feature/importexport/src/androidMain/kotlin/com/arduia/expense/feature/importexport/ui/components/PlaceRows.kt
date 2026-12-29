package com.arduia.expense.feature.importexport.ui.components

import androidx.compose.runtime.Composable
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.tooling.preview.Preview
import com.arduia.expense.feature.importexport.R
import com.arduia.expense.ui.design.ProGlyphTile
import com.arduia.expense.ui.design.ProIconGlyph
import com.arduia.expense.ui.design.ProMark
import com.arduia.expense.ui.design.ProMarkTile
import com.arduia.expense.ui.theme.ProArtboard
import com.arduia.expense.ui.theme.ProExpenseTheme

@Composable
internal fun DriveInfo(
    title: Int,
    line: String?,
) = InfoRow(stringResource(title), line = line, leading = { ProMarkTile(ProMark.GoogleDrive) })

@Composable
internal fun FileInfo(
    title: Int,
    line: String,
) = InfoRow(stringResource(title), line = line, leading = { ProGlyphTile(ProIconGlyph.Note) })

@Preview(widthDp = ProArtboard.PIXEL_9_PRO_WIDTH_DP)
@Composable
private fun PlaceRowsPreview() {
    ProExpenseTheme {
        RowsCard(
            listOf(
                { DriveInfo(R.string.clear_cloud_from, stringResource(R.string.clear_cloud_from_line)) },
                { FileInfo(R.string.clear_from_file, stringResource(R.string.clear_from_file_line)) },
            ),
        )
    }
}
