package com.arduia.expense.ui.more

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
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
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.tooling.preview.Preview
import com.arduia.expense.R
import com.arduia.expense.date.CalendarStart
import com.arduia.expense.domain.Amount
import com.arduia.expense.domain.CurrencyCode
import com.arduia.expense.domain.Money
import com.arduia.expense.shared.CurrencyCatalog
import com.arduia.expense.ui.design.AmountDisplay
import com.arduia.expense.ui.design.AmountInput
import com.arduia.expense.ui.design.LocalCalendarStart
import com.arduia.expense.ui.design.NumericKeypad
import com.arduia.expense.ui.design.ProButton
import com.arduia.expense.ui.design.ProButtonVariant
import com.arduia.expense.ui.design.ProCard
import com.arduia.expense.ui.design.ProDuoGlyph
import com.arduia.expense.ui.design.ProFlatHeader
import com.arduia.expense.ui.design.ProIcon
import com.arduia.expense.ui.design.ProIconGlyph
import com.arduia.expense.ui.design.ProSwitch
import com.arduia.expense.ui.design.ProToastData
import com.arduia.expense.ui.design.ProToastHost
import com.arduia.expense.ui.design.ProToastKind
import com.arduia.expense.ui.design.currencySymbol
import com.arduia.expense.ui.design.proSwitchRow
import com.arduia.expense.ui.design.rememberDateRangeText
import com.arduia.expense.ui.preview.MONTH_START_ROW_ID
import com.arduia.expense.ui.preview.MoreSettingGroup
import com.arduia.expense.ui.preview.MoreSettingRowUi
import com.arduia.expense.ui.theme.ProArtboard
import com.arduia.expense.ui.theme.ProExpenseTheme
import com.arduia.expense.ui.theme.rememberProReduceMotion
import com.arduia.expense.ui.theme.rememberProRtl
import com.arduia.expense.ui.theme.stepTransition
import kotlinx.coroutines.launch
import kotlinx.datetime.LocalDate
import com.arduia.expense.shared.R as SharedR

/** "Not read yet" and "no budget" look different on this screen, so they are different values (REQ-UI-6 C24). */
sealed interface BudgetOnScreen {
    data object Reading : BudgetOnScreen

    data class Known(
        val money: Money?,
    ) : BudgetOnScreen
}

/**
 * The monthly budget in two steps (REQ-UI-6 R8–R10): the saved amount, then a keypad to change it. Without a
 * budget it opens on the keypad. [onSave] with null removes the budget; it answers whether it was saved, and
 * must finish even when this screen is left meanwhile.
 */
@Composable
fun MoreBudgetScreen(
    budget: BudgetOnScreen,
    homeCurrency: CurrencyCode,
    onSave: suspend (Money?) -> Boolean,
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
    month: BudgetMonth = BudgetMonth(rememberToday()),
) {
    Box(modifier.fillMaxSize().background(ProExpenseTheme.colors.paper)) {
        when (budget) {
            BudgetOnScreen.Reading -> BudgetPage(stringResource(R.string.more_monthly_budget), onBack) {}
            is BudgetOnScreen.Known -> BudgetSteps(budget.money, homeCurrency, onSave, month, onBack)
        }
    }
}

private enum class BudgetStep { Amount, Keypad }

