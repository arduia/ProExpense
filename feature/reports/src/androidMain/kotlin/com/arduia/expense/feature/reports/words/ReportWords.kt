package com.arduia.expense.feature.reports.words

import android.content.res.Resources
import androidx.annotation.PluralsRes
import androidx.annotation.StringRes
import com.arduia.expense.domain.Category
import com.arduia.expense.feature.reports.CurrencyTotal
import com.arduia.expense.feature.reports.R
import com.arduia.expense.feature.reports.REPORT_LENT_KEY
import com.arduia.expense.feature.reports.REPORT_SHARED_KEY
import com.arduia.expense.feature.reports.ReportPeriod
import com.arduia.expense.feature.reports.ReportPeriodKind
import com.arduia.expense.ui.design.AmountInput
import com.arduia.expense.ui.design.currencySymbol
import com.arduia.expense.ui.design.resolveCategoryLabel
import kotlinx.datetime.LocalDate
import java.util.Locale
import kotlin.math.abs

internal const val CENTS = 100
internal const val MINUS = "−"

/** The user's own category names and pictures; the keys are category ids. */
data class ReportCategoryLook(
    val names: Map<String, String> = emptyMap(),
    val iconIds: Map<String, String?> = emptyMap(),
    val colorIds: Map<String, String?> = emptyMap(),
)

fun List<Category>.look(): ReportCategoryLook =
    ReportCategoryLook(
        names = associate { it.id.value to it.name },
        iconIds = associate { it.id.value to it.iconId },
        colorIds = associate { it.id.value to it.colorId },
    )

/** One vocabulary for the page and the file, so both always say the same thing about the same dates (C25). */
class ReportWords(
    private val resources: Resources,
    val locale: Locale,
    val today: LocalDate,
    val homeCurrency: String,
    val categories: ReportCategoryLook = ReportCategoryLook(),
) {
    val dates = ReportDateWords(resources, locale, today)

    fun text(
        @StringRes id: Int,
        vararg args: Any,
    ): String = resources.getString(id, *args)

    fun count(
        @PluralsRes id: Int,
        count: Int,
    ): String = resources.getQuantityString(id, count, count.toString())

    fun money(
        cents: Long,
        currency: String = homeCurrency,
    ): String = (if (cents < 0) MINUS else "") + AmountInput.formatMoney(abs(cents), currencySymbol(currency))

    fun money(total: CurrencyTotal): String = money(total.cents, total.currency)

    /** The original amount with its code: "THB 2,950". */
    fun original(total: CurrencyTotal): String = "${total.currency} ${AmountInput.formatMoney(total.cents)}"

    /** On a tile: the sign and the number alone, in whole units. */
    fun mark(cents: Long): String = (if (cents < 0) MINUS else "+") + AmountInput.formatMoney(abs(cents).wholeUnits())

    fun category(key: String): String =
        when (key) {
            REPORT_LENT_KEY -> text(R.string.reports_money_lent)
            REPORT_SHARED_KEY -> text(R.string.reports_shared_bills)
            else -> resolveCategoryLabel(key, categories.names)
        }

    /** What follows "in": "May", "May 15 – Jun 14", "August 2025", "2026", "7 days". */
    fun periodInSentence(period: ReportPeriod): String =
        when (period.kind) {
            ReportPeriodKind.Month -> dates.month(period)
            ReportPeriodKind.Year -> text(R.string.reports_year_name, period.start.year.toString())
            ReportPeriodKind.Week, ReportPeriodKind.Custom -> count(R.plurals.reports_days, period.soFar(today).days)
        }

    /** The dates by name: "May", "2026", "May 10 – 16". */
    fun period(period: ReportPeriod): String =
        when (period.kind) {
            ReportPeriodKind.Month, ReportPeriodKind.Year -> periodInSentence(period)
            ReportPeriodKind.Week, ReportPeriodKind.Custom -> dates.range(period.span)
        }
}

private fun Long.wholeUnits(): Long = (this + CENTS / 2) / CENTS * CENTS
