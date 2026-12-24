package com.arduia.expense.ui.design

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateContentSize
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.arduia.expense.shared.R
import com.arduia.expense.ui.theme.ProExpenseTheme

private const val HALF_TURN = 180f

/**
 * A card that folds to its title and one line saying what is set inside. Without [onToggle] it is always
 * open and has no arrow.
 */
@Composable
fun ProFoldCard(
    title: String,
    summary: String,
    open: Boolean,
    onToggle: (() -> Unit)?,
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit,
) {
    val colors = ProExpenseTheme.colors
    val dimens = ProExpenseTheme.dimensions
    val typography = ProExpenseTheme.typography
    val isOpen = open || onToggle == null
    val state = stringResource(if (isOpen) R.string.fold_card_open else R.string.fold_card_folded)
    ProCard(modifier = modifier.fillMaxWidth(), padding = 0.dp) {
        Column(Modifier.animateContentSize()) {
            Row(
                modifier =
                    Modifier
                        .fillMaxWidth()
                        .then(
                            if (onToggle == null) {
                                Modifier
                            } else {
                                Modifier
                                    .proRippleClickable(onClick = onToggle, role = Role.Button)
                                    .semantics { stateDescription = state }
                            },
                        ).heightIn(min = dimens.touchTargetMin)
                        .padding(horizontal = dimens.space14, vertical = dimens.space10),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column(Modifier.weight(1f)) {
                    Text(
                        text = title,
                        style = typography.bodySemiBold.copy(fontWeight = FontWeight.Bold),
                        color = colors.onSurface,
                        modifier = Modifier.semantics { heading() },
                    )
                    if (!isOpen) {
                        Text(summary, style = typography.captionMedium, color = colors.onSurfaceMuted)
                    }
                }
                if (onToggle != null) ProFoldArrow(isOpen)
            }
            AnimatedVisibility(isOpen) {
                Column(Modifier.padding(start = dimens.space14, end = dimens.space14, bottom = dimens.space10)) {
                    content()
                }
            }
        }
    }
}

/** Points down when folded and up when open. */
@Composable
fun ProFoldArrow(
    open: Boolean,
    modifier: Modifier = Modifier,
) {
    ProIcon(
        glyph = ProIconGlyph.ChevronDown,
        contentDescription = null,
        tint = ProExpenseTheme.colors.onSurfaceMuted,
        size = ProExpenseTheme.dimensions.iconInline,
        modifier = modifier.rotate(if (open) HALF_TURN else 0f),
    )
}

@Preview(name = "Fold card — open, folded, always open", widthDp = 360, showBackground = true)
@Composable
private fun ProFoldCardPreview() {
    ProExpenseTheme { ProFoldCardSample(Modifier.padding(16.dp)) }
}

/** The three forms; shared by the preview and the screenshot test. */
@Composable
fun ProFoldCardSample(modifier: Modifier = Modifier) {
    Column(
        modifier,
        verticalArrangement =
            androidx.compose.foundation.layout.Arrangement
                .spacedBy(8.dp),
    ) {
        val inside = @Composable {
            Text(
                "What is inside",
                style = ProExpenseTheme.typography.rowLabel,
                color = ProExpenseTheme.colors.onSurface,
            )
        }
        ProFoldCard("File", "", open = true, onToggle = null, content = inside)
        ProFoldCard("Dates", "May 1 – 31, 2026", open = false, onToggle = {}, content = inside)
        ProFoldCard("Currencies", "All (USD, THB)", open = true, onToggle = {}, content = inside)
    }
}
