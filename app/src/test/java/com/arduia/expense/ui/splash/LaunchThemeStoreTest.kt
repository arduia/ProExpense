package com.arduia.expense.ui.splash

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import com.arduia.expense.data.ThemeMode
import com.arduia.expense.storage.repository.AppMetaLocaleRepository
import com.arduia.expense.storage.repository.AppMetaThemeRepository
import com.arduia.expense.storage.repository.LaunchThemeStore
import org.junit.Assert.assertEquals
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

/** US-ONB-5 Scenario 6 (REQ-ONB-1 R41; C7, C36). */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [33], application = android.app.Application::class)
class LaunchThemeStoreTest {
    private val context: Context = ApplicationProvider.getApplicationContext()

    @Test
    fun nothingSaved_followsThePhone() = assertEquals(ThemeMode.SYSTEM, LaunchThemeStore.peek(context))

    @Test
    fun everyMode_isReadBack() =
        ThemeMode.entries.forEach { mode ->
            LaunchThemeStore.save(context, mode)
            assertEquals(mode, LaunchThemeStore.peek(context))
        }

    @Test
    fun anUnknownValue_followsThePhone() {
        context
            .getSharedPreferences(AppMetaLocaleRepository.PREFS_NAME, Context.MODE_PRIVATE)
            .edit()
            .putString(AppMetaThemeRepository.KEY_LAUNCH_THEME, "sepia")
            .commit()
        assertEquals(ThemeMode.SYSTEM, LaunchThemeStore.peek(context))
    }
}
