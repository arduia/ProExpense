package com.arduia.expense.storage.repository

import com.arduia.expense.data.AmountsText
import com.arduia.expense.data.DataAmounts
import com.arduia.expense.data.DataKind
import com.arduia.expense.data.SignOutStep
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

/** US-ACC-3 Scenario 7: the next start knows what a sign-out still has to do. */
class KeyValueSignOutMarkTest {
    private val store = MapKeyValueStore()

    @Test
    fun everyStep_isReadBackAfterARestart() {
        val amounts = DataAmounts(kinds = mapOf(DataKind.EXPENSES to 3), trips = 1, friends = 2, firstExpenseAt = 5, lastExpenseAt = 9)
        listOf(
            SignOutStep(isRemoving = true, wasRecordsOn = true, checkedAt = 1_796_500_000_000L, keptFrom = null, keptAmounts = null),
            SignOutStep(isRemoving = true, wasRecordsOn = false, checkedAt = null, keptFrom = null, keptAmounts = null),
            SignOutStep(
                isRemoving = false,
                wasRecordsOn = true,
                checkedAt = null,
                keptFrom = "a1b2c3d4",
                keptAmounts = AmountsText.write(amounts),
            ),
        ).forEach { step ->
            KeyValueSignOutMark(store).step = step
            assertEquals(step, KeyValueSignOutMark(store).step)
        }
        assertEquals(amounts, AmountsText.read(KeyValueSignOutMark(store).step!!.keptAmounts!!))
    }

    @Test
    fun theMarkIsGone_whenItIsDone() {
        assertNull(KeyValueSignOutMark(store).step)
        KeyValueSignOutMark(store).step = SignOutStep(true, true, 1, null, null)
        KeyValueSignOutMark(store).step = null
        assertNull(KeyValueSignOutMark(store).step)
        assertEquals(emptyMap(), store.values.toMap())
    }
}
