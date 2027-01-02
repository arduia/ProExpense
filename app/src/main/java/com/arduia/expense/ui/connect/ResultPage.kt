package com.arduia.expense.ui.connect

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import com.arduia.expense.ui.design.ProButtonVariant
import com.arduia.expense.ui.design.ProFlatHeader
import com.arduia.expense.ui.design.ProGlyphTile
import com.arduia.expense.ui.design.ProGlyphTone
import com.arduia.expense.ui.design.ProIconGlyph
import com.arduia.expense.ui.design.ProRowTile
import com.arduia.expense.ui.design.ProSheetButton
import com.arduia.expense.ui.design.ProSheetButtons
import com.arduia.expense.ui.theme.ProArtboard
import com.arduia.expense.ui.theme.ProExpenseTheme

/** How far down the message starts, as a part of the page's height. */
private const val MESSAGE_AT = 0.24f

internal class ResultAction(
    val text: String,
    val onClick: () -> Unit,
)

/** A page with one thing to say: tile, title, a sentence and what to do next. It scrolls when it does not fit. */
@Composable
internal fun ResultPage(
    header: String,
    onBack: () -> Unit,
    tile: ProRowTile,
    title: String,
    line: String,
    primary: ResultAction? = null,
    secondary: ResultAction? = null,
) {
    val dimens = ProExpenseTheme.dimensions
    val colors = ProExpenseTheme.colors
    Column(
        Modifier
            .fillMaxSize()
            .background(colors.paper)
            .statusBarsPadding()
            .navigationBarsPadding(),
    ) {
        ProFlatHeader(title = header, onBack = onBack)
        BoxWithConstraints(Modifier.weight(1f).fillMaxWidth()) {
            val top = maxHeight * MESSAGE_AT
            Column(
                modifier =
                    Modifier
                        .verticalScroll(rememberScrollState())
                        .heightIn(min = maxHeight)
                        .fillMaxWidth()
                        .padding(horizontal = dimens.screenPadding)
                        .padding(top = top, bottom = dimens.space20),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(dimens.space24),
            ) {
                Column(
                    modifier = Modifier.semantics(mergeDescendants = true) { liveRegion = LiveRegionMode.Polite },
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(dimens.space8),
                ) {
                    ProGlyphTile(tile.glyph, tile.tone)
                    Text(
                        text = title,
                        style = ProExpenseTheme.typography.sheetTitle,
                        color = colors.onSurface,
                        textAlign = TextAlign.Center,
                        modifier = Modifier.padding(top = dimens.space8).semantics { heading() },
                    )
                    Text(
                        text = line,
                        style = ProExpenseTheme.typography.body,
                        color = colors.onSurfaceMuted,
                        textAlign = TextAlign.Center,
                    )
                }
                ProSheetButtons {
                    primary?.let { ProSheetButton(it.text, it.onClick) }
                    secondary?.let {
                        val variant = if (primary == null) ProButtonVariant.Primary else ProButtonVariant.SecondaryAccent
                        ProSheetButton(it.text, it.onClick, variant = variant)
                    }
                }
            }
        }
    }
}

@Preview(name = "Result page", widthDp = ProArtboard.PIXEL_9_PRO_WIDTH_DP, heightDp = ProArtboard.PIXEL_9_PRO_HEIGHT_DP)
@Composable
private fun ResultPagePreview() {
    ProExpenseTheme {
        ResultPage(
            header = "Connect",
            onBack = {},
            tile = ProRowTile(ProIconGlyph.Exclaim, ProGlyphTone.Attention),
            title = "This file is too old",
            line = "Ask Ken to send a new one. A file works for 7 days.",
            primary = ResultAction("Open another file") {},
            secondary = ResultAction("Close") {},
        )
    }
}
