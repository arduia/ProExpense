package com.arduia.expense.feature.logging.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.arduia.expense.domain.RecordType
import com.arduia.expense.feature.logging.EntryTax
import com.arduia.expense.feature.logging.R
import com.arduia.expense.feature.logging.ui.preview.ExpenseEntryState
import com.arduia.expense.feature.logging.ui.preview.previewExpenseAmountForeignCurrency
import com.arduia.expense.feature.logging.ui.preview.previewExpenseAmountTyped
import com.arduia.expense.feature.logging.ui.preview.previewExpenseAmountZeroDecimalCurrency
import com.arduia.expense.feature.logging.ui.preview.previewExpenseAmountZeroValidation
import com.arduia.expense.feature.logging.ui.preview.previewIncomeAmountTyped
import com.arduia.expense.shared.CurrencyCatalog
import com.arduia.expense.ui.design.AmountDisplay
import com.arduia.expense.ui.design.AmountInput
import com.arduia.expense.ui.design.CategoryPicker
import com.arduia.expense.ui.design.NumericKeypad
import com.arduia.expense.ui.design.ProIcon
import com.arduia.expense.ui.design.ProIconGlyph
import com.arduia.expense.ui.design.ProTextAction
import com.arduia.expense.ui.design.ProTopBar
import com.arduia.expense.ui.design.ProTopBarAction
import com.arduia.expense.ui.design.currencySymbol
import com.arduia.expense.ui.design.customExpenseCategories
import com.arduia.expense.ui.design.defaultExpenseCategories
import com.arduia.expense.ui.design.proToastFloor
import com.arduia.expense.ui.design.verticalFadingEdge
import com.arduia.expense.ui.theme.ProArtboard
import com.arduia.expense.ui.theme.ProExpenseTheme

/** Four rows of 48dp keys, the actions and the room around them. */
private val KeypadMinHeight = 340.dp

/** Below this much room for the amount and categories, the keys scroll together with them. */
private val UpperMinHeight = 96.dp

