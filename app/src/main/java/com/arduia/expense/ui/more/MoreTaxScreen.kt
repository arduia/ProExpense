package com.arduia.expense.ui.more

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.listSaver
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.arduia.expense.R
import com.arduia.expense.data.TaxSettings
import com.arduia.expense.domain.Amount
import com.arduia.expense.domain.CurrencyCode
import com.arduia.expense.domain.Money
import com.arduia.expense.domain.TaxCalculator
import com.arduia.expense.domain.TaxPercent
import com.arduia.expense.ui.design.AmountInput
import com.arduia.expense.ui.design.CategoryMultiPicker
import com.arduia.expense.ui.design.ProBottomSheetHost
import com.arduia.expense.ui.design.ProButton
import com.arduia.expense.ui.design.ProButtonSize
import com.arduia.expense.ui.design.ProCard
import com.arduia.expense.ui.design.ProFigureSheetContent
import com.arduia.expense.ui.design.ProFlatHeader
import com.arduia.expense.ui.design.ProIcon
import com.arduia.expense.ui.design.ProIconGlyph
import com.arduia.expense.ui.design.ProSheetAction
import com.arduia.expense.ui.design.ProSheetFigure
import com.arduia.expense.ui.design.ProSwitch
import com.arduia.expense.ui.design.ProToastData
import com.arduia.expense.ui.design.ProToastHost
import com.arduia.expense.ui.design.ProToastKind
import com.arduia.expense.ui.design.currencySymbol
import com.arduia.expense.ui.design.proSwitchRow
import com.arduia.expense.ui.design.proToastFloor
import com.arduia.expense.ui.design.verticalFadingEdge
import com.arduia.expense.ui.theme.ProArtboard
import com.arduia.expense.ui.theme.ProExpenseTheme
import kotlinx.coroutines.launch
import com.arduia.expense.shared.R as SharedR

/**
 * Turns the recording of tax on, with the usual percent and the categories it is offered for (REQ-LOG-2 R3).
 * [settings] is null while it is being read. [onSave] answers whether it was saved, and must finish even when
 * this page is left meanwhile.
 */
@Composable
fun MoreTaxScreen(
    settings: TaxSettings?,
    categories: TaxCategories,
    homeCurrency: CurrencyCode,
    onSave: suspend (TaxSettings) -> Boolean,
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Box(modifier.fillMaxSize().background(ProExpenseTheme.colors.paper)) {
        if (settings == null || categories.ids.isEmpty()) {
            TaxPageFrame(onBack) {}
        } else {
            TaxPage(settings, categories, homeCurrency, onSave, onBack)
        }
    }
}

@Composable
private fun TaxPageFrame(
    onBack: () -> Unit,
    content: @Composable ColumnScope.() -> Unit,
) {
    Column(Modifier.fillMaxSize().statusBarsPadding().navigationBarsPadding()) {
        ProFlatHeader(title = stringResource(R.string.more_tax), onBack = onBack)
        content()
    }
}

private val TaxPageDraftSaver =
    listSaver<TaxPageDraft, Any?>(
        save = { it.saved.toList() + it.settings.toList() },
        restore = { TaxPageDraft(taxSettingsOf(it.take(SAVED_FIELDS)), taxSettingsOf(it.drop(SAVED_FIELDS))) },
    )

private const val SAVED_FIELDS = 3

private fun TaxSettings.toList(): List<Any?> = listOf(enabled, usualPercent?.basisPoints, ArrayList(categoryIds))

private fun taxSettingsOf(values: List<Any?>) =
    TaxSettings(
        enabled = values[0] as Boolean,
        usualPercent = (values[1] as Int?)?.let(::TaxPercent),
        categoryIds = (values[2] as List<*>).filterIsInstance<String>().toSet(),
    )

@Composable
private fun TaxPage(
    settings: TaxSettings,
    categories: TaxCategories,
    homeCurrency: CurrencyCode,
    onSave: suspend (TaxSettings) -> Boolean,
    onBack: () -> Unit,
) {
    val scope = rememberCoroutineScope()
    var draft by
        rememberSaveable(stateSaver = TaxPageDraftSaver) { mutableStateOf(TaxPageDraft.of(settings, categories.ids)) }
    var isPercentOpen by rememberSaveable { mutableStateOf(false) }
    var isLastCategoryTapped by rememberSaveable { mutableStateOf(false) }
    var isSaving by remember { mutableStateOf(false) }
    var toast by remember { mutableStateOf<ProToastData?>(null) }
    val notSaved = ProToastData(ProToastKind.Problem, stringResource(R.string.more_tax_not_saved))

    fun save() {
        if (isSaving) return
        isSaving = true
        toast = null
        scope.launch {
            if (onSave(draft.settings)) onBack() else toast = notSaved
            isSaving = false
        }
    }

    TaxPageFrame(onBack) {
        TaxPageBody(
            draft = draft,
            categories = categories,
            homeCurrency = homeCurrency,
            isCategoryNeeded = isLastCategoryTapped || !draft.hasCategory,
            actions =
                TaxPageActions(
                    onSwitch = { on ->
                        draft = draft.withEnabled(on)
                        isPercentOpen = on && draft.settings.usualPercent == null
                        isLastCategoryTapped = false
                    },
                    onPercentClick = { isPercentOpen = true },
                    onCategoryToggled = { id ->
                        val toggled = draft.toggled(id)
                        isLastCategoryTapped = toggled == null
                        draft = toggled ?: draft
                    },
                    onSave = ::save,
                ),
        )
    }
    UsualTaxSheet(
        visible = isPercentOpen,
        percent = draft.settings.usualPercent,
        onDone = {
            draft = draft.withPercent(it)
            isPercentOpen = false
        },
        onClose = { isPercentOpen = false },
    )
    ProToastHost(toast = toast, onDismiss = { toast = null })
}

