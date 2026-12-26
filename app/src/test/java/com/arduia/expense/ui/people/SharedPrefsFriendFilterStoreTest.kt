package com.arduia.expense.ui.people

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import com.arduia.expense.feature.loan.FriendFilter
import com.arduia.expense.feature.loan.SharedPrefsFriendFilterStore
import org.junit.Assert.assertEquals
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

/** REQ-PRD-4 R11: the last chosen filter survives closing the app. */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [33])
class SharedPrefsFriendFilterStoreTest {
    private val context = ApplicationProvider.getApplicationContext<Context>()

    @Test
    fun nothingKept_isAll() = assertEquals(FriendFilter.ALL, SharedPrefsFriendFilterStore(context).load())

    @Test
    fun aKeptFilter_isReadByTheNextStart() {
        FriendFilter.entries.forEach {
            SharedPrefsFriendFilterStore(context).save(it)
            assertEquals(it, SharedPrefsFriendFilterStore(context).load())
        }
    }

    @Test
    fun aValueFromAnotherVersion_isAll() {
        context
            .getSharedPreferences("friends_prefs", Context.MODE_PRIVATE)
            .edit()
            .putString("filter", "late")
            .commit()
        assertEquals(FriendFilter.ALL, SharedPrefsFriendFilterStore(context).load())
    }
}