@Composable
private fun BudgetSteps(
    saved: Money?,
    homeCurrency: CurrencyCode,
    onSave: suspend (Money?) -> Boolean,
    month: BudgetMonth,
    onBack: () -> Unit,
) {
    val motion = ProExpenseTheme.motion
    val reduceMotion = rememberProReduceMotion()
    val rtl = rememberProRtl()
    val scope = rememberCoroutineScope()
    val save by rememberUpdatedState(onSave)
    var step by rememberSaveable { mutableStateOf(if (saved == null) BudgetStep.Keypad else BudgetStep.Amount) }
    // Opened without a budget, the keypad is the first step and Back leaves the screen.
    var hasAmountStep by rememberSaveable { mutableStateOf(saved != null) }
    // Decided when the keypad opens, so its title stays while a saved first budget slides away.
    var isFirstBudget by rememberSaveable { mutableStateOf(saved == null) }
    var typed by rememberSaveable { mutableStateOf("") }
    var isTurningOff by remember { mutableStateOf(false) }
    var isSaving by remember { mutableStateOf(false) }
    var toast by remember { mutableStateOf<ProToastData?>(null) }
    val notSaved = ProToastData(ProToastKind.Problem, stringResource(R.string.more_budget_not_saved))

    fun openKeypad() {
        isFirstBudget = saved == null
        typed = saved?.let { AmountInput.formatMoney(it.amount.valueInCents).replace(",", "") }.orEmpty()
        hasAmountStep = true
        step = BudgetStep.Keypad
    }

    fun store(money: Money?) {
        if (isSaving) return
        isSaving = true
        isTurningOff = money == null
        toast = null
        scope.launch {
            if (save(money)) {
                hasAmountStep = true
                step = BudgetStep.Amount
            } else {
                toast = notSaved
            }
            isTurningOff = false
            isSaving = false
        }
    }

    val back = { if (step == BudgetStep.Keypad && hasAmountStep) step = BudgetStep.Amount else onBack() }
    BackHandler(onBack = back)
    AnimatedContent(
        targetState = step,
        transitionSpec = { motion.stepTransition(initialState.ordinal, targetState.ordinal, reduceMotion, rtl) },
        label = "budgetStep",
    ) { shown ->
        when (shown) {
            BudgetStep.Amount ->
                AmountStep(
                    saved = saved.takeUnless { isTurningOff },
                    homeCurrency = homeCurrency,
                    onSwitch = { on -> if (on) openKeypad() else store(null) },
                    onEdit = ::openKeypad,
                    month = month,
                    onBack = back,
                )
            BudgetStep.Keypad ->
                KeypadStep(
                    typed = typed,
                    isFirstBudget = isFirstBudget,
                    homeCurrency = homeCurrency,
                    onType = { typed = it },
                    onSave = ::store,
                    onBack = back,
                )
        }
    }
    ProToastHost(toast = toast, onDismiss = { toast = null })
}

@Composable
private fun BudgetPage(
    title: String,
    onBack: () -> Unit,
    systemBack: Boolean = true,
    content: @Composable ColumnScope.() -> Unit,
) {
    val dimens = ProExpenseTheme.dimensions
    Column(
        modifier =
            Modifier
                .fillMaxSize()
                .background(ProExpenseTheme.colors.paper)
                .statusBarsPadding()
                .navigationBarsPadding()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = dimens.screenPadding),
    ) {
        ProFlatHeader(title = title, onBack = onBack, outerInset = dimens.screenPadding, systemBack = systemBack)
        content()
    }
}

@Composable
private fun AmountStep(
    saved: Money?,
    homeCurrency: CurrencyCode,
    onSwitch: (Boolean) -> Unit,
    onEdit: () -> Unit,
    month: BudgetMonth,
    onBack: () -> Unit,
) {
    val dimens = ProExpenseTheme.dimensions
    BudgetPage(stringResource(R.string.more_monthly_budget), onBack, systemBack = false) {
        MoreBudgetToggleRow(
            checked = saved != null,
            onCheckedChange = onSwitch,
            modifier = Modifier.padding(vertical = dimens.space4),
        )
        if (saved != null) {
            ProCard(Modifier.fillMaxWidth().padding(top = dimens.space8, bottom = dimens.space10)) {
                Column(verticalArrangement = Arrangement.spacedBy(dimens.space16)) {
                    AmountDisplay(
                        amountText = saved.fullAmount(homeCurrency),
                        currencySymbol = currencySymbol(homeCurrency.code),
                        currencyCode = homeCurrency.code,
                        isZero = false,
                        modifier = Modifier.fillMaxWidth(),
                    )
                    ProButton(
                        text = stringResource(R.string.more_budget_edit),
                        onClick = onEdit,
                        variant = ProButtonVariant.SecondaryAccent,
                        fillMaxWidth = true,
                        leading = {
                            ProIcon(
                                glyph = ProIconGlyph.Edit,
                                contentDescription = null,
                                tint = ProExpenseTheme.colors.primaryText,
                                size = dimens.iconInline,
                            )
                        },
                    )
                }
            }
            MonthStartRow(month)
        }
    }
}

