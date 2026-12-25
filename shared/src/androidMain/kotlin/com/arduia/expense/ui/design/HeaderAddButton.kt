package com.arduia.expense.ui.design

import androidx.compose.foundation.layout.heightIn
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.Density
import com.arduia.expense.ui.theme.ProArtboard
import com.arduia.expense.ui.theme.ProExpenseTheme

private const val ICON_ONLY_FONT_SCALE = 1.5f

/**
 * The main action of a list screen, at the end of its [ProFlatHeader] (REQ-UI-6 R7). The header slot never
 * shrinks, so at very large text only the plus shows and [text] is read aloud: the title keeps its width.
 */
@Composable
fun ProHeaderAddButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val dimens = ProExpenseTheme.dimensions
    val isIconOnly = LocalDensity.current.fontScale >= ICON_ONLY_FONT_SCALE
    ProButton(
        text = if (isIconOnly) "" else text,
        onClick = onClick,
        modifier = modifier.heightIn(min = dimens.backTileSize),
        size = ProButtonSize.Sm,
        leading = {
            ProIcon(
                glyph = ProIconGlyph.Plus,
                contentDescription = text.takeIf { isIconOnly },
                tint = ProExpenseTheme.colors.onPrimaryWarm,
                size = dimens.iconInline,
            )
        },
    )
}

@Preview(name = "ProHeaderAddButton", widthDp = ProArtboard.PIXEL_9_PRO_WIDTH_DP, showBackground = true)
@Composable
private fun ProHeaderAddButtonPreview() {
    ProExpenseTheme {
        ProFlatHeader(
            title = "Loans",
            eyebrow = "Loans & IOUs",
            onBack = {},
            trailing = { ProHeaderAddButton("New loan", {}) },
        )
    }
}

@Preview(name = "ProHeaderAddButton — 200% text", widthDp = ProArtboard.PIXEL_9_PRO_WIDTH_DP, showBackground = true)
@Composable
private fun ProHeaderAddButtonLargeTextPreview() {
    CompositionLocalProvider(LocalDensity provides Density(LocalDensity.current.density, fontScale = 2f)) {
        ProHeaderAddButtonPreview()
    }
}
