package com.arduia.expense.ui.design

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Popup
import androidx.compose.ui.window.PopupProperties
import com.arduia.expense.ui.theme.ProArtboard
import com.arduia.expense.ui.theme.ProExpenseTheme

private val MaxCardWidth = 420.dp

/**
 * A card that floats under its anchor (place it inside the anchor's parent). It is focusable, so a
 * tap outside or the system back button both call [onDismiss] before anything underneath moves.
 */
@Composable
fun ProAnchoredCard(
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier,
    anchorHeight: Dp = ProExpenseTheme.dimensions.touchTargetMin,
    /** Null spans the screen, up to 420dp. */
    width: Dp? = null,
    shape: Shape = ProExpenseTheme.shapes.card,
    contentPadding: Dp = ProExpenseTheme.dimensions.space12,
    content: @Composable ColumnScope.() -> Unit,
) {
    val colors = ProExpenseTheme.colors
    val dimens = ProExpenseTheme.dimensions
    val density = LocalDensity.current
    val screenWidth = LocalConfiguration.current.screenWidthDp.dp
    val cardWidth = width ?: (screenWidth - dimens.screenPadding * 2).coerceAtMost(MaxCardWidth)
    val bleed = dimens.space12
    val offset = with(density) { IntOffset((-bleed).roundToPx(), (anchorHeight - bleed).roundToPx()) }

    Popup(
        alignment = Alignment.TopStart,
        offset = offset,
        onDismissRequest = onDismiss,
        properties = PopupProperties(focusable = true),
    ) {
        Column(
            modifier =
                modifier
                    .width(cardWidth + bleed * 2)
                    .padding(bleed)
                    .proCardShadow(shape)
                    .clip(shape)
                    .border(1.dp, colors.line, shape)
                    .background(colors.surface)
                    .padding(contentPadding),
            content = content,
        )
    }
}

/** Small caps section label inside an anchored card. */
@Composable
fun ProCardSectionLabel(
    text: String,
    modifier: Modifier = Modifier,
) {
    Text(
        text = text,
        style = ProExpenseTheme.typography.eyebrow,
        color = ProExpenseTheme.colors.onSurfaceMuted,
        modifier = modifier.padding(ProExpenseTheme.dimensions.space6),
    )
}

@Preview(widthDp = ProArtboard.PIXEL_9_PRO_WIDTH_DP, showBackground = true)
@Composable
private fun AnchoredCardContentPreview() {
    ProExpenseTheme {
        Column(Modifier.padding(16.dp)) {
            ProCardSectionLabel("LANGUAGE")
            ProOptionRow(label = "English", selected = true, onClick = {})
        }
    }
}
