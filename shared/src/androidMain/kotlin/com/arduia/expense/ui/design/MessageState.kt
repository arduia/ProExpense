package com.arduia.expense.ui.design

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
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
import com.arduia.expense.ui.theme.ProArtboard
import com.arduia.expense.ui.theme.ProExpenseTheme

/** A labelled step offered by a [ProMessageState]. */
class ProMessageAction(
    val label: String,
    val onClick: () -> Unit,
)

/**
 * Tells why a list is empty or could not be read, and what to do next: icon disc, title, one line and up
 * to two actions. Place it inside the scrolling list, so large text and short screens never clip an action.
 */
@Composable
fun ProMessageState(
    glyph: ProGlyph,
    title: String,
    body: String?,
    modifier: Modifier = Modifier,
    primary: ProMessageAction? = null,
    secondary: ProMessageAction? = null,
) {
    val colors = ProExpenseTheme.colors
    val dimens = ProExpenseTheme.dimensions
    val typography = ProExpenseTheme.typography
    Column(
        modifier =
            modifier
                .fillMaxWidth()
                .padding(horizontal = dimens.screenPadding + dimens.space18)
                .padding(top = dimens.space44)
                .semantics { liveRegion = LiveRegionMode.Polite },
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Box(
            modifier = Modifier.size(dimens.messageIconDisc).background(colors.primaryTint, CircleShape),
            contentAlignment = Alignment.Center,
        ) {
            val size = if (glyph is ProDuoGlyph) dimens.duoMessage else dimens.messageIconGlyph
            ProAnyIcon(glyph = glyph, tint = colors.primaryText, size = size)
        }
        Text(
            text = title,
            style = typography.messageTitle,
            color = colors.onSurface,
            textAlign = TextAlign.Center,
            modifier = Modifier.padding(top = dimens.space16).semantics { heading() },
        )
        if (body != null) {
            Text(
                text = body,
                style = typography.body,
                color = colors.onSurfaceMuted,
                textAlign = TextAlign.Center,
                modifier = Modifier.padding(top = dimens.space6),
            )
        }
        if (primary != null) {
            ProPillButton(
                text = primary.label,
                onClick = primary.onClick,
                modifier = Modifier.padding(top = dimens.space18),
            )
        }
        if (secondary != null) {
            ProTextAction(
                text = secondary.label,
                onClick = secondary.onClick,
                style = typography.bodySemiBold,
                color = colors.primaryText,
                modifier = Modifier.padding(top = dimens.space6),
            )
        }
    }
}

@Preview(name = "Message with two actions", widthDp = ProArtboard.PIXEL_9_PRO_WIDTH_DP, showBackground = true)
@Composable
private fun ProMessageStatePreview() {
    ProExpenseTheme {
        ProMessageState(
            glyph = ProIconGlyph.Journal,
            title = "Nothing logged this week",
            body = "Your last entry before this week is on Apr 17.",
            primary = ProMessageAction("Go to Apr 17") {},
            secondary = ProMessageAction("Add entry") {},
        )
    }
}

@Preview(name = "Message only", widthDp = ProArtboard.PIXEL_9_PRO_WIDTH_DP, showBackground = true)
@Composable
private fun ProMessageStatePlainPreview() {
    ProExpenseTheme {
        ProMessageState(
            glyph = ProIconGlyph.Search,
            title = "No matches for “cofee”",
            body = "Try a shorter word, an amount, a category or a name.",
        )
    }
}
