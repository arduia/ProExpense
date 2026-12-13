package com.arduia.expense.feature.onboarding.ui

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.paneTitle
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.arduia.expense.data.ThemeMode
import com.arduia.expense.feature.onboarding.R
import com.arduia.expense.ui.design.AppLanguage
import com.arduia.expense.ui.design.ProAnchoredCard
import com.arduia.expense.ui.design.ProCardSectionLabel
import com.arduia.expense.ui.design.ProChoicePill
import com.arduia.expense.ui.design.ProIconGlyph
import com.arduia.expense.ui.design.ProIconTile
import com.arduia.expense.ui.design.ProIconTileRow
import com.arduia.expense.ui.design.ProOptionRow
import com.arduia.expense.ui.design.verticalFadingEdge
import com.arduia.expense.ui.theme.ProArtboard
import com.arduia.expense.ui.theme.ProExpenseTheme

private const val LIST_HEIGHT_FRACTION = 0.4f

/**
 * The first-launch pill and its card (REQ-ONB-1 R16–R24): theme on top, languages below. Stateless
 * apart from the open flag; the app saves the choices.
 */
@Composable
fun IntroLanguageThemeControl(
    language: AppLanguage,
    themeMode: ThemeMode,
    onThemeModeChange: (ThemeMode) -> Unit,
    onLanguageChange: (AppLanguage) -> Unit,
    open: Boolean,
    onOpenChange: (Boolean) -> Unit,
    modifier: Modifier = Modifier,
) {
    val themeNames =
        listOf(
            ThemeMode.LIGHT to stringResource(R.string.onboarding_theme_light),
            ThemeMode.DARK to stringResource(R.string.onboarding_theme_dark),
            ThemeMode.SYSTEM to stringResource(R.string.onboarding_theme_system),
        )
    val themeName = themeNames.first { it.first == themeMode }.second
    val maxListHeight = (LocalConfiguration.current.screenHeightDp * LIST_HEIGHT_FRACTION).dp

    BackHandler(enabled = open) { onOpenChange(false) }

    Box(modifier = modifier) {
        ProChoicePill(
            label = language.shortCode,
            leadingGlyph = ProIconGlyph.Globe,
            trailingGlyph = themeMode.glyph(),
            description = stringResource(R.string.onboarding_choice_description, language.displayName, themeName),
            expanded = open,
            expandedStateLabel = stringResource(R.string.onboarding_choice_expanded),
            collapsedStateLabel = stringResource(R.string.onboarding_choice_collapsed),
            onClick = { onOpenChange(!open) },
        )
        if (open) {
            val title = stringResource(R.string.onboarding_choice_title)
            ProAnchoredCard(
                onDismiss = { onOpenChange(false) },
                modifier = Modifier.semantics { paneTitle = title },
            ) {
                ProCardSectionLabel(stringResource(R.string.onboarding_theme_label))
                ProIconTileRow(
                    tiles = themeNames.map { ProIconTile(it.second, it.first.glyph()) },
                    selectedIndex = themeNames.indexOfFirst { it.first == themeMode },
                    onSelected = { onThemeModeChange(themeNames[it].first) },
                )
                ProCardSectionLabel(
                    text = stringResource(R.string.onboarding_language_label),
                    modifier = Modifier.padding(top = ProExpenseTheme.dimensions.space8),
                )
                val scroll = rememberScrollState()
                Column(
                    modifier =
                        Modifier
                            .fillMaxWidth()
                            .heightIn(max = maxListHeight)
                            .verticalFadingEdge(scroll)
                            .verticalScroll(scroll),
                    verticalArrangement = Arrangement.spacedBy(ProExpenseTheme.dimensions.space4),
                ) {
                    AppLanguage.entries.forEach { entry ->
                        ProOptionRow(
                            label = entry.displayName,
                            selected = entry == language,
                            onClick = {
                                onOpenChange(false)
                                onLanguageChange(entry)
                            },
                        )
                    }
                }
            }
        }
    }
}

private fun ThemeMode.glyph(): ProIconGlyph =
    when (this) {
        ThemeMode.LIGHT -> ProIconGlyph.Sun
        ThemeMode.DARK -> ProIconGlyph.Moon
        ThemeMode.SYSTEM -> ProIconGlyph.HalfCircle
    }

@Preview(
    name = "Intro choice — closed",
    widthDp = ProArtboard.PIXEL_9_PRO_WIDTH_DP,
    heightDp = ProArtboard.PIXEL_9_PRO_HEIGHT_DP,
    showBackground = true,
)
@Composable
private fun IntroChoiceClosedPreview() {
    ProExpenseTheme {
        IntroLanguageThemeControl(
            language = AppLanguage.ENGLISH,
            themeMode = ThemeMode.SYSTEM,
            onThemeModeChange = {},
            onLanguageChange = {},
            open = false,
            onOpenChange = {},
            modifier = Modifier.padding(ProExpenseTheme.dimensions.screenPadding),
        )
    }
}

@Preview(
    name = "Intro choice — open",
    widthDp = ProArtboard.PIXEL_9_PRO_WIDTH_DP,
    heightDp = ProArtboard.PIXEL_9_PRO_HEIGHT_DP,
    showBackground = true,
)
@Composable
private fun IntroChoiceOpenPreview() {
    ProExpenseTheme {
        IntroLanguageThemeControl(
            language = AppLanguage.THAI,
            themeMode = ThemeMode.DARK,
            onThemeModeChange = {},
            onLanguageChange = {},
            open = true,
            onOpenChange = {},
            modifier = Modifier.padding(ProExpenseTheme.dimensions.screenPadding),
        )
    }
}