@Composable
fun AddExpenseAmountScreen(
    state: ExpenseEntryState,
    onClose: () -> Unit,
    onKey: (String) -> Unit,
    onBackspace: () -> Unit,
    onCategorySelected: (String) -> Unit,
    onSave: () -> Unit,
    onNext: () -> Unit,
    modifier: Modifier = Modifier,
    onOpenCurrencySheet: () -> Unit = {},
    defaultCategories: List<Pair<String, String>> = defaultExpenseCategories,
    customCategories: List<Pair<String, String>> = customExpenseCategories,
    amountLocked: Boolean = false,
    tax: EntryTax = EntryTax.None,
    onTaxToggle: () -> Unit = {},
    isSaving: Boolean = false,
) {
    val colors = ProExpenseTheme.colors
    val dimens = ProExpenseTheme.dimensions
    val displayAmount = AmountInput.formatDisplay(state.rawAmount.ifEmpty { "0" })
    val canProceed = AmountInput.canProceed(state.rawAmount)
    val isZero = !canProceed
    val titleRes = if (state.type == RecordType.INCOME) R.string.new_income else R.string.new_expense

    Column(
        modifier =
            modifier
                .fillMaxSize()
                .background(colors.paper)
                .statusBarsPadding()
                .navigationBarsPadding(),
    ) {
        ProTopBar(
            title = stringResource(titleRes),
            onBack = null,
            action = ProTopBarAction.Close,
            onAction = onClose,
            modifier = Modifier.padding(horizontal = dimens.screenPadding),
        )

        BoxWithConstraints(Modifier.weight(1f)) {
            // On a short screen or with large text the part above scrolls, so the keys stay big enough to tap.
            val upperMaxHeight = maxHeight - KeypadMinHeight
            val isShort = upperMaxHeight < UpperMinHeight
            val scrollState = rememberScrollState()
            val scrolling = Modifier.verticalFadingEdge(scrollState).verticalScroll(scrollState)
            Column(if (isShort) scrolling else Modifier) {
                Column(if (isShort) Modifier else Modifier.heightIn(max = upperMaxHeight).then(scrolling)) {
                    AmountDisplay(
                        amountText = displayAmount,
                        currencySymbol = currencySymbol(state.currencyCode),
                        currencyCode = state.currencyCode,
                        isZero = isZero,
                        showZeroValidation = state.showZeroValidation,
                        zeroHelperMessage = stringResource(R.string.amount_must_be_greater_than_zero),
                        eyebrowText = stringResource(R.string.amount_step).uppercase(),
                        eyebrowTrailing = {
                            ProTextAction(
                                text = state.currencyCode,
                                onClick = onOpenCurrencySheet,
                                style = ProExpenseTheme.typography.eyebrow,
                                color = colors.primaryText,
                                trailing = {
                                    ProIcon(
                                        glyph = ProIconGlyph.ChevronDown,
                                        contentDescription = null,
                                        tint = colors.primary,
                                        size = dimens.iconInline,
                                    )
                                },
                            )
                        },
                        eyebrowEnd =
                            if (tax == EntryTax.None) {
                                null
                            } else {
                                { EntryTaxChip(tax = tax, currencyCode = state.currencyCode, onToggle = onTaxToggle) }
                            },
                        modifier =
                            Modifier
                                .fillMaxWidth()
                                .padding(horizontal = dimens.screenPadding)
                                .padding(top = dimens.space8, bottom = dimens.space16),
                    )

                    // Fixed 2 default-category rows + 1 custom-category row (each independently
                    // horizontally swipeable — see CategoryPicker's defaultSectionRows/customSectionRows)
                    // instead of wrapping onto as many lines as the category count needs, so the picker's
                    // height never grows and NumericKeypad's Save/Next buttons always stay pinned below it.
                    // Rendered full-bleed (carouselEdgeInset instead of the screen's own horizontal padding)
                    // so a swipeable row can scroll all the way to the true screen edge instead of being
                    // clipped at the margin.
                    CategoryPicker(
                        defaultCategories = defaultCategories,
                        customCategories = customCategories,
                        selectedCategoryId = state.selectedCategoryId,
                        onCategorySelected = onCategorySelected,
                        showCustomSection = true,
                        defaultSectionRows = 2,
                        customSectionRows = 1,
                        carouselEdgeInset = dimens.screenPadding,
                        modifier = Modifier.padding(bottom = dimens.space16),
                    )
                }

                NumericKeypad(
                    actionsEnabled = canProceed,
                    onKey = onKey,
                    onBackspace = onBackspace,
                    onSave = onSave,
                    isSaving = isSaving,
                    onNext = onNext,
                    saveLabel = stringResource(R.string.save),
                    nextLabel = stringResource(R.string.next_with_chevron),
                    showDecimalKey = CurrencyCatalog.fractionDigitsFor(state.currencyCode) > 0,
                    // Takes the rest of the screen: keys sit at the bottom in thumb reach and shrink on short screens.
                    fitHeight = true,
                    modifier =
                        Modifier
                            .then(if (isShort) Modifier.height(KeypadMinHeight) else Modifier.weight(1f))
                            .fillMaxWidth()
                            .proToastFloor()
                            .padding(horizontal = dimens.screenPadding)
                            .padding(bottom = dimens.space18),
                    digitsEnabled = !amountLocked,
                )
            }
        }
    }
}

@Preview(
    name = "Add expense — amount typed",
    widthDp = ProArtboard.PIXEL_9_PRO_WIDTH_DP,
    heightDp = ProArtboard.PIXEL_9_PRO_HEIGHT_DP,
    showBackground = true,
)
@Composable
private fun AddExpenseAmountTypedPreview() {
    ProExpenseTheme {
        AddExpenseAmountScreen(
            state = previewExpenseAmountTyped,
            onClose = {},
            onKey = {},
            onBackspace = {},
            onCategorySelected = {},
            onSave = {},
            onNext = {},
        )
    }
}

