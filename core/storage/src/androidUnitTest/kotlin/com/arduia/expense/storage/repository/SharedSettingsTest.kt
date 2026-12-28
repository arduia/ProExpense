package com.arduia.expense.storage.repository

import com.arduia.expense.data.Result
import com.arduia.expense.data.TaxSettings
import com.arduia.expense.data.WeekStart
import com.arduia.expense.domain.Amount
import com.arduia.expense.domain.CurrencyCode
import com.arduia.expense.domain.Money
import com.arduia.expense.domain.TaxPercent
import com.arduia.expense.storage.migration.exec
import com.arduia.expense.storage.migration.rows
import com.arduia.expense.storage.migration.text
import kotlinx.coroutines.Dispatchers.Unconfined
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.toList
import kotlinx.coroutines.launch
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertIs
import kotlin.test.assertNull

/** REQ-SYNC-3 R41 and R42, C68 to C74: the settings that are the same on every phone. */
class SharedSettingsTest {
    private val drive = RowDrive()
    private val a = Phone("a")
    private val b = Phone("b")

    private class Phone(
        id: String,
        currency: String = "USD",
        isSetUp: Boolean = true,
    ) {
        val rows = RowPhone(id)
        val store = AppMetaLocalStore(rows.database, Unconfined)
        val budgets = AppMetaBudgetRepository(store)
        val calendar = AppMetaCalendarStartRepository(store, rows.database.appMetaQueries, Unconfined)

        init {
            currency(currency)
            runBlocking { store.update { it.copy(onboardingCompleted = isSetUp) } }
        }

        fun currency(code: String) = done(runBlocking { AppMetaCurrencySettingsRepository(store).setHomeCurrency(CurrencyCode(code)) })

        fun budget(cents: Long?) =
            done(runBlocking { budgets.setMonthlyBudget(cents?.let { Money(Amount(it), CurrencyCode(settings().homeCurrencyCode)) }) })

        fun settings() = runBlocking { store.read() }

        fun done(result: Result<*>) {
            assertIs<Result.Success<*>>(result)
        }
    }

    private fun sync(vararg phones: Phone) = settleAll(drive, *phones.map { it.rows }.toTypedArray())

    // C68
    @Test
    fun `the budget reaches the other phone, and so does removing it`() {
        a.budget(50_000)
        sync(a, b)
        assertEquals(50_000, b.settings().monthlyBudgetCents)

        b.budget(70_000)
        sync(a, b)
        assertEquals(70_000, a.settings().monthlyBudgetCents)

        a.budget(null)
        sync(a, b)
        assertNull(b.settings().monthlyBudgetCents)
        assertEquals(a.rows.content(), b.rows.content())
    }

    // C68
    @Test
    fun `every shared setting reaches the other phone and nothing of the lock, look or account does`() =
        runTest {
            a.store.update {
                it.copy(pinHash = "secret", securityAnswerHash = "answer", themeMode = "dark", languageTag = "my", displayName = "Maya")
            }
            a.done(AppMetaDefaultCategoryRepository(a.store).setDefaultCategoryId("bills"))
            a.done(a.calendar.setWeekStart(WeekStart.entries.last()))
            a.done(a.calendar.setMonthDay(25))
            a.done(AppMetaTaxSettingsRepository(a.store).save(TaxSettings(true, TaxPercent.ofOrNull(700), setOf("food", "bills"))))
            sync(a, b)

            val expected = a.settings()
            val none = AppMetaSnapshot.DEFAULT
            assertEquals(
                expected.copy(
                    pinHash = none.pinHash,
                    securityAnswerHash = none.securityAnswerHash,
                    themeMode = none.themeMode,
                    languageTag = none.languageTag,
                    displayName = none.displayName,
                ),
                b.settings(),
            )
            assertEquals(
                25,
                b.calendar
                    .observe()
                    .first()
                    .monthDay,
            )
            val sent =
                drive.files.values
                    .flatMap { it.second }
                    .filter { it.startsWith("[\"setting\"") }
            assertEquals(7, sent.size)
            assertEquals(emptyList(), sent.filter { "secret" in it || "answer" in it || "dark" in it || "Maya" in it })
        }

    // C69: a phone that never touched its settings must not push its defaults over the ones in Drive.
    @Test
    fun `a new phone sends no defaults`() {
        a.budget(50_000)
        a.done(runBlocking { a.calendar.setMonthDay(25) })
        sync(a)

        assertEquals("0", b.rows.value("SELECT count(*) FROM setting"))
        sync(b, a)
        assertEquals(50_000L to 25L, a.settings().monthlyBudgetCents to a.settings().monthStartsOn)
        assertEquals(50_000L to 25L, b.settings().monthlyBudgetCents to b.settings().monthStartsOn)

        drive.uploads = 0
        sync(a, b)
        assertEquals(0, drive.uploads)
    }

    // C70
    @Test
    fun `a budget is only used in its own currency`() {
        a.budget(50_000)
        sync(a, b)
        a.rows.put("setting", "home_currency", "value" to "JPY")
        sync(a, b)
        assertEquals("JPY" to null, b.settings().homeCurrencyCode to b.settings().monthlyBudgetCents)

        b.budget(3_000_000)
        b.currency("USD")
        b.budget(50_000)
        sync(a, b)
        assertEquals("USD" to 50_000L, a.settings().homeCurrencyCode to a.settings().monthlyBudgetCents)
        assertEquals("3000000", a.rows.value("SELECT value FROM setting WHERE id = 'monthly_budget:JPY'"))
    }

