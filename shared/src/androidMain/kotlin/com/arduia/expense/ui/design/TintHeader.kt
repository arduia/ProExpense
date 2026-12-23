package com.arduia.expense.ui.design

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.arduia.expense.ui.theme.ProArtboard
import com.arduia.expense.ui.theme.ProExpenseTheme

private val TintHeight = 140.dp
private const val TINT_MID = 0.6f

/**
 * The light blue wash behind a tab screen's header (canvas VBHeader, Blue Banking v2). Applied to
 * the screen's root so the wash also sits behind whatever card the header floats over.
 */
@Composable
fun Modifier.proHeaderTint(height: Dp = TintHeight): Modifier {
    val colors = ProExpenseTheme.colors
    val top = colors.primaryTint
    val mid = colors.primaryTintSoft
    val paper = colors.paper
    return drawBehind {
        val h = height.toPx().coerceAtMost(size.height)
        drawRect(
            brush = Brush.verticalGradient(0f to top, TINT_MID to mid, 1f to paper, endY = h),
            size = size.copy(height = h),
        )
    }
}

/**
 * Tab-screen header: mono eyebrow over a large title, with trailing circle actions. Replaces the
 * old blue [ProGradientHeader] on Journal, Events and More.
 */
@Composable
fun ProTintHeader(
    title: String,
    modifier: Modifier = Modifier,
    eyebrow: String? = null,
    /** Shows [eyebrow] as written, for figures and names rather than a section label. */
    eyebrowAsWritten: Boolean = false,
    actions: @Composable RowScope.() -> Unit = {},
) {
    val colors = ProExpenseTheme.colors
    val dimens = ProExpenseTheme.dimensions
    val typography = ProExpenseTheme.typography
    Row(
        modifier =
            modifier
                .fillMaxWidth()
                .statusBarsPadding()
                .padding(horizontal = dimens.screenPadding)
                .padding(top = dimens.space14),
        verticalAlignment = Alignment.Top,
    ) {
        Column(modifier = Modifier.weight(1f).padding(top = dimens.space4)) {
            if (eyebrow != null) {
                Text(
                    text = if (eyebrowAsWritten) eyebrow else eyebrow.uppercase(),
                    style = if (eyebrowAsWritten) typography.monoFigure else typography.eyebrow,
                    color = colors.primaryText,
                    maxLines = if (eyebrowAsWritten) 2 else 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            Text(
                text = title,
                style = typography.profileScreenTitle,
                color = colors.onPrimaryTint,
                modifier = Modifier.padding(top = dimens.space2),
            )
        }
        Row(
            horizontalArrangement = Arrangement.spacedBy(dimens.space4),
            verticalAlignment = Alignment.CenterVertically,
            content = actions,
        )
    }
}

/** 44dp white circle action used in tint headers; keeps the 48dp touch target. */
@Composable
fun ProHeaderCircleButton(
    glyph: ProIconGlyph,
    contentDescription: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = ProExpenseTheme.colors
    val dimens = ProExpenseTheme.dimensions
    Box(
        modifier = modifier.proIconClickable(onClick = onClick),
        contentAlignment = Alignment.Center,
    ) {
        Box(
            modifier =
                Modifier
                    .size(dimens.space44)
                    .clip(CircleShape)
                    .border(BorderStroke(1.dp, colors.line), CircleShape)
                    .background(colors.surface),
            contentAlignment = Alignment.Center,
        ) {
            ProIcon(
                glyph = glyph,
                contentDescription = contentDescription,
                tint = colors.onPrimaryTint,
                size = dimens.iconInline,
            )
        }
    }
}

@Preview(name = "ProTintHeader", widthDp = ProArtboard.PIXEL_9_PRO_WIDTH_DP, heightDp = 160, showBackground = true)
@Composable
private fun ProTintHeaderPreview() {
    ProExpenseTheme {
        Box(Modifier.fillMaxWidth().background(ProExpenseTheme.colors.paper).proHeaderTint()) {
            ProTintHeader(title = "Journal", eyebrow = "May · $80.90 · 6 entries") {
                ProHeaderCircleButton(ProIconGlyph.Search, "Search", {})
                ProHeaderCircleButton(ProIconGlyph.Calendar, "Date range", {})
            }
        }
    }
}

@Preview(
    name = "ProTintHeader dark",
    widthDp = ProArtboard.PIXEL_9_PRO_WIDTH_DP,
    heightDp = 160,
    showBackground = true,
    uiMode = android.content.res.Configuration.UI_MODE_NIGHT_YES,
)
@Composable
private fun ProTintHeaderDarkPreview() {
    ProExpenseTheme(darkTheme = true) {
        Box(Modifier.fillMaxWidth().background(ProExpenseTheme.colors.paper).proHeaderTint()) {
            ProTintHeader(title = "More", eyebrow = "Settings & extras")
        }
    }
}