private class TaxPageActions(
    val onSwitch: (Boolean) -> Unit,
    val onPercentClick: () -> Unit,
    val onCategoryToggled: (String) -> Unit,
    val onSave: () -> Unit,
)

@Composable
private fun TaxPageBody(
    draft: TaxPageDraft,
    categories: TaxCategories,
    homeCurrency: CurrencyCode,
    isCategoryNeeded: Boolean,
    actions: TaxPageActions,
) {
    val colors = ProExpenseTheme.colors
    val dimens = ProExpenseTheme.dimensions
    val typography = ProExpenseTheme.typography
    val scrollState = rememberScrollState()
    Column(Modifier.fillMaxSize().padding(horizontal = dimens.screenPadding)) {
        Column(
            modifier =
                Modifier
                    .weight(1f)
                    .verticalFadingEdge(scrollState)
                    .verticalScroll(scrollState)
                    .padding(vertical = dimens.space16),
            verticalArrangement = Arrangement.spacedBy(dimens.space16),
        ) {
            Text(stringResource(R.string.more_tax_intro), style = typography.body, color = colors.onSurfaceVariant)
            TaxSwitchCard(checked = draft.settings.enabled, onChange = actions.onSwitch)
            if (draft.settings.enabled) {
                Column(verticalArrangement = Arrangement.spacedBy(dimens.space8)) {
                    TaxEyebrow(R.string.more_tax_usual, colors.onSurfaceMuted)
                    UsualTaxCard(draft.settings.usualPercent, homeCurrency, actions.onPercentClick)
                }
                Column(verticalArrangement = Arrangement.spacedBy(dimens.space12)) {
                    TaxEyebrow(R.string.more_tax_categories, colors.onSurface)
                    CategoryMultiPicker(
                        defaultCategories = categories.default,
                        customCategories = categories.custom,
                        selectedCategoryIds = draft.settings.categoryIds,
                        onCategoryToggled = actions.onCategoryToggled,
                    )
                }
                if (isCategoryNeeded) {
                    Text(
                        text = stringResource(R.string.more_tax_category_needed),
                        style = typography.caption,
                        color = colors.onSurface,
                    )
                }
            }
            Text(stringResource(R.string.more_tax_kept), style = typography.caption, color = colors.onSurfaceMuted)
        }
        ProButton(
            text = stringResource(R.string.more_budget_save),
            onClick = actions.onSave,
            size = ProButtonSize.Lg,
            enabled = draft.canSave,
            fillMaxWidth = true,
            modifier = Modifier.padding(vertical = dimens.space16).proToastFloor(),
        )
    }
}

@Composable
private fun TaxEyebrow(
    text: Int,
    color: Color,
) {
    Text(text = stringResource(text).uppercase(), style = ProExpenseTheme.typography.eyebrow, color = color)
}

@Composable
private fun TaxSwitchCard(
    checked: Boolean,
    onChange: (Boolean) -> Unit,
) {
    val colors = ProExpenseTheme.colors
    val dimens = ProExpenseTheme.dimensions
    val typography = ProExpenseTheme.typography
    ProCard(modifier = Modifier.fillMaxWidth(), padding = 0.dp) {
        Row(
            modifier =
                Modifier
                    .fillMaxWidth()
                    .proSwitchRow(checked = checked, onCheckedChange = onChange)
                    .heightIn(min = dimens.touchTargetMin + dimens.space16)
                    .padding(horizontal = dimens.space16, vertical = dimens.space12),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(dimens.space12),
        ) {
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(dimens.space2)) {
                Text(stringResource(R.string.more_tax_switch), style = typography.bodyMedium, color = colors.onSurface)
                Text(
                    text = stringResource(if (checked) R.string.more_tax_switch_on else R.string.more_tax_switch_off),
                    style = typography.caption,
                    color = colors.onSurfaceMuted,
                )
            }
            ProSwitch(checked = checked)
        }
    }
}

private const val EXAMPLE_CENTS = 5_400L

