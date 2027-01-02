package com.arduia.expense.storage.repository

import com.arduia.expense.data.BackupEntries
import com.arduia.expense.domain.Amount
import com.arduia.expense.domain.CurrencyCode
import com.arduia.expense.domain.Money
import com.arduia.expense.domain.Participant
import com.arduia.expense.domain.ParticipantId
import com.arduia.expense.domain.PersonLedger
import com.arduia.expense.domain.SharedCost
import com.arduia.expense.domain.SharedCostId
import com.arduia.expense.domain.SplitStrategy
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

/** REQ-PRD-6 R12: what stays open when a share changes after it was settled. */
class PaidShareTest {
    private val phone = FullPhone()
    private val usd = CurrencyCode("USD")
    private val splits get() = phone.storage.sharedCostRepository

    private fun dinner(
        cents: Long,
        currency: CurrencyCode = usd,
    ) = SharedCost(
        id = SharedCostId("dinner"),
        title = "Dinner",
        total = Money(Amount(cents), currency),
        participants = listOf(Participant(ParticipantId("me"), "You"), Participant(ParticipantId("m"), "Maya")),
        splitStrategy = SplitStrategy.EqualSplit,
        recordedAtEpochMillis = 1_000,
    )

    private suspend fun FullPhone.stored() = value(storage.sharedCostRepository.getById(SharedCostId("dinner")))!!

    private suspend fun raiseTo(cents: Long) =
        value(splits.update(phone.stored().copy(total = Money(Amount(cents), usd), paidCents = emptyMap())))

    private suspend fun settle(isPaid: Boolean = true) = value(phone.storage.splitPeopleRepository.setPaid(maya().value, isPaid))

    private suspend fun FullPhone.maya() = stored().participants[1].id

    private suspend fun maya() = phone.maya()

    private suspend fun FullPhone.open() = stored().openShare(maya()).amount.valueInCents

    private suspend fun start() {
        value(splits.update(dinner(7_200)))
        settle()
    }

    // C16
    @Test
    fun onlyTheRestIsOpenWhenTheShareRises() =
        runTest {
            start()
            assertEquals(0, phone.open())
            raiseTo(8_200)
            assertEquals(500, phone.open())
            val item =
                PersonLedger
                    .build(listOf(phone.stored()), emptyList(), emptyList())
                    .people()
                    .single()
                    .items
                    .single()
            assertEquals(4_100L to 500L, item.money.amount.valueInCents to item.openAmount.amount.valueInCents)
            raiseTo(9_200)
            assertEquals(1_000, phone.open(), "still what was paid first")
        }

    @Test
    fun aSmallerShareStaysSettledAndTheFirstAmountNeedsNoNote() =
        runTest {
            start()
            raiseTo(6_000)
            assertEquals(0, phone.open())
            raiseTo(7_200)
            assertEquals(emptyMap(), phone.stored().paidCents)
        }

    @Test
    fun settlingAgainPaysTheRestAndUndoOpensTheWholeShare() =
        runTest {
            start()
            raiseTo(8_200)
            settle()
            assertEquals(0, phone.open())
            settle(isPaid = false)
            assertEquals(4_100, phone.open())
        }

    @Test
    fun anotherCurrencyKeepsThePersonSettled() =
        runTest {
            start()
            value(splits.update(phone.stored().copy(total = Money(Amount(9_000), CurrencyCode("EUR")))))
            assertEquals(0, phone.open())
        }

    @Test
    fun theRestComesBackFromABackupThatOnlyNewAppsOpen() =
        runTest {
            start()
            assertFalse(BackupEntries.needNewApp(phone.export()))
            raiseTo(8_200)
            val files = phone.export()
            assertTrue(BackupEntries.needNewApp(files))
            val other = FullPhone()
            value(other.storage.importExportRepository.restore(files, withSettings = false))
            assertEquals(500, other.open())
        }

    private suspend fun FullPhone.export() = value(storage.importExportRepository.exportGrouped())
}