/** The day the budget's month is counted from, and the way to its start. */
@Immutable
data class BudgetMonth(
    val today: LocalDate,
    val onChangeStart: () -> Unit = {},
)

/** REQ-MORE-4 R12: the budget's own month, and the way to change it. */
@Composable
private fun MonthStartRow(month: BudgetMonth) {
    val calendarStart = LocalCalendarStart.current
    val today = month.today
    val dates = rememberDateRangeText(today.year).monthDates(calendarStart.month(today), today)
    val row =
        MoreSettingRowUi(
            id = MONTH_START_ROW_ID,
            icon = ProDuoGlyph.Calendar,
            label = stringResource(R.string.month_starts_on),
            group = MoreSettingGroup.General,
            value = stringResource(SharedR.string.day_of_month, calendarStart.monthDay),
            detail = stringResource(R.string.more_budget_this_month, dates),
        )
    MoreGroupCard(listOf(row), Modifier.padding(bottom = ProExpenseTheme.dimensions.space16)) {
        MoreSettingRow(setting = it, onClick = month.onChangeStart, onToggle = {})
    }
}

@Composable
private fun budgetResetText(): String {
    val calendarStart = LocalCalendarStart.current
    val day = calendarStart.monthDay
    return when {
        calendarStart.isCalendarMonth -> stringResource(R.string.more_budget_toggle_caption)
        day > CalendarStart.LAST_DAY_IN_EVERY_MONTH -> stringResource(R.string.more_budget_caption_last_day, day)
        else -> stringResource(R.string.more_budget_caption_day, day)
    }
}

private const val CENTS = 100L

/** With its cents, as the design shows a saved amount; [AmountInput.formatMoney] leaves out ".00". */
private fun Money.fullAmount(homeCurrency: CurrencyCode): String {
    val text = AmountInput.formatMoney(amount.valueInCents)
    val isWhole = amount.valueInCents % CENTS == 0L
    return if (isWhole && CurrencyCatalog.fractionDigitsFor(homeCurrency.code) > 0) "$text.00" else text
}

@Composable
private fun KeypadStep(
    typed: String,
    isFirstBudget: Boolean,
    homeCurrency: CurrencyCode,
    onType: (String) -> Unit,
    onSave: (Money) -> Unit,
    onBack: () -> Unit,
) {
    val dimens = ProExpenseTheme.dimensions
    val fractionDigits = CurrencyCatalog.fractionDigitsFor(homeCurrency.code)
    val canSave = AmountInput.canProceed(typed)
    val title = if (isFirstBudget) R.string.home_card_set_budget else R.string.more_budget_edit
    BudgetPage(stringResource(title), onBack, systemBack = false) {
        AmountDisplay(
            amountText = AmountInput.formatDisplay(typed),
            currencySymbol = currencySymbol(homeCurrency.code),
            currencyCode = homeCurrency.code,
            isZero = !canSave,
            modifier = Modifier.fillMaxWidth().padding(top = dimens.space18),
        )
        if (isFirstBudget) {
            Text(
                text = budgetResetText(),
                style = ProExpenseTheme.typography.caption,
                color = ProExpenseTheme.colors.onSurfaceMuted,
                modifier = Modifier.padding(top = dimens.space8),
            )
        }
        NumericKeypad(
            actionsEnabled = canSave,
            onKey = { key -> onType(AmountInput.applyKey(typed, key, fractionDigits)) },
            onBackspace = { onType(AmountInput.applyBackspace(typed)) },
            onSave = {},
            // parseOrNull rounds to the cent; a double × 100 truncated 0.29 to 0.28.
            onNext = { Amount.parseOrNull(typed)?.let { onSave(Money(it, homeCurrency)) } },
            // One action only: the "Next" slot carries the save.
            nextLabel = stringResource(R.string.more_budget_save),
            showSaveAction = false,
            showDecimalKey = fractionDigits > 0,
            modifier = Modifier.fillMaxWidth().padding(vertical = dimens.space16),
        )
    }
}

