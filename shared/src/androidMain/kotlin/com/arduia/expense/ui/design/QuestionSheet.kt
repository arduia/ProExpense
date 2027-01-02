package com.arduia.expense.ui.design

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.tooling.preview.Preview
import com.arduia.expense.ui.theme.ProArtboard
import com.arduia.expense.ui.theme.ProExpenseTheme

/** A question with its answers as buttons. It has no cross: one of its buttons, back, or a tap beside it closes it. */
@Composable
fun ProQuestionSheetHost(
    visible: Boolean,
    onClose: () -> Unit,
    content: @Composable () -> Unit,
) = ProBottomSheetHost(visible = visible, title = null, onClose = onClose, allowTall = true, sheetContent = content)

@Composable
fun ProQuestionSheet(
    title: String,
    line: String?,
    modifier: Modifier = Modifier,
    content: @Composable ColumnScope.() -> Unit,
) {
    val dimens = ProExpenseTheme.dimensions
    Column(
        modifier = modifier.fillMaxWidth().verticalScroll(rememberScrollState()),
        verticalArrangement = Arrangement.spacedBy(dimens.space16),
    ) {
        Column(
            modifier = Modifier.semantics(mergeDescendants = true) { liveRegion = LiveRegionMode.Polite },
            verticalArrangement = Arrangement.spacedBy(dimens.space4),
        ) {
            Text(
                text = title,
                style = ProExpenseTheme.typography.sectionHead,
                color = ProExpenseTheme.colors.onSurface,
                modifier = Modifier.semantics { heading() },
            )
            line?.let {
                Text(it, style = ProExpenseTheme.typography.caption, color = ProExpenseTheme.colors.onSurfaceMuted)
            }
        }
        content()
    }
}

/** The buttons of a sheet, one below the other. */
@Composable
fun ProSheetButtons(content: @Composable ColumnScope.() -> Unit) =
    Column(verticalArrangement = Arrangement.spacedBy(ProExpenseTheme.dimensions.space12), content = content)

@Composable
fun ProSheetButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    variant: ProButtonVariant = ProButtonVariant.Primary,
    enabled: Boolean = true,
) = ProButton(
    text = text,
    onClick = onClick,
    modifier = modifier,
    variant = variant,
    size = ProButtonSize.Lg,
    enabled = enabled,
    fillMaxWidth = true,
    maxLines = 3,
)

@Preview(name = "Question sheet", widthDp = ProArtboard.PIXEL_9_PRO_WIDTH_DP, showBackground = true)
@Composable
private fun ProQuestionSheetPreview() {
    ProExpenseTheme {
        ProQuestionSheet("End the connection?", "Everything you shared stays.") {
            ProSheetButtons {
                ProSheetButton("Stay connected", {})
                ProSheetButton("End connection", {}, variant = ProButtonVariant.SecondaryAccent)
            }
        }
    }
}
