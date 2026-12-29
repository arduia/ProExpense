package com.arduia.expense.storage.repository

import com.arduia.expense.storage.db.ProExpenseDatabase
import com.arduia.expense.storage.db.SettingQueries

/** One setting that is the same on every phone. [write] answers null for a value this version cannot use. */
private class SharedSetting(
    val id: String,
    val read: (AppMetaSnapshot) -> String?,
    val write: AppMetaSnapshot.(String?) -> AppMetaSnapshot?,
)

private const val DAYS_IN_A_MONTH = 31L
private const val WEEK = "week_starts_on"
private const val MONTH = "month_starts_on"

/** The rule of `CurrencyCode`; a code this version has no symbol for is shown as it is. */
private val currencyCode = Regex("[A-Z]{3}")

private val homeCurrency =
    SharedSetting("home_currency", { it.homeCurrencyCode }, { code ->
        code?.takeIf(currencyCode::matches)?.let { copy(homeCurrencyCode = it) }
    })

private val others =
    listOf(
        SharedSetting("default_category", { it.defaultCategoryId }, { copy(defaultCategoryId = it) }),
        SharedSetting(WEEK, { it.weekStartsOn }, { week -> week?.let { copy(weekStartsOn = it) } }),
        SharedSetting(MONTH, { it.monthStartsOn.toString() }, { value ->
            value?.toLongOrNull()?.takeIf { it in 1..DAYS_IN_A_MONTH }?.let { copy(monthStartsOn = it) }
        }),
        SharedSetting("tax_enabled", { if (it.taxEnabled) "1" else "0" }, { copy(taxEnabled = it == "1") }),
        SharedSetting("tax_percent", { it.taxBasisPoints?.toString() }, { copy(taxBasisPoints = it?.toLongOrNull()) }),
        SharedSetting("tax_categories", { it.taxCategoryIds }, { ids -> ids?.let { copy(taxCategoryIds = it) } }),
    )

/** One budget for each home currency: 500 dollars must not become 500 yen on a phone that counts in yen. */
private fun budgetIn(currency: String) =
    SharedSetting("monthly_budget:$currency", { it.monthlyBudgetCents?.toString() }, { value ->
        val cents = value?.toLongOrNull()
        if (value != null && cents == null) null else copy(monthlyBudgetCents = cents)
    })

/**
 * Carries the settings that sync between `app_meta` and the `setting` rows (REQ-SYNC-3 R41).
 * Call it in a transaction.
 */
internal class SharedSettings(
    private val queries: SettingQueries,
) {
    /** After a change made on this phone; returns [new], or with the budget already known in a new home currency. */
    fun changed(
        old: AppMetaSnapshot,
        new: AppMetaSnapshot,
    ): AppMetaSnapshot {
        others.filter { it.read(new) != it.read(old) }.forEach { send(it, new) }
        val budget = budgetIn(new.homeCurrencyCode)
        val isOtherCurrency = new.homeCurrencyCode != old.homeCurrencyCode
        // Not before the first sync: a phone that joins a copy takes the currency of the copy (R42).
        if (isOtherCurrency && homeCurrency.id in rows()) send(homeCurrency, new)
        return when {
            isOtherCurrency && new.monthlyBudgetCents == null -> budget.takenFrom(rows(), new)
            isOtherCurrency || new.monthlyBudgetCents != old.monthlyBudgetCents -> new.also { send(budget, it) }
            else -> new
        }
    }

    /** [settings] with everything the other phones changed. */
    fun received(settings: AppMetaSnapshot): AppMetaSnapshot {
        val rows = rows()
        val inCurrency = homeCurrency.takenFrom(rows, settings)
        val isOtherCurrency = inCurrency.homeCurrencyCode != settings.homeCurrencyCode
        val start = if (isOtherCurrency) inCurrency.copy(monthlyBudgetCents = null) else inCurrency
        val shared = others + budgetIn(start.homeCurrencyCode)
        return shared.fold(start) { taken, setting -> setting.takenFrom(rows, taken) }
    }

    /** After everything in Drive was read: without a home currency there, the one of this phone is it. */
    fun offerHomeCurrency(settings: AppMetaSnapshot) {
        if (settings.onboardingCompleted) queries.offerSetting(homeCurrency.id, homeCurrency.read(settings))
    }

    fun forgetCalendar() = listOf(WEEK, MONTH).forEach { queries.forgetSetting(it) }

    private fun SharedSetting.takenFrom(
        rows: Map<String, String?>,
        settings: AppMetaSnapshot,
    ) = if (id in rows) settings.write(rows[id]) ?: settings else settings

    private fun send(
        setting: SharedSetting,
        settings: AppMetaSnapshot,
    ) {
        queries.upsertSetting(setting.id, setting.read(settings))
    }

    private fun rows() = queries.selectSettings().executeAsList().associate { it.id to it.value_ }
}

/** Puts settings that came from another phone where the app reads them. */
internal fun ProExpenseDatabase.takeInSettings() {
    val settings = appMetaQueries.snapshot()
    val received = SharedSettings(settingQueries).received(settings)
    if (received != settings) appMetaQueries.write(received)
}

/** The settings of a backup (REQ-MORE-5 R17) are the ones that are the same on every phone. */
internal fun AppMetaSnapshot.toBackup(): Map<String, String> =
    (listOf(homeCurrency) + others + budgetIn(homeCurrencyCode))
        .mapNotNull { setting -> setting.read(this)?.let { setting.id to it } }
        .toMap()

/** A setting that [values] does not name stays as it is. */
internal fun AppMetaSnapshot.withBackup(values: Map<String, String>): AppMetaSnapshot {
    fun SharedSetting.applied(to: AppMetaSnapshot) = values[id]?.let { to.write(it) } ?: to
    val general = (listOf(homeCurrency) + others).fold(this) { settings, setting -> setting.applied(settings) }
    return budgetIn(general.homeCurrencyCode).applied(general)
}
