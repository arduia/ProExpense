package com.arduia.expense.ui.home

import androidx.test.core.app.ApplicationProvider
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

/** REQ-HOME-2 A5 (C16): the dismissal of the budget invitation persists on the device. */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [33])
class HomePrefsTest {
    private val context = ApplicationProvider.getApplicationContext<android.content.Context>()

    @Test
    fun load_withNothingStored_isNotDismissed() {
        assertFalse(HomePrefs.loadBudgetInviteDismissed(context))
    }

    @Test
    fun save_then_load_roundTripsDismissed() {
        HomePrefs.saveBudgetInviteDismissed(context, true)

        assertTrue(HomePrefs.loadBudgetInviteDismissed(context))
    }

    @Test
    fun save_false_restoresNotDismissed() {
        HomePrefs.saveBudgetInviteDismissed(context, true)
        HomePrefs.saveBudgetInviteDismissed(context, false)

        assertFalse(HomePrefs.loadBudgetInviteDismissed(context))
    }
}
