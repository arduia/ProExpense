package com.arduia.expense.storage.repository

import com.arduia.expense.data.DataKind
import com.arduia.expense.data.Result
import com.arduia.expense.storage.migration.rows
import com.arduia.expense.storage.migration.text
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotEquals
import kotlin.test.assertTrue

/** REQ-PRD-5 R14: what leaves the phone at a sign-out, and what stays on it. */
class ClearRecordsTest {
    private val phone = FullPhone()
    private val clearing get() = phone.storage.clearDataRepository

    private fun ask(sql: String) = phone.driver.rows(sql) { it.text(0) }

    @Test
    fun theRecordsGo_andTheSettingsStay() =
        runTest {
            phone.fill()
            phone.storage.appMetaStore.update { it.copy(pinHash = "hash", languageTag = "th", onboardingCompleted = true) }
            val settings = phone.storage.appMetaStore.read()
            val phoneId = ask("SELECT phone_id FROM sync_clock")
            val before = clearing.observeAmounts().first()
            assertTrue(before[DataKind.EXPENSES] > 0 && before.friends > 0 && before.categories > 0)

            assertEquals(Result.Success(true), clearing.clearRecords())

            assertTrue(clearing.observeAmounts().first().isNothingRecorded)
            assertEquals(
                settings.copy(defaultCategoryId = null),
                phone.storage.appMetaStore
                    .read()
                    .copy(defaultCategoryId = null),
            )
            assertNotEquals(phoneId, ask("SELECT phone_id FROM sync_clock"))
            // Nothing that another phone would take for a deletion.
            listOf("record", "loan", "person", "plan", "setting", "sync_file", "friend_account").forEach {
                assertEquals(emptyList(), ask("SELECT 'row' FROM $it"), it)
            }
            assertEquals(emptyList(), ask("SELECT name FROM category WHERE is_custom = 1"))
            assertTrue(ask("SELECT name FROM category").isNotEmpty())
        }

    // C16
    @Test
    fun aLaterChangeKeepsEverything() =
        runTest {
            phone.fill()
            val rows = phone.storage.syncRowRepository
            val checked = rows.observeChanges().first()
            val before = clearing.observeAmounts().first()
            phone.driver.execute(null, "UPDATE loan SET note = 'later'", 0)
            assertEquals(Result.Success(false), clearing.clearRecords(checked))
            assertEquals(before, clearing.observeAmounts().first())
            assertEquals(Result.Success(true), clearing.clearRecords(rows.observeChanges().first()))
            assertTrue(clearing.observeAmounts().first().isNothingRecorded)
        }

    // R14: how much is only on this phone
    @Test
    fun whatIsNotSentIsNamed() =
        runTest {
            phone.fill()
            val unsent = phone.storage.syncRowRepository.unsent()
            val all = clearing.observeAmounts().first()
            assertEquals(all[DataKind.LOANS], unsent.amounts[DataKind.LOANS])
            assertEquals(all[DataKind.PLANS], unsent.amounts[DataKind.PLANS])
            assertEquals(all.categories, unsent.amounts.categories)
            assertTrue(unsent.changes >= all[DataKind.EXPENSES])
        }
}