@Preview(
    name = "Add expense — amount typed, saving",
    widthDp = ProArtboard.PIXEL_9_PRO_WIDTH_DP,
    heightDp = ProArtboard.PIXEL_9_PRO_HEIGHT_DP,
    showBackground = true,
)
@Composable
private fun AddExpenseAmountTypedSavingPreview() {
    ProExpenseTheme {
        AddExpenseAmountScreen(
            state = previewExpenseAmountTyped,
            onClose = {},
            onKey = {},
            onBackspace = {},
            onCategorySelected = {},
            onSave = {},
            isSaving = true,
            onNext = {},
        )
    }
}

@Preview(
    name = "Add expense — amount locked",
    widthDp = ProArtboard.PIXEL_9_PRO_WIDTH_DP,
    heightDp = ProArtboard.PIXEL_9_PRO_HEIGHT_DP,
    showBackground = true,
)
@Composable
private fun AddExpenseAmountLockedPreview() {
    ProExpenseTheme {
        AddExpenseAmountScreen(
            state = previewExpenseAmountTyped,
            onClose = {},
            onKey = {},
            onBackspace = {},
            onCategorySelected = {},
            onSave = {},
            onNext = {},
            amountLocked = true,
        )
    }
}

@Preview(
    name = "Add expense — amount typed (dark)",
    widthDp = ProArtboard.PIXEL_9_PRO_WIDTH_DP,
    heightDp = ProArtboard.PIXEL_9_PRO_HEIGHT_DP,
    showBackground = true,
)
@Composable
private fun AddExpenseAmountTypedDarkPreview() {
    ProExpenseTheme(darkTheme = true) {
        AddExpenseAmountScreen(
            state = previewExpenseAmountTyped,
            onClose = {},
            onKey = {},
            onBackspace = {},
            onCategorySelected = {},
            onSave = {},
            onNext = {},
        )
    }
}

@Preview(
    name = "Add expense — zero validation",
    widthDp = ProArtboard.PIXEL_9_PRO_WIDTH_DP,
    heightDp = ProArtboard.PIXEL_9_PRO_HEIGHT_DP,
    showBackground = true,
)
@Composable
private fun AddExpenseAmountZeroValidationPreview() {
    ProExpenseTheme {
        AddExpenseAmountScreen(
            state = previewExpenseAmountZeroValidation,
            onClose = {},
            onKey = {},
            onBackspace = {},
            onCategorySelected = {},
            onSave = {},
            onNext = {},
        )
    }
}

@Preview(
    name = "Add expense — foreign currency",
    widthDp = ProArtboard.PIXEL_9_PRO_WIDTH_DP,
    heightDp = ProArtboard.PIXEL_9_PRO_HEIGHT_DP,
    showBackground = true,
)
@Composable
private fun AddExpenseAmountForeignCurrencyPreview() {
    ProExpenseTheme {
        AddExpenseAmountScreen(
            state = previewExpenseAmountForeignCurrency,
            onClose = {},
            onKey = {},
            onBackspace = {},
            onCategorySelected = {},
            onSave = {},
            onNext = {},
        )
    }
}

@Preview(
    name = "Add expense — JPY (no decimal key)",
    widthDp = ProArtboard.PIXEL_9_PRO_WIDTH_DP,
    heightDp = ProArtboard.PIXEL_9_PRO_HEIGHT_DP,
    showBackground = true,
)
@Composable
private fun AddExpenseAmountZeroDecimalPreview() {
    ProExpenseTheme {
        AddExpenseAmountScreen(
            state = previewExpenseAmountZeroDecimalCurrency,
            onClose = {},
            onKey = {},
            onBackspace = {},
            onCategorySelected = {},
            onSave = {},
            onNext = {},
        )
    }
}

@Preview(
    name = "Add income — amount typed",
    widthDp = ProArtboard.PIXEL_9_PRO_WIDTH_DP,
    heightDp = ProArtboard.PIXEL_9_PRO_HEIGHT_DP,
    showBackground = true,
)
@Composable
private fun AddIncomeAmountTypedPreview() {
    ProExpenseTheme {
        AddExpenseAmountScreen(
            state = previewIncomeAmountTyped,
            onClose = {},
            onKey = {},
            onBackspace = {},
            onCategorySelected = {},
            onSave = {},
            onNext = {},
            defaultCategories = listOf("income" to "Income", "salary" to "Salary", "gift" to "Gift"),
        )
    }
}
