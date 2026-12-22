package com.arduia.expense.ui.design

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.Density
import com.arduia.expense.ui.theme.ProArtboard
import com.arduia.expense.ui.theme.ProExpenseTheme

/**
 * Eyebrow section label with an optional trailing count or action. When both no longer fit on one
 * line (large text, long translations, narrow phones) the trailing part moves below the label
 * instead of being squeezed into a column of single letters.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun ProSectionHeader(
    label: String,
    modifier: Modifier = Modifier,
    labelColor: Color = ProExpenseTheme.colors.onSurfaceVariant,
    labelStyle: TextStyle = ProExpenseTheme.typography.eyebrow,
    trailing: (@Composable () -> Unit)? = null,
) {
    val dimens = ProExpenseTheme.dimensions
    FlowRow(
        modifier = modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalArrangement = Arrangement.spacedBy(dimens.space4),
        itemVerticalAlignment = Alignment.CenterVertically,
    ) {
        Text(text = label, style = labelStyle, color = labelColor)
        trailing?.invoke()
    }
}

/** The plain-text trailing count used by list sections ("9 categories"). */
@Composable
fun ProSectionHeaderCount(text: String) {
    Text(text = text, style = ProExpenseTheme.typography.caption, color = ProExpenseTheme.colors.onSurfaceMuted)
}

@Composable
private fun SectionHeaderSamples() {
    val dimens = ProExpenseTheme.dimensions
    Column(
        modifier =
            Modifier
                .background(ProExpenseTheme.colors.paper)
                .padding(dimens.screenPadding),
        verticalArrangement = Arrangement.spacedBy(dimens.space16),
    ) {
        ProSectionHeader(label = "DEFAULT · ALWAYS FIRST", trailing = { ProSectionHeaderCount("9 categories") })
        ProSectionHeader(label = "HOME CURRENCY", trailing = { ProSectionHeaderCount("Default for every entry") })
        ProSectionHeader(label = "SETTINGS")
    }
}

@Preview(name = "ProSectionHeader", widthDp = ProArtboard.PIXEL_9_PRO_WIDTH_DP)
@Composable
private fun ProSectionHeaderPreview() {
    ProExpenseTheme { SectionHeaderSamples() }
}

@Preview(name = "ProSectionHeader — 200% text", widthDp = ProArtboard.PIXEL_9_PRO_WIDTH_DP)
@Composable
private fun ProSectionHeaderLargeTextPreview() {
    val density = LocalDensity.current
    CompositionLocalProvider(LocalDensity provides Density(density.density, fontScale = 2f)) {
        ProExpenseTheme { SectionHeaderSamples() }
    }
}
