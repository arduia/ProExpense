package com.arduia.expense.ui.more

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.arduia.expense.R
import com.arduia.expense.data.ThemeMode
import com.arduia.expense.ui.design.ProFlatHeader
import com.arduia.expense.ui.design.ProIcon
import com.arduia.expense.ui.design.ProIconGlyph
import com.arduia.expense.ui.design.proClickable
import com.arduia.expense.ui.design.proOptionRowPadding
import com.arduia.expense.ui.theme.ProArtboard
import com.arduia.expense.ui.theme.ProExpenseTheme

private data class ThemeOptionUi(
    val mode: ThemeMode,
    val label: String,
)

@Composable
fun MoreThemeScreen(
    selectedMode: ThemeMode,
    onSelect: (ThemeMode) -> Unit,
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = ProExpenseTheme.colors
    val dimens = ProExpenseTheme.dimensions
    val typography = ProExpenseTheme.typography
    val options =
        listOf(
            ThemeOptionUi(ThemeMode.LIGHT, stringResource(R.string.theme_light)),
            ThemeOptionUi(ThemeMode.DARK, stringResource(R.string.theme_dark)),
            ThemeOptionUi(ThemeMode.SYSTEM, stringResource(R.string.theme_system)),
        )

    Box(
        modifier =
            modifier
                .fillMaxSize()
                .background(colors.paper)
                .statusBarsPadding()
                .navigationBarsPadding(),
    ) {
        Column(
            modifier =
                Modifier
                    .fillMaxSize()
                    .padding(horizontal = dimens.screenPadding)
                    .padding(bottom = dimens.space24),
        ) {
            ProFlatHeader(
                title = stringResource(R.string.more_theme_title),
                onBack = onBack,
                outerInset = dimens.screenPadding,
            )

            Column(
                modifier =
                    Modifier
                        .fillMaxWidth()
                        .padding(top = dimens.space8),
                verticalArrangement = Arrangement.spacedBy(dimens.space8),
            ) {
                options.forEach { option ->
                    val selected = option.mode == selectedMode
                    Row(
                        modifier =
                            Modifier
                                .fillMaxWidth()
                                .clip(ProExpenseTheme.shapes.searchField)
                                .border(
                                    BorderStroke(1.dp, if (selected) colors.primary else Color.Transparent),
                                    ProExpenseTheme.shapes.searchField,
                                ).background(if (selected) colors.primaryTint else colors.surface)
                                .proClickable(
                                    onClick = { onSelect(option.mode) },
                                    shape = ProExpenseTheme.shapes.searchField,
                                ).proOptionRowPadding(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                    ) {
                        Text(text = option.label, style = typography.bodySemiBold, color = colors.onSurface)
                        Box(modifier = Modifier.size(dimens.iconNav)) {
                            if (selected) {
                                ProIcon(
                                    glyph = ProIconGlyph.Check,
                                    contentDescription = null,
                                    tint = colors.primary,
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Preview(
    name = "More — theme",
    widthDp = ProArtboard.PIXEL_9_PRO_WIDTH_DP,
    heightDp = ProArtboard.PIXEL_9_PRO_HEIGHT_DP,
    showBackground = true,
)
@Composable
private fun MoreThemeScreenPreview() {
    ProExpenseTheme {
        MoreThemeScreen(
            selectedMode = ThemeMode.SYSTEM,
            onSelect = {},
            onBack = {},
        )
    }
}

@Preview(
    name = "More — theme (dark)",
    widthDp = ProArtboard.PIXEL_9_PRO_WIDTH_DP,
    heightDp = ProArtboard.PIXEL_9_PRO_HEIGHT_DP,
    showBackground = true,
)
@Composable
private fun MoreThemeScreenDarkPreview() {
    ProExpenseTheme(darkTheme = true) {
        MoreThemeScreen(
            selectedMode = ThemeMode.SYSTEM,
            onSelect = {},
            onBack = {},
        )
    }
}
