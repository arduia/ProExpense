package com.arduia.expense.feature.sharedcost.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.arduia.expense.feature.sharedcost.R
import com.arduia.expense.feature.sharedcost.SharedCostSplitLogic
import com.arduia.expense.feature.sharedcost.ui.components.SharedCostPeopleCard
import com.arduia.expense.ui.design.AmountDisplay
import com.arduia.expense.ui.design.AmountInput
import com.arduia.expense.ui.design.NumericKeypad
import com.arduia.expense.ui.design.ProFlatHeader
import com.arduia.expense.ui.design.proToastFloor
import com.arduia.expense.ui.theme.ProArtboard
import com.arduia.expense.ui.theme.ProExpenseTheme

// Total, people card, keypad with its smallest keys and Next; below this the page scrolls instead of cutting Next.
private val MinContentHeight = 550.dp
private val ExtraHeightPerFontScale = 210.dp

/** Step 1 of a split: the total, and how many people share it. No share is worked out until Next. */
@Composable
fun SharedCostsTotalScreen(
    rawTotal: String,
    peopleCount: Int,
    onBack: () -> Unit,
    onKey: (String) -> Unit,
    onBackspace: () -> Unit,
    onPeopleCountChange: (Int) -> Unit,
    onNext: () -> Unit,
    modifier: Modifier = Modifier,
    backLabel: String = stringResource(R.string.shared_back_more),
    homeCurrencySymbol: String = "$",
) {
    val colors = ProExpenseTheme.colors
    val dimens = ProExpenseTheme.dimensions
    val canProceed = SharedCostSplitLogic.canSave(rawTotal)
    val extraScale = (LocalDensity.current.fontScale - 1f).coerceAtLeast(0f)

    Column(
        modifier =
            modifier
                .fillMaxSize()
                .background(colors.paper)
                .statusBarsPadding()
                .navigationBarsPadding()
                .padding(horizontal = dimens.screenPadding),
    ) {
        ProFlatHeader(
            title = stringResource(R.string.shared_costs_title),
            eyebrow = stringResource(R.string.shared_expenses_eyebrow),
            onBack = onBack,
            systemBack = false,
            backContentDescription = backLabel,
            outerInset = dimens.screenPadding,
        )
        BoxWithConstraints(Modifier.weight(1f)) {
            val height = maxOf(maxHeight, MinContentHeight + ExtraHeightPerFontScale * extraScale)
            Column(Modifier.verticalScroll(rememberScrollState()).height(height)) {
                AmountDisplay(
                    amountText = AmountInput.formatDisplay(rawTotal.ifEmpty { "0" }),
                    currencySymbol = homeCurrencySymbol,
                    isZero = !canProceed,
                    eyebrowText = stringResource(R.string.shared_total_bill),
                    modifier = Modifier.fillMaxWidth().padding(top = dimens.space8),
                )
                Column(Modifier.weight(1f), verticalArrangement = Arrangement.Bottom) {
                    SharedCostPeopleCard(
                        count = peopleCount,
                        onDecrement = { onPeopleCountChange(peopleCount - 1) },
                        onIncrement = { onPeopleCountChange(peopleCount + 1) },
                    )
                    NumericKeypad(
                        actionsEnabled = canProceed,
                        onKey = onKey,
                        onBackspace = onBackspace,
                        onSave = onNext,
                        onNext = onNext,
                        nextLabel = stringResource(R.string.shared_next),
                        showSaveAction = false,
                        fitHeight = true,
                        modifier = Modifier.weight(1f, fill = false).proToastFloor(),
                    )
                }
            }
        }
    }
}

@Composable
private fun TotalPreview(
    rawTotal: String,
    peopleCount: Int,
    dark: Boolean = false,
) {
    ProExpenseTheme(darkTheme = dark) {
        SharedCostsTotalScreen(
            rawTotal = rawTotal,
            peopleCount = peopleCount,
            onBack = {},
            onKey = {},
            onBackspace = {},
            onPeopleCountChange = {},
            onNext = {},
        )
    }
}

@Preview(
    name = "Split total — nothing typed",
    widthDp = ProArtboard.PIXEL_9_PRO_WIDTH_DP,
    heightDp = ProArtboard.PIXEL_9_PRO_HEIGHT_DP,
)
@Composable
private fun SharedCostsTotalZeroPreview() = TotalPreview(rawTotal = "", peopleCount = 2)

@Preview(
    name = "Split total — typed",
    widthDp = ProArtboard.PIXEL_9_PRO_WIDTH_DP,
    heightDp = ProArtboard.PIXEL_9_PRO_HEIGHT_DP,
)
@Composable
private fun SharedCostsTotalTypedPreview() = TotalPreview(rawTotal = "120", peopleCount = 4)

@Preview(
    name = "Split total — typed (dark)",
    widthDp = ProArtboard.PIXEL_9_PRO_WIDTH_DP,
    heightDp = ProArtboard.PIXEL_9_PRO_HEIGHT_DP,
)
@Composable
private fun SharedCostsTotalDarkPreview() = TotalPreview(rawTotal = "120", peopleCount = 4, dark = true)

@Preview(
    name = "Split total — 20 people",
    widthDp = ProArtboard.PIXEL_9_PRO_WIDTH_DP,
    heightDp = ProArtboard.PIXEL_9_PRO_HEIGHT_DP,
)
@Composable
private fun SharedCostsTotalMaxPreview() = TotalPreview(rawTotal = "120", peopleCount = 20)
