package com.arduia.expense.feature.onboarding.ui

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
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
import com.arduia.expense.ui.design.ProIconGlyph
import com.arduia.expense.ui.design.ProOptionRow
import com.arduia.expense.ui.design.ProTrackButton
import com.arduia.expense.ui.design.ProTrackOption
import com.arduia.expense.ui.design.ProTrackSwitch
import com.arduia.expense.ui.design.verticalFadingEdge
import com.arduia.expense.ui.theme.ProArtboard
import com.arduia.expense.ui.theme.ProExpenseTheme

private val PopupWidth = 176.dp

/** The popup hangs from the top row, so this much of the window is always left for its list. */
private const val LIST_HEIGHT_FRACTION = 0.6f

private val themeOrder = listOf(ThemeMode.SYSTEM, ThemeMode.LIGHT, ThemeMode.DARK)

/**
 * The top row of every intro slide (REQ-ONB-1 R25, R26, R31): the language button with its popup on the
 * left, the theme switch on the right. Stateless; the app saves both choices.
 */
@Composable
fun IntroTopBar(
    language: AppLanguage,
    themeMode: ThemeMode,
    onThemeModeChange: (ThemeMode) -> Unit,
    onLanguageChange: (AppLanguage) -> Unit,
    languageOpen: Boolean,
    onLanguageOpenChange: (Boolean) -> Unit,
    modifier: Modifier = Modifier,
) {
    Row(
        modifier = modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(ProExpenseTheme.dimensions.space12),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        // The name gives way to the switch, which keeps its size on a narrow phone with large text.
        Box(modifier = Modifier.weight(1f)) {
            ProTrackButton(
                label = language.displayName,
                glyph = ProIconGlyph.Globe,
                description = stringResource(R.string.onboarding_language_button, language.displayName),
                expanded = languageOpen,
                stateLabel =
                    stringResource(
                        if (languageOpen) R.string.onboarding_choice_expanded else R.string.onboarding_choice_collapsed,
                    ),
                onClick = { onLanguageOpenChange(!languageOpen) },
            )
            if (languageOpen) {
                LanguagePopup(
                    language = language,
                    onDismiss = { onLanguageOpenChange(false) },
                    onPick = {
                        onLanguageOpenChange(false)
                        onLanguageChange(it)
                    },
                )
            }
        }
        ProTrackSwitch(
            options = themeOrder.map { ProTrackOption(it.label(), it.glyph()) },
            selectedIndex = themeOrder.indexOf(themeMode),
            onSelected = { onThemeModeChange(themeOrder[it]) },
        )
    }
}

@Composable
private fun LanguagePopup(
    language: AppLanguage,
    onDismiss: () -> Unit,
    onPick: (AppLanguage) -> Unit,
) {
    val title = stringResource(R.string.onboarding_language_title)
    val maxListHeight = (LocalConfiguration.current.screenHeightDp * LIST_HEIGHT_FRACTION).dp
    val scroll = rememberScrollState()
    BackHandler(onBack = onDismiss)
    ProAnchoredCard(
        onDismiss = onDismiss,
        modifier = Modifier.semantics { paneTitle = title },
        width = PopupWidth,
        shape = ProExpenseTheme.shapes.tile,
        contentPadding = ProExpenseTheme.dimensions.space4,
    ) {
        Column(
            modifier =
                Modifier
                    .fillMaxWidth()
                    .heightIn(max = maxListHeight)
                    .verticalFadingEdge(scroll)
                    .verticalScroll(scroll),
        ) {
            AppLanguage.entries.forEach { entry ->
                ProOptionRow(
                    label = entry.displayName,
                    selected = entry == language,
                    onClick = { onPick(entry) },
                    neutral = true,
                )
            }
        }
    }
}

@Composable
private fun ThemeMode.label(): String =
    stringResource(
        when (this) {
            ThemeMode.SYSTEM -> R.string.onboarding_theme_system
            ThemeMode.LIGHT -> R.string.onboarding_theme_light
            ThemeMode.DARK -> R.string.onboarding_theme_dark
        },
    )

private fun ThemeMode.glyph(): ProIconGlyph =
    when (this) {
        ThemeMode.SYSTEM -> ProIconGlyph.Monitor
        ThemeMode.LIGHT -> ProIconGlyph.Sun
        ThemeMode.DARK -> ProIconGlyph.Moon
    }

@Preview(name = "Intro top row — closed", widthDp = ProArtboard.PIXEL_9_PRO_WIDTH_DP, showBackground = true)
@Composable
private fun IntroTopBarClosedPreview() {
    ProExpenseTheme {
        IntroTopBar(
            language = AppLanguage.ENGLISH,
            themeMode = ThemeMode.SYSTEM,
            onThemeModeChange = {},
            onLanguageChange = {},
            languageOpen = false,
            onLanguageOpenChange = {},
            modifier = Modifier.padding(ProExpenseTheme.dimensions.screenPadding),
        )
    }
}

@Preview(
    name = "Intro top row — language open",
    widthDp = ProArtboard.PIXEL_9_PRO_WIDTH_DP,
    heightDp = 300,
    showBackground = true,
)
@Composable
private fun IntroTopBarOpenPreview() {
    ProExpenseTheme {
        IntroTopBar(
            language = AppLanguage.THAI,
            themeMode = ThemeMode.DARK,
            onThemeModeChange = {},
            onLanguageChange = {},
            languageOpen = true,
            onLanguageOpenChange = {},
            modifier = Modifier.padding(ProExpenseTheme.dimensions.screenPadding),
        )
    }
}