    // C73
    @Test
    fun `the home currency reaches the other phone with its budget`() =
        runTest {
            a.budget(50_000)
            sync(a, b)
            val seen = mutableListOf<String>()
            val job = launch(Unconfined) { AppMetaCurrencySettingsRepository(b.store).observeHomeCurrency().collect { seen += it.code } }

            a.currency("THB")
            a.budget(900_000)
            sync(a, b)
            assertEquals("THB" to 900_000L, b.settings().homeCurrencyCode to b.settings().monthlyBudgetCents)

            b.currency("JPY")
            sync(a, b)
            job.cancel()
            assertEquals("JPY", a.settings().homeCurrencyCode)
            assertEquals(listOf("USD", "THB", "JPY"), seen)
            assertEquals(a.rows.content(), b.rows.content())
        }

    // C74: what was picked while setting up a second phone is no wish to change the first one.
    @Test
    fun `a phone that joins takes the home currency of the copy`() {
        a.currency("THB")
        sync(a)
        val yours = Phone("z", currency = "EUR")
        assertEquals("0", yours.rows.value("SELECT count(*) FROM setting"))

        sync(yours, a)

        assertEquals("THB" to "THB", a.settings().homeCurrencyCode to yours.settings().homeCurrencyCode)
    }

    // C74
    @Test
    fun `before the setup is finished no home currency is sent`() {
        val new = Phone("new", isSetUp = false)
        sync(new)
        assertEquals("0", new.rows.value("SELECT count(*) FROM setting"))
    }

    // C74
    @Test
    fun `a home currency that is none changes nothing`() {
        a.budget(50_000)
        sync(a, b)
        a.rows.put("setting", "home_currency", "value" to "dollars")
        sync(a, b)
        assertEquals("USD" to 50_000L, b.settings().homeCurrencyCode to b.settings().monthlyBudgetCents)
    }

    // C68: Home and More follow without being opened again.
    @Test
    fun `an open screen hears of a budget from another phone`() =
        runTest {
            val seen = mutableListOf<Money?>()
            val job = launch(Unconfined) { b.budgets.observeMonthlyBudget().toList(seen) }
            a.budget(50_000)
            sync(a, b)
            job.cancel()
            assertEquals(listOf(null, 50_000L), seen.map { it?.amount?.valueInCents })
        }

    // C69
    @Test
    fun `a value that this version cannot use changes nothing`() {
        a.budget(50_000)
        sync(a, b)
        a.rows.put("setting", "monthly_budget:USD", "value" to "a lot")
        a.rows.put("setting", "month_starts_on", "value" to "40")
        a.rows.put("setting", "of_a_later_version", "value" to "x")
        sync(a, b)
        assertEquals(50_000L to 1L, b.settings().monthlyBudgetCents to b.settings().monthStartsOn)
        assertEquals("x", b.rows.value("SELECT value FROM setting WHERE id = 'of_a_later_version'"))
    }

    // C71, R18: clearing is for this phone only.
    @Test
    fun `clearing one phone leaves the settings of the others, and they come back`() {
        a.budget(50_000)
        a.done(runBlocking { a.calendar.setMonthDay(25) })
        sync(a, b)
        a.done(runBlocking { SqlDelightClearDataRepository(a.rows.database, Unconfined, a.store).clearAll() })
        assertEquals(1, a.settings().monthStartsOn)

        sync(a, b)
        assertEquals(25, b.settings().monthStartsOn)
        assertEquals(50_000L to 25L, a.settings().monthlyBudgetCents to a.settings().monthStartsOn)
    }

    // C72: what was set before the update is sent, and a later change on another phone wins.
    @Test
    fun `settings from before the update are sent once`() {
        for (version in 6..7) {
            val driver = oldDatabase(version)
            driver.exec(
                "INSERT INTO app_meta(id, monthly_budget_cents, home_currency_code, failed_attempt_count, biometric_enrolled, " +
                    "month_starts_on, tax_basis_points, pin_hash, onboarding_completed) VALUES (1, 50000, 'USD', 0, 0, 25, 700, 'v2:hash', 1)",
            )
            driver.update(version)
            assertEquals(
                listOf("home_currency=USD@1", "month_starts_on=25@1", "monthly_budget:USD=50000@1", "tax_percent=700@1"),
                driver.rows("SELECT id || '=' || value || '@' || changed_at FROM setting ORDER BY id") { it.text(0) },
                "from version $version",
            )
        }
    }

    // C72: a phone with the version before kept the rows unopened.
    @Test
    fun `settings that arrived before the update are used after it`() {
        val driver = oldDatabase(7)
        driver.exec("INSERT INTO app_meta(id, home_currency_code, failed_attempt_count, biometric_enrolled) VALUES (1, 'USD', 0, 0)")
        val row = "[\"setting\",{\"id\":\"monthly_budget:USD\",\"value\":\"50000\",\"changed_at\":9,\"changed_by\":\"a\"}]"
        driver.exec("INSERT INTO sync_unknown VALUES ('setting', 'monthly_budget:USD', 9, 'a', NULL, ?)", row)

        val settings = driver.update(7).appMetaQueries.snapshot()

        assertEquals(50_000, settings.monthlyBudgetCents)
    }

    // C77: the other phone was updated first, and version 8 already kept its home currency.
    @Test
    fun `a home currency that arrived before the update is used after it`() {
        val driver = oldDatabase(8)
        driver.exec(
            "INSERT INTO app_meta(id, home_currency_code, failed_attempt_count, biometric_enrolled, onboarding_completed) " +
                "VALUES (1, 'USD', 0, 0, 1)",
        )
        driver.exec("INSERT INTO setting(id, value, changed_at, changed_by) VALUES ('home_currency', 'THB', 9, 'b')")

        val updated = driver.update(8)

        assertEquals("THB", updated.appMetaQueries.snapshot().homeCurrencyCode)
        assertEquals(listOf("THB@9"), driver.rows("SELECT value || '@' || changed_at FROM setting") { it.text(0) })
    }
}