@Composable
private fun UsualTaxCard(
    percent: TaxPercent?,
    homeCurrency: CurrencyCode,
    onClick: () -> Unit,
) {
    val colors = ProExpenseTheme.colors
    val dimens = ProExpenseTheme.dimensions
    val typography = ProExpenseTheme.typography
    ProCard(modifier = Modifier.fillMaxWidth(), onClick = onClick, padding = 0.dp) {
        Row(
            modifier =
                Modifier
                    .fillMaxWidth()
                    .heightIn(min = dimens.touchTargetMin + dimens.space16)
                    .padding(horizontal = dimens.space16, vertical = dimens.space12),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(dimens.space12),
        ) {
            if (percent == null) {
                Text(
                    text = stringResource(R.string.more_tax_set_percent),
                    style = typography.bodySemiBold,
                    color = colors.primaryText,
                    modifier = Modifier.weight(1f),
                )
            } else {
                Text(
                    text =
                        buildAnnotatedString {
                            append(percent.toString())
                            withStyle(SpanStyle(color = colors.primary)) { append("%") }
                        },
                    style = typography.detailsAmount,
                    color = colors.onSurface,
                )
                Text(
                    text = percent.example(homeCurrency),
                    style = typography.caption,
                    color = colors.onSurfaceMuted,
                    textAlign = TextAlign.End,
                    modifier = Modifier.weight(1f),
                )
            }
            ProIcon(
                glyph = ProIconGlyph.ChevronRight,
                contentDescription = null,
                tint = colors.muted,
                size = dimens.iconInline,
            )
        }
    }
}

@Composable
private fun TaxPercent.example(currency: CurrencyCode): String {
    val symbol = currencySymbol(currency.code)
    val tax = TaxCalculator.included(Money(Amount(EXAMPLE_CENTS), currency), this)
    return stringResource(
        R.string.more_tax_example,
        AmountInput.formatMoney(EXAMPLE_CENTS, symbol),
        AmountInput.formatMoney(tax?.amount?.valueInCents ?: 0, symbol),
    )
}

private const val WHOLE_PERCENT = 100.0

@Composable
private fun UsualTaxSheet(
    visible: Boolean,
    percent: TaxPercent?,
    onDone: (TaxPercent) -> Unit,
    onClose: () -> Unit,
) {
    var raw by rememberSaveable(visible) { mutableStateOf(percent?.toString().orEmpty()) }
    val typed = TaxPercent.parseOrNull(raw)
    val isOver = (raw.toDoubleOrNull() ?: 0.0) > WHOLE_PERCENT
    ProBottomSheetHost(
        visible = visible,
        title = stringResource(R.string.more_tax_usual),
        onClose = onClose,
        allowTall = true,
        contentPadding = ProExpenseTheme.dimensions.screenPadding,
        containerColor = ProExpenseTheme.colors.paper,
    ) {
        ProFigureSheetContent(
            body = stringResource(R.string.more_tax_usual_body),
            figure =
                ProSheetFigure(
                    raw = raw,
                    suffix = "%",
                    error = stringResource(SharedR.string.percent_over_100).takeIf { isOver },
                ),
            onRawChange = { raw = it },
            secondary = ProSheetAction(stringResource(SharedR.string.sheet_cancel), onClick = onClose),
            primary =
                ProSheetAction(stringResource(SharedR.string.sheet_done), enabled = typed != null) {
                    typed?.let(onDone)
                },
        )
    }
}

private val previewTaxCategories =
    TaxCategories(
        default = listOf("food" to "Food", "transport" to "Transport", "shopping" to "Shopping", "bills" to "Bills"),
        custom = listOf("coffee" to "Coffee runs"),
    )

@Composable
private fun MoreTaxScreenSample(settings: TaxSettings?) {
    ProExpenseTheme {
        MoreTaxScreen(settings, previewTaxCategories, CurrencyCode("USD"), onSave = { true }, onBack = {})
    }
}

@Preview(
    name = "Tax on expenses — off",
    widthDp = ProArtboard.PIXEL_9_PRO_WIDTH_DP,
    heightDp = ProArtboard.PIXEL_9_PRO_HEIGHT_DP,
)
@Composable
private fun MoreTaxScreenOffPreview() {
    MoreTaxScreenSample(TaxSettings())
}

@Preview(
    name = "Tax on expenses — on",
    widthDp = ProArtboard.PIXEL_9_PRO_WIDTH_DP,
    heightDp = ProArtboard.PIXEL_9_PRO_HEIGHT_DP,
)
@Composable
private fun MoreTaxScreenOnPreview() {
    MoreTaxScreenSample(TaxSettings(enabled = true, usualPercent = TaxPercent(800)))
}

@Preview(
    name = "Tax on expenses — percent missing",
    widthDp = ProArtboard.PIXEL_9_PRO_WIDTH_DP,
    heightDp = ProArtboard.PIXEL_9_PRO_HEIGHT_DP,
)
@Composable
private fun MoreTaxScreenPercentMissingPreview() {
    MoreTaxScreenSample(TaxSettings(enabled = true))
}

@Preview(
    name = "Tax on expenses — reading",
    widthDp = ProArtboard.PIXEL_9_PRO_WIDTH_DP,
    heightDp = ProArtboard.PIXEL_9_PRO_HEIGHT_DP,
)
@Composable
private fun MoreTaxScreenReadingPreview() {
    MoreTaxScreenSample(null)
}
