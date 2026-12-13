package com.arduia.expense.ui.more

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.tooling.preview.Preview
import com.arduia.expense.R
import com.arduia.expense.ui.design.AppLanguage
import com.arduia.expense.ui.design.ProFlatHeader
import com.arduia.expense.ui.design.ProOptionRow
import com.arduia.expense.ui.theme.ProArtboard
import com.arduia.expense.ui.theme.ProExpenseTheme

@Composable
fun MoreLanguageScreen(
    selectedLanguage: AppLanguage,
    onSelect: (AppLanguage) -> Unit,
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = ProExpenseTheme.colors
    val dimens = ProExpenseTheme.dimensions
    val typography = ProExpenseTheme.typography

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
                title = stringResource(R.string.more_language),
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
                AppLanguage.entries.forEach { language ->
                    ProOptionRow(
                        label = language.displayName,
                        selected = language == selectedLanguage,
                        onClick = { onSelect(language) },
                    )
                }
            }
        }
    }
}

@Preview(
    name = "More — language",
    widthDp = ProArtboard.PIXEL_9_PRO_WIDTH_DP,
    heightDp = ProArtboard.PIXEL_9_PRO_HEIGHT_DP,
    showBackground = true,
)
@Composable
private fun MoreLanguageScreenPreview() {
    ProExpenseTheme {
        MoreLanguageScreen(
            selectedLanguage = AppLanguage.ENGLISH,
            onSelect = {},
            onBack = {},
        )
    }
}

@Preview(
    name = "More — language (dark)",
    widthDp = ProArtboard.PIXEL_9_PRO_WIDTH_DP,
    heightDp = ProArtboard.PIXEL_9_PRO_HEIGHT_DP,
    showBackground = true,
)
@Composable
private fun MoreLanguageScreenDarkPreview() {
    ProExpenseTheme(darkTheme = true) {
        MoreLanguageScreen(
            selectedLanguage = AppLanguage.ENGLISH,
            onSelect = {},
            onBack = {},
        )
    }
}
