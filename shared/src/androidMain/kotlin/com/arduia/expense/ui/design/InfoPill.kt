package com.arduia.expense.ui.design

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.arduia.expense.ui.theme.ProExpenseTheme

enum class ProInfoPillTone { Info, Neutral, Warning }

/** A small label inside a row, never tappable on its own. */
@Composable
fun ProInfoPill(
    text: String,
    tone: ProInfoPillTone,
    modifier: Modifier = Modifier,
) {
    val colors = ProExpenseTheme.colors
    val dimens = ProExpenseTheme.dimensions
    val (fill, ink) =
        when (tone) {
            ProInfoPillTone.Info -> colors.primaryTint to colors.onPrimaryTint
            ProInfoPillTone.Neutral -> colors.paperAlt to colors.onSurfaceVariant
            ProInfoPillTone.Warning -> colors.warningTint to colors.warning
        }
    Text(
        text = text,
        style = ProExpenseTheme.typography.captionMedium,
        color = ink,
        maxLines = 1,
        overflow = TextOverflow.Ellipsis,
        modifier =
            modifier
                .clip(ProExpenseTheme.shapes.chip)
                .background(fill)
                .padding(horizontal = dimens.space8, vertical = dimens.space2),
    )
}

@Preview(showBackground = true)
@Composable
private fun ProInfoPillPreview() {
    ProExpenseTheme {
        Row(Modifier.padding(16.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            ProInfoPill("For Venue", ProInfoPillTone.Info)
            ProInfoPill("Paid by you", ProInfoPillTone.Neutral)
            ProInfoPill("Overdue", ProInfoPillTone.Warning)
        }
    }
}
