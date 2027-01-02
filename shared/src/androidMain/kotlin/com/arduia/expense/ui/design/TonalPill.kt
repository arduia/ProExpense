package com.arduia.expense.ui.design

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import com.arduia.expense.ui.theme.ProExpenseTheme

/** A small light-blue button inside a row or beside a message. [description] says what a row's pill acts on. */
@Composable
fun ProTonalPill(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    description: String? = null,
) {
    val colors = ProExpenseTheme.colors
    val dimens = ProExpenseTheme.dimensions
    Row(
        modifier =
            modifier
                .clip(ProExpenseTheme.shapes.chip)
                .background(colors.primaryTint)
                .proRippleClickable(onClick = onClick, enabled = enabled, role = Role.Button)
                .then(if (description == null) Modifier else Modifier.semantics { contentDescription = description })
                .heightIn(min = dimens.space44)
                .padding(horizontal = dimens.space14),
        horizontalArrangement = Arrangement.Center,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            text = text,
            style = ProExpenseTheme.typography.captionMedium,
            color = colors.onPrimaryTint,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

@Preview(name = "Small button in a row", showBackground = true)
@Composable
private fun ProTonalPillPreview() {
    ProExpenseTheme {
        Row(
            modifier = Modifier.padding(ProExpenseTheme.dimensions.space16),
            horizontalArrangement = Arrangement.spacedBy(ProExpenseTheme.dimensions.space12),
        ) {
            ProTonalPill("Paid back", onClick = {})
            ProTonalPill("Use Aiko", onClick = {})
        }
    }
}