@Composable
private fun MoreBudgetToggleRow(
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = ProExpenseTheme.colors
    val dimens = ProExpenseTheme.dimensions
    val typography = ProExpenseTheme.typography

    Row(
        modifier =
            modifier
                .fillMaxWidth()
                .proSwitchRow(checked = checked, onCheckedChange = onCheckedChange)
                .heightIn(min = dimens.touchTargetMin),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(dimens.space12),
    ) {
        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(dimens.space4)) {
            Text(
                text = stringResource(R.string.more_monthly_budget),
                style = typography.bodyMedium,
                color = colors.onSurface,
            )
            Text(
                text = budgetResetText(),
                style = typography.caption,
                color = colors.onSurfaceMuted,
            )
        }
        ProSwitch(
            checked = checked,
        )
    }
}

@Preview(
    name = "Budget — saved amount",
    widthDp = ProArtboard.PIXEL_9_PRO_WIDTH_DP,
    heightDp = ProArtboard.PIXEL_9_PRO_HEIGHT_DP,
)
@Composable
private fun BudgetSavedPreview() = BudgetPreview(BudgetOnScreen.Known(previewBudget))

@Preview(
    name = "Budget — saved amount (dark)",
    widthDp = ProArtboard.PIXEL_9_PRO_WIDTH_DP,
    heightDp = ProArtboard.PIXEL_9_PRO_HEIGHT_DP,
)
@Composable
private fun BudgetSavedDarkPreview() = BudgetPreview(BudgetOnScreen.Known(previewBudget), darkTheme = true)

@Preview(
    name = "Budget — first budget",
    widthDp = ProArtboard.PIXEL_9_PRO_WIDTH_DP,
    heightDp = ProArtboard.PIXEL_9_PRO_HEIGHT_DP,
)
@Composable
private fun BudgetFirstPreview() = BudgetPreview(BudgetOnScreen.Known(null))

@Preview(
    name = "Budget — edit",
    widthDp = ProArtboard.PIXEL_9_PRO_WIDTH_DP,
    heightDp = ProArtboard.PIXEL_9_PRO_HEIGHT_DP,
)
@Composable
private fun BudgetEditPreview() {
    ProExpenseTheme {
        KeypadStep("2750", isFirstBudget = false, CurrencyCode("USD"), onType = {}, onSave = {}, onBack = {})
    }
}

@Preview(
    name = "Budget — off",
    widthDp = ProArtboard.PIXEL_9_PRO_WIDTH_DP,
    heightDp = ProArtboard.PIXEL_9_PRO_HEIGHT_DP,
)
@Composable
private fun BudgetOffPreview() {
    val month = BudgetMonth(previewToday)
    ProExpenseTheme { AmountStep(null, CurrencyCode("USD"), onSwitch = {}, onEdit = {}, month = month, onBack = {}) }
}

@Preview(
    name = "Budget — not read yet",
    widthDp = ProArtboard.PIXEL_9_PRO_WIDTH_DP,
    heightDp = ProArtboard.PIXEL_9_PRO_HEIGHT_DP,
)
@Composable
private fun BudgetReadingPreview() = BudgetPreview(BudgetOnScreen.Reading)

@Preview(
    name = "Budget — month from day 15",
    widthDp = ProArtboard.PIXEL_9_PRO_WIDTH_DP,
    heightDp = ProArtboard.PIXEL_9_PRO_HEIGHT_DP,
)
@Composable
private fun BudgetMonthFromDay15Preview() {
    CompositionLocalProvider(LocalCalendarStart provides CalendarStart(firstDayOfWeek = 1, monthDay = 15)) {
        BudgetPreview(BudgetOnScreen.Known(previewBudget))
    }
}

private val previewToday = LocalDate(2026, 5, 21)
private val previewBudget = Money(Amount(250_000L), CurrencyCode("USD"))

@Composable
private fun BudgetPreview(
    budget: BudgetOnScreen,
    darkTheme: Boolean = false,
) {
    ProExpenseTheme(darkTheme = darkTheme) {
        MoreBudgetScreen(budget, CurrencyCode("USD"), onSave = { true }, onBack = {})
    }
}
