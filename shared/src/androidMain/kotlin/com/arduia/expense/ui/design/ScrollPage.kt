package com.arduia.expense.ui.design

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.tooling.preview.Preview
import com.arduia.expense.ui.theme.ProArtboard
import com.arduia.expense.ui.theme.ProExpenseTheme

/** A page: header, then everything else, which scrolls as one. */
@Composable
fun ProScrollPage(
    title: String,
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
    eyebrow: String? = null,
    trailing: (@Composable () -> Unit)? = null,
    content: @Composable ColumnScope.() -> Unit,
) {
    val dimens = ProExpenseTheme.dimensions
    Column(
        modifier
            .fillMaxSize()
            .background(ProExpenseTheme.colors.paper)
            .statusBarsPadding()
            .navigationBarsPadding()
            .imePadding(),
    ) {
        ProFlatHeader(title = title, onBack = onBack, eyebrow = eyebrow, trailing = trailing)
        Column(
            modifier =
                Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = dimens.screenPadding, vertical = dimens.space20),
            verticalArrangement = Arrangement.spacedBy(dimens.space20),
            horizontalAlignment = Alignment.CenterHorizontally,
            content = content,
        )
    }
}

@Preview(name = "Scroll page", widthDp = ProArtboard.PIXEL_9_PRO_WIDTH_DP)
@Composable
private fun ProScrollPagePreview() {
    ProExpenseTheme { ProScrollPage("Your code", {}) { ProRowSection(null) { ProStatusRow("Title", "Line") } } }
}
