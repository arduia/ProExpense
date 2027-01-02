package com.arduia.expense.data

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class AmountsTextTest {
    private val all =
        DataAmounts(
            kinds = mapOf(DataKind.EXPENSES to 3, DataKind.PLANS to 2, DataKind.SHARED_COSTS to 4),
            trips = 1,
            groups = 1,
            paybacks = 1,
            firstExpenseAt = 10,
            lastExpenseAt = 20,
            friends = 2,
            categories = 1,
        )

    @Test
    fun whatIsWrittenIsReadBack() {
        assertEquals(all, AmountsText.read(AmountsText.write(all)))
        assertEquals(DataAmounts(), AmountsText.read(AmountsText.write(DataAmounts())))
    }

    @Test
    fun unknownAndBrokenPartsAreLeftOut() {
        assertEquals(DataAmounts(friends = 2), AmountsText.read("friends=2,stars=9,trips=,=,groups=-4"))
    }

    @Test
    fun onlyWhatCameLaterCounts() {
        assertTrue(all.since(all).isNothingRecorded)
        val before = DataAmounts(kinds = mapOf(DataKind.EXPENSES to 1, DataKind.LOANS to 5), friends = 2)
        val later = all.since(before)
        assertEquals(2, later[DataKind.EXPENSES])
        assertEquals(0, later[DataKind.LOANS])
        assertEquals(0, later.friends)
    }
}
