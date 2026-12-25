package com.arduia.expense.feature.reports.words

import android.content.Context
import android.content.res.Configuration
import androidx.compose.runtime.getValue
import com.arduia.expense.feature.reports.MissingPart
import com.arduia.expense.feature.reports.R
import com.arduia.expense.feature.reports.REPORT_INCOME_KEY
import com.arduia.expense.feature.reports.ReportFileName
import com.arduia.expense.feature.reports.ReportFilePart
import com.arduia.expense.feature.reports.ReportFormat
import com.arduia.expense.feature.reports.ReportOrder
import com.arduia.expense.feature.reports.ReportPaper
import com.arduia.expense.feature.reports.ReportPartGroup
import com.arduia.expense.feature.reports.ReportPeriod
import com.arduia.expense.feature.reports.ReportPeriodKind
import com.arduia.expense.ui.design.AppLanguage
import kotlinx.datetime.LocalDate
import java.util.Locale

/** The words in another language than the app's, for a file and its suggested name. */
fun Context.wordsIn(
    language: AppLanguage,
    today: LocalDate,
    homeCurrency: String,
    categories: ReportCategoryLook,
): ReportWords {
    val locale = Locale.forLanguageTag(language.tag)
    val configuration = Configuration(resources.configuration).apply { setLocale(locale) }
    return ReportWords(createConfigurationContext(configuration).resources, locale, today, homeCurrency, categories)
}

/** "May 2026 report": what a file is called until the user names it. */
fun ReportWords.fileName(period: ReportPeriod): String {
    val dates =
        when (period.kind) {
            ReportPeriodKind.Month -> dates.monthYear(period.start)
            ReportPeriodKind.Year -> text(R.string.reports_year_name, period.start.year.toString())
            ReportPeriodKind.Week, ReportPeriodKind.Custom -> dates.range(period.span, withYear = true)
        }
    return ReportFileName.clean(text(R.string.reports_file_name_suggested, dates))
}

internal val ReportFormat.label: Int
    get() =
        when (this) {
            ReportFormat.Pdf -> R.string.reports_format_pdf
            ReportFormat.Csv -> R.string.reports_format_csv
            ReportFormat.Picture -> R.string.reports_format_picture
            ReportFormat.Text -> R.string.reports_format_text
        }

internal val ReportPaper.label: Int
    get() =
        when (this) {
            ReportPaper.A4 -> R.string.reports_paper_a4
            ReportPaper.Letter -> R.string.reports_paper_letter
        }

internal val ReportOrder.label: Int
    get() =
        when (this) {
            ReportOrder.Date -> R.string.reports_order_date
            ReportOrder.Category -> R.string.reports_order_category
            ReportOrder.Amount -> R.string.reports_order_amount
        }

internal val ReportPartGroup.label: Int
    get() =
        when (this) {
            ReportPartGroup.Spending -> R.string.reports_tab_spending
            ReportPartGroup.Money -> R.string.reports_tab_money
            ReportPartGroup.People -> R.string.reports_tab_people
            ReportPartGroup.PlansAndYear -> R.string.reports_part_group_plans
        }

private val partLabels =
    mapOf(
        ReportFilePart.Summary to R.string.reports_part_summary,
        ReportFilePart.Categories to R.string.reports_part_categories,
        ReportFilePart.Biggest to R.string.reports_part_biggest,
        ReportFilePart.Entries to R.string.reports_part_entries,
        ReportFilePart.Income to R.string.reports_part_income,
        ReportFilePart.Budget to R.string.reports_budget,
        ReportFilePart.Bills to R.string.reports_repeating_bills,
        ReportFilePart.OtherCurrencies to R.string.reports_other_currencies,
        ReportFilePart.Debts to R.string.reports_part_loans,
        ReportFilePart.SharedBills to R.string.reports_shared_bills,
        ReportFilePart.Plans to R.string.reports_part_plans,
        ReportFilePart.Year to R.string.reports_part_year,
    )

internal val ReportFilePart.label: Int get() = partLabels.getValue(this)

private val missingLabels =
    mapOf(
        MissingPart.NoEntries to R.string.reports_missing_entries,
        MissingPart.NothingSpent to R.string.reports_missing_spent,
        MissingPart.OnlyThisMonth to R.string.reports_missing_this_month,
        MissingPart.NoBudget to R.string.reports_missing_budget,
        MissingPart.NoBills to R.string.reports_missing_bills,
        MissingPart.NoOtherCurrency to R.string.reports_missing_currency,
        MissingPart.NeverShared to R.string.reports_people_empty_title,
        MissingPart.NothingOpen to R.string.reports_people_quiet_title,
        MissingPart.NoSharedBill to R.string.reports_missing_shared,
        MissingPart.NoPlans to R.string.reports_missing_plans,
        MissingPart.OnlyEntries to R.string.reports_csv_only,
    )

internal fun ReportWords.missing(reason: MissingPart): String =
    if (reason == MissingPart.OnlyInHomeCurrency) {
        text(R.string.reports_missing_home, homeCurrency)
    } else {
        text(missingLabels.getValue(reason))
    }

internal fun ReportWords.categoryChoice(key: String): String =
    if (key == REPORT_INCOME_KEY) text(R.string.reports_money_in) else category(key)
